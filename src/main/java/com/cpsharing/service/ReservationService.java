package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.ReservationRequest;
import com.cpsharing.entity.Device;
import com.cpsharing.entity.Reservation;
import com.cpsharing.mapper.CreditMapper;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.ReservationMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReservationService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final ReservationMapper reservationMapper;
    private final DeviceMapper deviceMapper;
    private final CreditMapper creditMapper;
    private final DeviceService deviceService;
    private final AuditService auditService;

    public ReservationService(ReservationMapper reservationMapper, DeviceMapper deviceMapper,
                              CreditMapper creditMapper, DeviceService deviceService,
                              AuditService auditService) {
        this.reservationMapper = reservationMapper;
        this.deviceMapper = deviceMapper;
        this.creditMapper = creditMapper;
        this.deviceService = deviceService;
        this.auditService = auditService;
    }

    /** 预约：校验设备可用、时间合法、无时间冲突，超时未到扣信用分由 releaseTimeout 负责 */
    public Reservation create(Long userId, ReservationRequest req) {
        if (req.getDeviceId() == null || req.getDeviceId() <= 0) {
            throw new BizException("请选择要预约的充电桩");
        }
        ValidationUtil.checkRange(req.getHours(), 1, 3, "预约时长");
        Device device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) {
            throw new BizException(404, "充电桩不存在");
        }
        if (device.getStatus() != null && (device.getStatus() == 2 || device.getStatus() == 3)) {
            throw new BizException("该充电桩正在维护或离线，暂不可预约");
        }
        LocalDateTime start;
        try {
            start = LocalDateTime.parse(req.getStartTime(), FMT);
        } catch (Exception e) {
            throw new BizException("预约时间格式不正确");
        }
        int hours = req.getHours() == null || req.getHours() < 1 ? 1 : req.getHours();
        LocalDateTime end = start.plusHours(hours);
        if (start.isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new BizException("不能预约过去的时间");
        }
        // 预约冲突校验：同一桩同一时间段只能有一个有效预约
        int conflict = reservationMapper.countConflict(device.getId(), start, end);
        if (conflict > 0) {
            throw new BizException("该时段已被预约，请选择其他时间");
        }
        int today = reservationMapper.countByDeviceToday(device.getId());

        Reservation r = new Reservation();
        r.setUserId(userId);
        r.setDeviceId(device.getId());
        r.setStationId(device.getStationId());
        r.setStartTime(start);
        r.setEndTime(end);
        r.setStatus(0);
        r.setQueueNo(today + 1);
        reservationMapper.insert(r);
        Reservation saved = reservationMapper.selectById(r.getId());
        auditService.log(userId, null, "提交预约", "预约单 " + saved.getId(), null);
        return saved;
    }

    /** 到站签到：状态 0 → 1，同时把设备置为占用 */
    public void checkIn(Long id, Long userId) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) throw new BizException(404, "预约不存在");
        if (!r.getUserId().equals(userId)) throw new BizException(403, "只能操作自己的预约");
        if (r.getStatus() != 0) throw new BizException("该预约已签到或已失效");
        reservationMapper.updateStatus(id, 1);
        deviceService.changeStatus(r.getDeviceId(), 1, userId, "预约到站签到");
        auditService.log(userId, null, "到站签到", "预约单 " + id, null);
    }

    /** 取消预约 */
    public void cancel(Long id, Long userId) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) throw new BizException(404, "预约不存在");
        if (!r.getUserId().equals(userId)) throw new BizException(403, "只能操作自己的预约");
        if (r.getStatus() != 0) throw new BizException("该预约已无法取消");
        reservationMapper.updateStatus(id, 4);
        auditService.log(userId, null, "取消预约", "预约单 " + id, null);
    }

    /** 超时释放：开始时间已过 30 分钟仍未签到 → 状态 3，扣信用分 5 分 */
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public int releaseTimeout() {
        List<Reservation> list = reservationMapper.selectTimeout(LocalDateTime.now());
        int n = 0;
        for (Reservation r : list) {
            int changed = reservationMapper.updateStatus(r.getId(), 3);
            if (changed == 0) continue;   // 已被其它请求处理，避免重复扣分
            Integer before = creditMapper.currentScore(r.getUserId());
            int b = before == null ? 100 : before;
            creditMapper.insert(r.getUserId(), -5, b, b - 5, "预约超时未到站（预约号 " + r.getId() + "）");
            n++;
        }
        return n;
    }

    public List<Reservation> myList(Long userId) {
        return reservationMapper.selectByUser(userId);
    }

    public List<Reservation> all(Long stationId) {
        // stationId 非空时仅返回该站点数据，用于站点管理员的数据隔离
        return reservationMapper.selectAll(stationId);
    }
}
