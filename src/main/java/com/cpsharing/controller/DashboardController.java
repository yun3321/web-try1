package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
import com.cpsharing.service.DashboardService;
import jakarta.servlet.http.HttpServletRequest;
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

    /** 概况：充电量、收入、订单数、利用率、故障率、待处理工单 */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview(HttpServletRequest request) {
        return Result.ok(dashboardService.overview(scopeStationId(request)));
    }

    /** 近 N 天每日充电量与收入 */
    @GetMapping("/daily")
    public Result<List<Map<String, Object>>> daily(@RequestParam(value = "days", defaultValue = "7") Integer days,
                                                   HttpServletRequest request) {
        return Result.ok(dashboardService.daily(days, scopeStationId(request)));
    }

    /** 按站点统计 */
    @GetMapping("/station")
    public Result<List<Map<String, Object>>> byStation(HttpServletRequest request) {
        return Result.ok(dashboardService.byStation(scopeStationId(request)));
    }

    /** 按峰谷时段统计 */
    @GetMapping("/price-type")
    public Result<List<Map<String, Object>>> byPriceType(HttpServletRequest request) {
        return Result.ok(dashboardService.byPriceType(scopeStationId(request)));
    }

    private Long scopeStationId(HttpServletRequest request) {
        Scope scope = Scope.of(request);
        return scope.isStationAdmin() ? scope.getStationId() : null;
    }
}
