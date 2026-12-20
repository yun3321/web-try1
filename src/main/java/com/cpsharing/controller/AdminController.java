package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
import com.cpsharing.entity.PricePlan;
import com.cpsharing.entity.SysUser;
import com.cpsharing.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/price-plan")
    public Result<PricePlan> pricePlan() {
        return Result.ok(adminService.pricePlan());
    }

    @PutMapping("/price-plan")
    public Result<Void> savePricePlan(@RequestBody PricePlan plan, HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        adminService.savePricePlan(plan, user, request.getRemoteAddr());
        return Result.ok();
    }

    /** 用户列表（手机号已脱敏） */
    @GetMapping("/users")
    public Result<List<SysUser>> users() {
        return Result.ok(adminService.users());
    }

    /** 操作审计日志 */
    @GetMapping("/logs")
    public Result<List<Map<String, Object>>> logs(@RequestParam(value = "limit", defaultValue = "100") Integer limit) {
        return Result.ok(adminService.logs(limit));
    }
}
