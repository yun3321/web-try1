package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.ChargeRequest;
import com.cpsharing.dto.StopChargeRequest;
import com.cpsharing.entity.ChargingOrder;
import com.cpsharing.entity.Device;
import com.cpsharing.entity.PricePlan;
import com.cpsharing.entity.Reservation;
import com.cpsharing.mapper.ChargingOrderMapper;
import com.cpsharing.mapper.CreditMapper;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.PricePlanMapper;
import com.cpsharing.mapper.ReservationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 充电记录与计费：
 * 1) 开始充电 → 生成"充电中"订单，设备置为占用
 * 2) 结束充电 → 录入模拟电量与时长，按峰谷电价计费，生成账单（待支付）
 * 3) 支付模拟 → 订单状态置为已支付
 */
@Service
public class BillingService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final ChargingOrderMapper orderMapper;
    private final DeviceMapper deviceMapper;
    private final PricePlanMapper pricePlanMapper;
    private final ReservationMapper reservationMapper;
    private final CreditMapper creditMapper;
    private final DeviceService deviceService;
    private final AuditService auditService;

    public BillingService(ChargingOrderMapper orderMapper, DeviceMapper deviceMapper,
                          PricePlanMapper pricePlanMapper, ReservationMapper reservationMapper,
                          CreditMapper creditMapper, DeviceService deviceService,
                          AuditService auditService) {
        this.orderMapper = orderMapper;
        this.deviceMapper = deviceMapper;
        this.pricePlanMapper = pricePlanMapper;
        this.reservationMapper = reservationMapper;
        this.creditMapper = creditMapper;
        this.deviceService = deviceService;
        this.auditService = auditService;
    }

    @Transactional(rollbackFor = Exception.class)
    public ChargingOrder start(Long userId, ChargeRequest req) {
        if (req.getDeviceId() == null || req.getDeviceId() <= 0) throw new BizException("请选择要充电的充电桩");
        Device device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) throw new BizException(404, "充电桩不存在");
        if (device.getStatus() != null && (device.getStatus() == 2 || device.getStatus() == 3)) {
            throw new BizException("该充电桩正在维护或离线，不能充电");
        }
        ChargingOrder running = orderMapper.selectRunningByDevice(device.getId());
        if (running != null) throw new BizException("该充电桩正在充电中，请先结束上一笔订单");
        ChargingOrder mine = orderMapper.selectRunningByUser(userId);
        if (mine != null) throw new BizException("你还有一笔充电未结束");

        ChargingOrder o = new ChargingOrder();
        o.setOrderNo("CO" + LocalDateTime.now().format(NO_FMT));
        o.setUserId(userId);
        o.setDeviceId(device.getId());
        o.setStationId(device.getStationId());
        o.setReservationId(req.getReservationId());
        o.setStartTime(LocalDateTime.now());
        o.setStatus(0);
        orderMapper.insert(o);

        deviceService.changeStatus(device.getId(), 1, userId, "开始充电");
        if (req.getReservationId() != null) {
            Reservation r = reservationMapper.selectById(req.getReservationId());
            if (r != null && r.getStatus() != null && r.getStatus() == 0) {
                reservationMapper.updateStatus(r.getId(), 1);
            }
        }
        auditService.log(userId, null, "开始充电", "订单 " + o.getOrderNo(), null);
        return orderMapper.selectById(o.getId());
    }

    /** 结束充电并按峰谷电价计费 */
    @Transactional(rollbackFor = Exception.class)
    public ChargingOrder stop(Long userId, StopChargeRequest req) {
        ChargingOrder o = orderMapper.selectById(req.getOrderId());
        if (o == null) throw new BizException(404, "订单不存在");
        if (!o.getUserId().equals(userId)) throw new BizException(403, "只能操作自己的订单");
        if (o.getStatus() == null || o.getStatus() != 0) throw new BizException("该订单已结束");

        double kwh = req.getPowerKwh() == null ? 0 : req.getPowerKwh();
        if (kwh <= 0 || kwh > 500) throw new BizException("充电电量需在 0~500 度之间");
        int minutes = req.getDurationMin() == null ? 0 : req.getDurationMin();
        ValidationUtil.checkRange(minutes, 1, 1440, "充电时长");

        PricePlan plan = pricePlanMapper.selectActive();
        if (plan == null) throw new BizException("未配置电价方案");

        String priceType = judgePriceType(LocalTime.now(), plan);
        BigDecimal price = "峰".equals(priceType) ? plan.getPeakPrice()
                : "谷".equals(priceType) ? plan.getValleyPrice() : plan.getFlatPrice();
        BigDecimal kwhBd = BigDecimal.valueOf(kwh).setScale(2, RoundingMode.HALF_UP);
        BigDecimal elecFee = kwhBd.multiply(price).setScale(2, RoundingMode.HALF_UP);
        BigDecimal serviceFee = kwhBd.multiply(plan.getServiceFee()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = elecFee.add(serviceFee).setScale(2, RoundingMode.HALF_UP);

        orderMapper.finishOrder(o.getId(), LocalDateTime.now(), kwhBd, minutes,
                elecFee, serviceFee, total, priceType, 1);
        deviceService.changeStatus(o.getDeviceId(), 0, userId, "结束充电，设备释放");
        auditService.log(userId, null, "结束充电计费", "订单 " + o.getOrderNo(), null);
        return orderMapper.selectById(o.getId());
    }

    /** 判断当前时段的电价类型：峰 / 平 / 谷 */
    public String judgePriceType(LocalTime t, PricePlan plan) {
        LocalTime peakStart = LocalTime.parse(plan.getPeakStart());
        LocalTime peakEnd = LocalTime.parse(plan.getPeakEnd());
        // 尖峰时段：8:00-11:00、18:00-21:00；谷段：23:00-7:00；其余为平
        boolean peak = (!t.isBefore(LocalTime.of(8, 0)) && t.isBefore(LocalTime.of(11, 0)))
                || (!t.isBefore(LocalTime.of(18, 0)) && t.isBefore(LocalTime.of(21, 0)));
        boolean valley = t.isAfter(LocalTime.of(23, 0)) || t.isBefore(LocalTime.of(7, 0));
        if (peak) return "峰";
        if (valley) return "谷";
        return "平";
    }

    /** 支付模拟 */
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long userId, Long orderId) {
        ChargingOrder o = orderMapper.selectById(orderId);
        if (o == null) throw new BizException(404, "订单不存在");
        if (!o.getUserId().equals(userId)) throw new BizException(403, "只能支付自己的订单");
        if (o.getStatus() == null || o.getStatus() != 1) throw new BizException("该订单不是待支付状态");
        orderMapper.updateStatus(orderId, 2, LocalDateTime.now());
        // 支付完成后给信用分 +2，奖励按时完成
        Integer before = creditMapper.currentScore(userId);
        int b = before == null ? 100 : before;
        creditMapper.insert(userId, 2, b, b + 2, "完成充电并支付（订单 " + o.getOrderNo() + "）");
        auditService.log(userId, null, "支付订单", "订单 " + o.getOrderNo(), null);
    }

    public List<ChargingOrder> myOrders(Long userId) {
        return orderMapper.selectByUser(userId);
    }

    public List<ChargingOrder> all(Integer status, Long stationId) {
        // stationId 非空时仅返回该站点订单，用于站点管理员的数据隔离
        return orderMapper.selectAll(status, stationId);
    }

    public ChargingOrder running(Long userId) {
        return orderMapper.selectRunningByUser(userId);
    }
}
