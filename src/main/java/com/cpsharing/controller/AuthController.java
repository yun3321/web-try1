package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.CaptchaService;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.UserMapper;
import com.cpsharing.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;
    private final AuditService auditService;
    private final UserMapper userMapper;

    public AuthController(AuthService authService, CaptchaService captchaService,
                          AuditService auditService, UserMapper userMapper) {
        this.authService = authService;
        this.captchaService = captchaService;
        this.auditService = auditService;
        this.userMapper = userMapper;
    }

    /** 获取图形验证码（一次性，5 分钟有效） */
    @GetMapping("/captcha")
    public Result<Map<String, Object>> captcha(HttpServletRequest request) {
        return Result.ok(captchaService.generate(request.getSession(true)));
    }

    /** 注册：前端提交账号、密码、姓名、手机号，可选昵称；成功后即可用该账号登录。 */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body, HttpServletRequest request) {
        Long id = authService.register(body.get("username"), body.get("password"),
                body.get("realName"), body.get("phone"), body.get("nickname"), request.getRemoteAddr());
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("username", body.get("username") == null ? "" : body.get("username").trim());
        return Result.ok(data);
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body,
                                             HttpServletRequest request) {
        // 1) 先校验图形验证码，通过后立即作废，防止脚本批量试密码
        HttpSession session = request.getSession(false);
        if (!captchaService.validate(session, body.get("captcha"))) {
            throw new com.cpsharing.common.BizException(400, "验证码错误或已过期，请刷新后重试");
        }

        SysUser user = authService.login(body.get("username"), body.get("password"), request.getRemoteAddr());

        // 2) 登录成功后废弃旧会话、重建新会话，防范会话固定攻击
        if (session != null) {
            session.invalidate();
        }
        HttpSession newSession = request.getSession(true);
        newSession.setAttribute(SecurityUtils.SESSION_USER_ID, user.getId());
        newSession.setAttribute(SecurityUtils.SESSION_USERNAME, user.getUsername());
        newSession.setAttribute(SecurityUtils.SESSION_REAL_NAME, user.getRealName());
        newSession.setAttribute(SecurityUtils.SESSION_ROLE, user.getRole());
        newSession.setAttribute(SecurityUtils.SESSION_STATION_ID, user.getStationId());
        newSession.setAttribute(SecurityUtils.SESSION_NICKNAME, user.getNickname());
        newSession.setAttribute(SecurityUtils.SESSION_AVATAR, user.getAvatar());
        int version = user.getSessionVersion() == null ? 1 : user.getSessionVersion();
        newSession.setAttribute(SecurityUtils.SESSION_VERSION, version);
        // 会话中绝不存放密码；生成 CSRF Token 供后续状态变更请求携带
        String csrfToken = UUID.randomUUID().toString();
        newSession.setAttribute(SecurityUtils.SESSION_CSRF, csrfToken);
        // 30 分钟无操作自动退出
        newSession.setMaxInactiveInterval(30 * 60);

        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("nickname", user.getNickname());
        data.put("role", user.getRole());
        data.put("stationId", user.getStationId());
        data.put("avatar", user.getAvatar());
        data.put("csrfToken", csrfToken);
        return Result.ok(data);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object uid = session.getAttribute(SecurityUtils.SESSION_USER_ID);
            String username = (String) session.getAttribute(SecurityUtils.SESSION_USERNAME);
            if (uid != null) {
                auditService.log(((Number) uid).longValue(), username, "退出登录", "用户登出",
                        request.getRemoteAddr());
            }
            session.invalidate();
        }
        return Result.ok();
    }

    /** 当前登录用户信息：优先从数据库读取最新的昵称/头像/最近登录信息，绝不返回密码 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Map<String, Object> data = new HashMap<>();
        if (session == null || session.getAttribute(SecurityUtils.SESSION_USER_ID) == null) {
            return Result.ok(data);
        }
        Long uid = ((Number) session.getAttribute(SecurityUtils.SESSION_USER_ID)).longValue();
        SysUser user = userMapper.selectById(uid);
        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
            session.invalidate();
            return Result.ok(data);
        }
        Object ver = session.getAttribute(SecurityUtils.SESSION_VERSION);
        int currentVersion = user.getSessionVersion() == null ? 1 : user.getSessionVersion();
        if (!(ver instanceof Number) || ((Number) ver).intValue() != currentVersion) {
            // 其他设备修改密码或管理员调整了角色/站点，旧会话立即失效
            session.invalidate();
            return Result.ok(data);
        }
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("loginName", user.getRealName());
        data.put("nickname", user.getNickname());
        data.put("role", user.getRole());
        data.put("stationId", user.getStationId());
        data.put("avatar", user.getAvatar());
        data.put("lastLoginTime", user.getLastLoginTime());
        data.put("lastLoginIp", user.getLastLoginIp());
        data.put("csrfToken", session.getAttribute(SecurityUtils.SESSION_CSRF));
        return Result.ok(data);
    }
}
