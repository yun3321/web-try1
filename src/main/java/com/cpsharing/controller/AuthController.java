package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 注册：前端提交账号、密码、姓名、手机号，成功后即可用该账号登录。 */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body, HttpServletRequest request) {
        Long id = authService.register(body.get("username"), body.get("password"),
                body.get("realName"), body.get("phone"), request.getRemoteAddr());
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("username", body.get("username") == null ? "" : body.get("username").trim());
        return Result.ok(data);
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body,
                                             HttpServletRequest request) {
        var user = authService.login(body.get("username"), body.get("password"), request.getRemoteAddr());

        // 登录成功：把用户私有数据写入 session（不保存明文密码，也不写入 cookie）
        HttpSession session = request.getSession(true);
        session.setAttribute("loginUser", user.getId());
        session.setAttribute("username", user.getUsername());
        session.setAttribute("loginName", user.getRealName());
        session.setAttribute("role", user.getRole());
        session.setAttribute("stationId", user.getStationId());
        session.setMaxInactiveInterval(30 * 60);   // 30 分钟无操作自动退出

        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("role", user.getRole());
        data.put("stationId", user.getStationId());
        return Result.ok(data);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return Result.ok();
    }

    /** 当前登录用户信息（index.html 右上角展示头像/角色时调用） */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Map<String, Object> data = new HashMap<>();
        if (session == null || session.getAttribute("loginUser") == null) {
            return Result.ok(data);
        }
        data.put("id", session.getAttribute("loginUser"));
        data.put("username", session.getAttribute("username"));
        data.put("loginName", session.getAttribute("loginName"));
        data.put("role", session.getAttribute("role"));
        data.put("stationId", session.getAttribute("stationId"));
        return Result.ok(data);
    }
}
