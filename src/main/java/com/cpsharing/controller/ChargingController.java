package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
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

    private Long uid(HttpServletRequest request) {
        return ((Number) request.getSession().getAttribute("loginUser")).longValue();
    }

    /** 开始充电 */
    @PostMapping("/start")
    public Result<ChargingOrder> start(@RequestBody ChargeRequest req, HttpServletRequest request) {
        return Result.ok(billingService.start(uid(request), req));
    }

    /** 结束充电，按峰谷电价生成账单 */
    @PostMapping("/stop")
    public Result<ChargingOrder> stop(@RequestBody StopChargeRequest req, HttpServletRequest request) {
        return Result.ok(billingService.stop(uid(request), req));
    }

    /** 支付模拟 */
    @PostMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable("id") Long id, HttpServletRequest request) {
        billingService.pay(uid(request), id);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<ChargingOrder>> my(HttpServletRequest request) {
        return Result.ok(billingService.myOrders(uid(request)));
    }

    /** 正在进行的订单（用于页面提示） */
    @GetMapping("/running")
    public Result<ChargingOrder> running(HttpServletRequest request) {
        return Result.ok(billingService.running(uid(request)));
    }

    /** 全部订单（管理员；站点管理员仅看本站） */
    @GetMapping
    public Result<List<ChargingOrder>> all(@RequestParam(value = "status", required = false) Integer status,
                                           HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        Long sid = user.isScopedToStation() ? user.getStationId() : null;
        return Result.ok(billingService.all(status, sid));
    }
}
