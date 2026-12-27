package com.cpsharing.controller;

import com.cpsharing.common.PageResult;
import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.dto.StationQuery;
import com.cpsharing.entity.Station;
import com.cpsharing.service.StationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stations")
public class StationController {

    private final StationService stationService;
    private final AuditService auditService;

    public StationController(StationService stationService, AuditService auditService) {
        this.stationService = stationService;
        this.auditService = auditService;
    }

    @GetMapping
    public Result<PageResult<Station>> list(StationQuery query, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        // 站点管理员只能管理自己的站点：强制带上自己的站点过滤
        if (scope.isStationAdmin()) {
            query.setStationId(scope.getStationId());
        }
        return Result.ok(stationService.page(query));
    }

    @GetMapping("/{id}")
    public Result<Station> detail(@PathVariable("id") Long id, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        if (scope.isStationAdmin()) {
            scope.assertOwnStation(id);
        }
        return Result.ok(stationService.detail(id));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Station station, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        if (scope.isStationAdmin()) {
            // 站点管理员只能给自己站点补录信息，不能新建站点
            scope.assertOwnStation(scope.getStationId());
            station.setId(scope.getStationId());
            stationService.update(station);
            auditService.logRequest(request, "修改站点", "站点 " + station.getId());
            return Result.ok();
        }
        stationService.save(station);
        auditService.logRequest(request, "新增站点", "站点 " + station.getName());
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Station station, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        if (scope.isStationAdmin()) {
            station.setId(scope.getStationId());
        }
        scope.assertOwnStation(station.getId());
        stationService.update(station);
        auditService.logRequest(request, "修改站点", "站点 " + station.getId());
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable("id") Long id,
                                     @RequestParam("status") Integer status,
                                     HttpServletRequest request) {
        Scope scope = Scope.of(request);
        scope.assertOwnStation(id);
        stationService.changeStatus(id, status);
        auditService.logRequest(request, "变更站点状态", "站点 " + id + " → " + status);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        if (scope.isStationAdmin()) {
            throw new com.cpsharing.common.BizException(403, "仅平台管理员可以删除站点");
        }
        scope.assertOwnStation(id);
        stationService.delete(id);
        auditService.logRequest(request, "删除站点", "站点 " + id);
        return Result.ok();
    }
}
