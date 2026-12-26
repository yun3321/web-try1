package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
import com.cpsharing.dto.ChargeRequest;
import com.cpsharing.dto.StopChargeRequest;
import com.cpsharing.entity.ChargingOrder;
import com.cpsharing.service.BillingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class ChargingController {

    private final BillingService billingService;

    public ChargingController(BillingService billingService) {
        this.billingService = billingService;
    }

    /** 开始充电 */
    @PostMapping("/start")
    public Result<ChargingOrder> start(@RequestBody ChargeRequest req, HttpServletRequest request) {
        return Result.ok(billingService.start(Scope.of(request).getUserId(), req));
    }

    /** 结束充电，按峰谷电价生成账单 */
    @PostMapping("/stop")
    public Result<ChargingOrder> stop(@RequestBody StopChargeRequest req, HttpServletRequest request) {
        return Result.ok(billingService.stop(Scope.of(request).getUserId(), req));
    }

    /** 支付模拟 */
    @PostMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable("id") Long id, HttpServletRequest request) {
        billingService.pay(Scope.of(request).getUserId(), id);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<ChargingOrder>> my(HttpServletRequest request) {
        return Result.ok(billingService.myOrders(Scope.of(request).getUserId()));
    }

    /** 正在进行中的订单（用于页面提示） */
    @GetMapping("/running")
    public Result<ChargingOrder> running(HttpServletRequest request) {
        return Result.ok(billingService.running(Scope.of(request).getUserId()));
    }

    /** 全部订单（管理员）：站点管理员只看自己站点 */
    @GetMapping
    public Result<List<ChargingOrder>> all(@RequestParam(value = "status", required = false) Integer status,
                                           HttpServletRequest request) {
        Scope scope = Scope.of(request);
        return Result.ok(billingService.all(status, scope.isStationAdmin() ? scope.getStationId() : null));
    }
}
