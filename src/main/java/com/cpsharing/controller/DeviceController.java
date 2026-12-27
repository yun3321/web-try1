package com.cpsharing.controller;

import com.cpsharing.common.PageResult;
import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
import com.cpsharing.common.security.AuditService;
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
    private final AuditService auditService;

    public DeviceController(DeviceService deviceService, AuditService auditService) {
        this.deviceService = deviceService;
        this.auditService = auditService;
    }

    @GetMapping
    public Result<PageResult<Device>> list(DeviceQuery query, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        return Result.ok(deviceService.page(query, scope));
    }

    @GetMapping("/{id}")
    public Result<Device> detail(@PathVariable("id") Long id, HttpServletRequest request) {
        return Result.ok(deviceService.detail(id, Scope.of(request)));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Device device, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        if (scope.isStationAdmin()) {
            // 站点管理员只能往自己的站点里加设备
            if (device.getStationId() == null) {
                device.setStationId(scope.getStationId());
            }
            scope.assertOwnStation(device.getStationId());
        }
        deviceService.save(device);
        auditService.logRequest(request, "新增设备", "桩号 " + device.getDeviceNo());
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Device device, HttpServletRequest request) {
        Scope scope = Scope.of(request);
        if (scope.isStationAdmin()) {
            Device old = deviceService.detail(device.getId(), scope);
            if (device.getStationId() == null) {
                device.setStationId(old.getStationId());
            }
            scope.assertOwnStation(device.getStationId());
        }
        deviceService.update(device);
        auditService.logRequest(request, "修改设备", "设备 " + device.getId());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id, HttpServletRequest request) {
        deviceService.delete(id, Scope.of(request));
        auditService.logRequest(request, "删除设备", "设备 " + id);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable("id") Long id,
                                     @RequestParam("status") Integer status,
                                     @RequestParam(value = "remark", required = false) String remark,
                                     HttpServletRequest request) {
        Scope scope = Scope.of(request);
        deviceService.detail(id, scope);
        deviceService.changeStatus(id, status, scope.getUserId(),
                remark == null ? "手动变更" : remark);
        auditService.logRequest(request, "变更设备状态", "设备 " + id + " → " + status);
        return Result.ok();
    }

    /** 设备状态变更日志 */
    @GetMapping("/{id}/status-logs")
    public Result<List<Map<String, Object>>> statusLogs(@PathVariable("id") Long id,
                                                        HttpServletRequest request) {
        return Result.ok(deviceService.statusLogs(id, Scope.of(request)));
    }

    /** 找桩：空闲设备列表（可按站点） */
    @GetMapping("/idle")
    public Result<List<Device>> idle(@RequestParam(value = "stationId", required = false) Long stationId) {
        return Result.ok(deviceService.idleDevices(stationId));
    }

    @GetMapping("/dashboard/status")
    public Result<List<Map<String, Object>>> statusChart(HttpServletRequest request) {
        Scope scope = Scope.of(request);
        Long sid = scope.isStationAdmin() ? scope.getStationId() : null;
        return Result.ok(deviceService.countGroupByStatus(sid));
    }

    @GetMapping("/dashboard/station")
    public Result<List<Map<String, Object>>> stationChart(HttpServletRequest request) {
        Scope scope = Scope.of(request);
        Long sid = scope.isStationAdmin() ? scope.getStationId() : null;
        return Result.ok(deviceService.countByStation(sid));
    }
}
