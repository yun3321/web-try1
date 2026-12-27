package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.SecurityUtils;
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

    public ReservationService(ReservationMapper reservationMapper, DeviceMapper deviceMapper,
                              CreditMapper creditMapper, DeviceService deviceService) {
        this.reservationMapper = reservationMapper;
        this.deviceMapper = deviceMapper;
        this.creditMapper = creditMapper;
        this.deviceService = deviceService;
    }

    /** 预约：校验设备可用、时间合法、无时间冲突，超时未到扣信用分由 releaseTimeout 负责 */
    public Reservation create(Long userId, ReservationRequest req) {
        if (req == null || req.getDeviceId() == null) {
            throw new BizException("请选择要预约的充电桩");
        }
        Device device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) {
            throw new BizException(404, "充电桩不存在");
        }
        if (device.getStationStatus() != null && device.getStationStatus() == 0) {
            throw new BizException("该站点已停用，暂不可预约");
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
        if (hours > 12) {
            throw new BizException("单次预约最长 12 小时");
        }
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
        return reservationMapper.selectById(r.getId());
    }

    /** 到站签到：状态 0 → 1，同时把设备置为占用 */
    public void checkIn(Long id, Long userId) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) throw new BizException(404, "预约不存在");
        if (!r.getUserId().equals(userId)) throw new BizException(403, "只能操作自己的预约");
        if (r.getStatus() != 0) throw new BizException("该预约已签到或已失效");
        // 设备可能已被别人占用/维护，此时仍允许签到（到站排队），但只在设备空闲时才改状态
        Device d = deviceMapper.selectById(r.getDeviceId());
        if (d == null) throw new BizException(404, "预约的充电桩不存在");
        if (d.getStatus() != null && d.getStatus() == 0) {
            deviceService.changeStatus(r.getDeviceId(), 1, userId, "预约到站签到");
        }
        reservationMapper.updateStatus(id, 1);
    }

    /** 取消预约（设备若因签到被占用，则恢复为空闲） */
    public void cancel(Long id, Long userId) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) throw new BizException(404, "预约不存在");
        if (!r.getUserId().equals(userId)) throw new BizException(403, "只能操作自己的预约");
        if (r.getStatus() != 0) throw new BizException("该预约已无法取消");
        reservationMapper.updateStatus(id, 4);
    }

    /** 超时释放：开始时间已过 30 分钟仍未签到 → 状态 3，扣信用分 5 分 */
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public int releaseTimeout() {
        return releaseTimeout(null);
    }

    /** 超时释放（按站点范围）：stationId 为空表示全平台 */
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public int releaseTimeout(Long stationId) {
        List<Reservation> list = reservationMapper.selectTimeout(LocalDateTime.now(), stationId);
        int n = 0;
        for (Reservation r : list) {
            int changed = reservationMapper.updateStatus(r.getId(), 3);
            if (changed == 0) continue;   // 已被其它请求处理，避免重复扣分
            Integer before = creditMapper.currentScore(r.getUserId());
            int b = before == null ? 100 : before;
            int after = Math.max(0, b - 5);
            creditMapper.insert(r.getUserId(), after - b, b, after,
                    "预约超时未到站（预约号 " + r.getId() + "）");
            n++;
        }
        return n;
    }

    /** 已签到且已过结束时间的预约自动完成 */
    public int finishCheckedIn() {
        return finishCheckedIn(null);
    }

    /** 已签到且已过结束时间的预约自动完成（按站点范围） */
    public int finishCheckedIn(Long stationId) {
        return reservationMapper.finishCheckedIn(LocalDateTime.now(), stationId);
    }

    public List<Reservation> myList(Long userId) {
        return maskNames(reservationMapper.selectByUser(userId));
    }

    public List<Reservation> all() {
        return maskNames(reservationMapper.selectAll());
    }

    /** 管理员视图（站点管理员只看自己站点） */
    public List<Reservation> all(Long stationId) {
        return maskNames(reservationMapper.selectAllScoped(stationId));
    }

    /** 列表中的预约人姓名脱敏后返回 */
    private List<Reservation> maskNames(List<Reservation> list) {
        if (list != null) {
            for (Reservation r : list) {
                r.setUserName(SecurityUtils.maskName(r.getUserName()));
            }
        }
        return list;
    }
}
