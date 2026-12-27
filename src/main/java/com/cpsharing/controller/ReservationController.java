package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.dto.ReservationRequest;
import com.cpsharing.entity.Reservation;
import com.cpsharing.service.ReservationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;
    private final AuditService auditService;

    public ReservationController(ReservationService reservationService, AuditService auditService) {
        this.reservationService = reservationService;
        this.auditService = auditService;
    }

    /** 提交预约（含时间冲突校验） */
    @PostMapping
    public Result<Reservation> create(@RequestBody ReservationRequest req, HttpServletRequest request) {
        Reservation r = reservationService.create(Scope.of(request).getUserId(), req);
        auditService.logRequest(request, "提交预约", "设备 " + (req == null ? "" : req.getDeviceId()));
        return Result.ok(r);
    }

    @GetMapping("/my")
    public Result<List<Reservation>> my(HttpServletRequest request) {
        return Result.ok(reservationService.myList(Scope.of(request).getUserId()));
    }

    /** 全部预约（管理员）：站点管理员只看自己站点 */
    @GetMapping
    public Result<List<Reservation>> all(HttpServletRequest request) {
        Scope scope = Scope.of(request);
        Long sid = scope.isStationAdmin() ? scope.getStationId() : null;
        return Result.ok(reservationService.all(sid));
    }

    @PutMapping("/{id}/checkin")
    public Result<Void> checkIn(@PathVariable("id") Long id, HttpServletRequest request) {
        reservationService.checkIn(id, Scope.of(request).getUserId());
        auditService.logRequest(request, "预约签到", "预约 " + id);
        return Result.ok();
    }

    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable("id") Long id, HttpServletRequest request) {
        reservationService.cancel(id, Scope.of(request).getUserId());
        auditService.logRequest(request, "取消预约", "预约 " + id);
        return Result.ok();
    }

    /** 手动触发超时释放（管理员演示用）；站点管理员只处理本站预约 */
    @PostMapping("/release-timeout")
    public Result<Integer> releaseTimeout(HttpServletRequest request) {
        Scope scope = Scope.of(request);
        Long sid = scope.isStationAdmin() ? scope.getStationId() : null;
        int timeout = reservationService.releaseTimeout(sid);
        reservationService.finishCheckedIn(sid);
        auditService.logRequest(request, "释放超时预约", "释放 " + timeout + " 条");
        return Result.ok(timeout);
    }
}
