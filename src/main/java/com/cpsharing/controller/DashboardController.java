package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.service.DashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** 概览：充电量、收入、订单数、利用率、故障率、待处理工单 */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(dashboardService.overview());
    }

    /** 近 N 天每日充电量与收入 */
    @GetMapping("/daily")
    public Result<List<Map<String, Object>>> daily(@RequestParam(value = "days", defaultValue = "7") Integer days) {
        return Result.ok(dashboardService.daily(days));
    }

    /** 按站点统计 */
    @GetMapping("/station")
    public Result<List<Map<String, Object>>> byStation() {
        return Result.ok(dashboardService.byStation());
    }

    /** 按峰谷时段统计 */
    @GetMapping("/price-type")
    public Result<List<Map<String, Object>>> byPriceType() {
        return Result.ok(dashboardService.byPriceType());
    }
}
