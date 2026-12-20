package com.cpsharing.controller;

import com.cpsharing.common.PageResult;
import com.cpsharing.common.Result;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
import com.cpsharing.dto.StationQuery;
import com.cpsharing.entity.Station;
import com.cpsharing.service.StationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stations")
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    @GetMapping
    public Result<PageResult<Station>> list(StationQuery query, HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        // 站点管理员只能查看本站站点信息
        if (user.isScopedToStation()) {
            query.setStationId(user.getStationId());
        }
        return Result.ok(stationService.page(query));
    }

    @GetMapping("/{id}")
    public Result<Station> detail(@PathVariable("id") Long id) {
        return Result.ok(stationService.detail(id));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Station station) {
        stationService.save(station);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Station station) {
        stationService.update(station);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status) {
        stationService.changeStatus(id, status);
        return Result.ok();
    }
}
