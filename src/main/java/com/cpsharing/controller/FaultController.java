package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
import com.cpsharing.dto.TicketRequest;
import com.cpsharing.entity.FaultTicket;
import com.cpsharing.service.FaultService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class FaultController {

    private final FaultService faultService;

    public FaultController(FaultService faultService) {
        this.faultService = faultService;
    }

    /** 上报故障 */
    @PostMapping
    public Result<FaultTicket> report(@RequestBody TicketRequest req, HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        return Result.ok(faultService.report(user.getId(), req));
    }

    @GetMapping
    public Result<List<FaultTicket>> list(@RequestParam(value = "status", required = false) Integer status,
                                          HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        Long sid = user.isScopedToStation() ? user.getStationId() : null;
        return Result.ok(faultService.list(status, sid));
    }

    /** 派单 */
    @PutMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable("id") Long id,
                               @RequestParam("handlerId") Long handlerId,
                               HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        faultService.assign(id, handlerId, user, request.getRemoteAddr());
        return Result.ok();
    }

    /** 处理完成 */
    @PutMapping("/{id}/finish")
    public Result<Void> finish(@PathVariable("id") Long id,
                               @RequestParam("result") String result,
                               HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        faultService.finish(id, result, user);
        return Result.ok();
    }

    @PutMapping("/{id}/close")
    public Result<Void> close(@PathVariable("id") Long id, HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        faultService.close(id, user);
        return Result.ok();
    }
}
