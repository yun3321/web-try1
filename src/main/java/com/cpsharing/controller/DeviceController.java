package com.cpsharing.controller;

import com.cpsharing.common.PageResult;
import com.cpsharing.common.Result;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
import com.cpsharing.dto.DeviceQuery;
import com.cpsharing.entity.Device;
import com.cpsharing.service.DeviceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    public Result<PageResult<Device>> list(DeviceQuery query, HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        // 站点管理员只能查看本站设备，防止跨站水平越权
        if (user.isScopedToStation()) {
            query.setStationId(user.getStationId());
        }
        return Result.ok(deviceService.page(query));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Device device) {
        deviceService.save(device);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Device device) {
        deviceService.update(device);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable("id") Long id,
                                     @RequestParam("status") Integer status,
                                     @RequestParam(value = "remark", required = false) String remark,
                                     HttpServletRequest request) {
        Object uid = request.getSession().getAttribute("loginUser");
        Long operatorId = uid == null ? null : ((Number) uid).longValue();
        deviceService.changeStatus(id, status, operatorId, remark == null ? "手工变更" : remark);
        return Result.ok();
    }

    @GetMapping("/dashboard/status")
    public Result<List<Map<String, Object>>> statusChart() {
        return Result.ok(deviceService.countGroupByStatus());
    }

    @GetMapping("/dashboard/station")
    public Result<List<Map<String, Object>>> stationChart() {
        return Result.ok(deviceService.countByStation());
    }
}
