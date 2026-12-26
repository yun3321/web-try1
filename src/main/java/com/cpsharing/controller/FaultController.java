package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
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
        return Result.ok(faultService.report(Scope.of(request).getUserId(), req));
    }

    /** 工单列表：站点管理员只看自己站点 */
    @GetMapping
    public Result<List<FaultTicket>> list(@RequestParam(value = "status", required = false) Integer status,
                                          HttpServletRequest request) {
        Scope scope = Scope.of(request);
        Long sid = scope.isStationAdmin() ? scope.getStationId() : null;
        return Result.ok(faultService.list(status, sid));
    }

    /** 派单 */
    @PutMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable("id") Long id,
                               @RequestParam("handlerId") Long handlerId,
                               HttpServletRequest request) {
        faultService.assign(id, handlerId, request.getRemoteAddr());
        return Result.ok();
    }

    /** 处理完成 */
    @PutMapping("/{id}/finish")
    public Result<Void> finish(@PathVariable("id") Long id,
                               @RequestParam("result") String result,
                               HttpServletRequest request) {
        faultService.finish(id, result, Scope.of(request).getUserId());
        return Result.ok();
    }

    @PutMapping("/{id}/close")
    public Result<Void> close(@PathVariable("id") Long id) {
        faultService.close(id);
        return Result.ok();
    }
}
