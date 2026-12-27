package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.dto.UserRequest;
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

    private Long uid(HttpServletRequest request) {
        return ((Number) request.getSession().getAttribute("loginUser")).longValue();
    }

    @GetMapping("/price-plan")
    public Result<PricePlan> pricePlan() {
        return Result.ok(adminService.pricePlan());
    }

    @PutMapping("/price-plan")
    public Result<Void> savePricePlan(@RequestBody PricePlan plan, HttpServletRequest request) {
        adminService.savePricePlan(plan, uid(request), request.getRemoteAddr());
        return Result.ok();
    }

    /** 用户列表（手机号已脱敏），支持关键字/角色/状态筛选 */
    @GetMapping("/users")
    public Result<List<SysUser>> users(@RequestParam(value = "keyword", required = false) String keyword,
                                       @RequestParam(value = "role", required = false) String role,
                                       @RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(adminService.users(keyword, role, status));
    }

    /** 编辑前读取原始用户资料（仅平台管理员），列表接口中的姓名/手机号仍保持脱敏 */
    @GetMapping("/users/{id}")
    public Result<SysUser> userDetail(@PathVariable("id") Long id) {
        return Result.ok(adminService.userDetail(id));
    }

    /** 新建用户 */
    @PostMapping("/users")
    public Result<SysUser> createUser(@RequestBody UserRequest req, HttpServletRequest request) {
        return Result.ok(adminService.createUser(req, uid(request), request.getRemoteAddr()));
    }

    /** 修改用户资料 / 角色 / 所属站点 */
    @PutMapping("/users/{id}")
    public Result<Void> updateUser(@PathVariable("id") Long id, @RequestBody UserRequest req,
                                   HttpServletRequest request) {
        adminService.updateUser(id, req, uid(request), request.getRemoteAddr());
        return Result.ok();
    }

    /** 启用/禁用用户 */
    @PutMapping("/users/{id}/status")
    public Result<Void> changeUserStatus(@PathVariable("id") Long id,
                                         @RequestParam("status") Integer status,
                                         HttpServletRequest request) {
        adminService.changeUserStatus(id, status, uid(request), request.getRemoteAddr());
        return Result.ok();
    }

    /** 重置用户密码 */
    @PutMapping("/users/{id}/password")
    public Result<Void> resetPassword(@PathVariable("id") Long id,
                                      @RequestBody Map<String, String> body,
                                      HttpServletRequest request) {
        adminService.resetPassword(id, body == null ? null : body.get("password"),
                uid(request), request.getRemoteAddr());
        return Result.ok();
    }

    /** 删除用户 */
    @DeleteMapping("/users/{id}")
    public Result<Void> deleteUser(@PathVariable("id") Long id, HttpServletRequest request) {
        adminService.deleteUser(id, uid(request), request.getRemoteAddr());
        return Result.ok();
    }

    /** 操作审计日志 */
    @GetMapping("/logs")
    public Result<List<Map<String, Object>>> logs(@RequestParam(value = "limit", defaultValue = "100") Integer limit,
                                                  @RequestParam(value = "keyword", required = false) String keyword,
                                                  @RequestParam(value = "username", required = false) String username) {
        return Result.ok(adminService.logs(keyword, username, limit));
    }
}
