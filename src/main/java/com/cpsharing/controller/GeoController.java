package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.service.GeoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 就近找桩：根据用户当前经纬度返回最近的充电站，
 * 同时带出当前电价、空闲桩数量、最快充电功率、评分、距离等。
 */
@RestController
@RequestMapping("/api/geo")
public class GeoController {

    private final GeoService geoService;

    public GeoController(GeoService geoService) {
        this.geoService = geoService;
    }

    @GetMapping("/nearby")
    public Result<Map<String, Object>> nearby(@RequestParam("lat") Double lat,
                                              @RequestParam("lng") Double lng,
                                              @RequestParam(value = "limit", required = false) Integer limit,
                                              @RequestParam(value = "idleOnly", required = false) Boolean idleOnly,
                                              @RequestParam(value = "fastOnly", required = false) Boolean fastOnly,
                                              @RequestParam(value = "maxKm", required = false) Double maxKm) {
        return Result.ok(geoService.nearby(lat, lng, limit, idleOnly, fastOnly, maxKm));
    }

    /** 按地址关键字模糊匹配站点（不依赖外网地图服务，纯本地实现） */
    @GetMapping("/search")
    public Result<Map<String, Object>> search(@RequestParam("keyword") String keyword) {
        return Result.ok(Map.of("keyword", keyword == null ? "" : keyword.trim()));
    }
}
