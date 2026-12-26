package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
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

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** 提交预约（含时间冲突校验） */
    @PostMapping
    public Result<Reservation> create(@RequestBody ReservationRequest req, HttpServletRequest request) {
        return Result.ok(reservationService.create(Scope.of(request).getUserId(), req));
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
        return Result.ok();
    }

    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable("id") Long id, HttpServletRequest request) {
        reservationService.cancel(id, Scope.of(request).getUserId());
        return Result.ok();
    }

    /** 手动触发超时释放（答辩时可演示） */
    @PostMapping("/release-timeout")
    public Result<Integer> releaseTimeout() {
        int timeout = reservationService.releaseTimeout();
        reservationService.finishCheckedIn();
        return Result.ok(timeout);
    }
}
