package com.cpsharing.common.security;

import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.UserMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 会话有效性校验：
 * - 用户被禁用、被删除；
 * - 用户修改密码；
 * - 管理员调整了用户角色/站点并递增 session_version；
 * 以上情况都会使该用户之前签发的会话立即失效，避免“改了密码/禁用账号但旧设备还能用”的问题。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class SessionValidationFilter extends OncePerRequestFilter {

    private final UserMapper userMapper;

    public SessionValidationFilter(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/") || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        // 登录/注册/验证码/登出入口不做会话版本校验
        if ("/api/auth/login".equals(uri) || "/api/auth/register".equals(uri)
                || "/api/auth/captcha".equals(uri) || "/api/auth/logout".equals(uri)) {
            filterChain.doFilter(request, response);
            return;
        }
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SecurityUtils.SESSION_USER_ID) == null) {
            filterChain.doFilter(request, response);
            return;
        }
        Object userIdObj = session.getAttribute(SecurityUtils.SESSION_USER_ID);
        if (!(userIdObj instanceof Number)) {
            session.invalidate();
            deny(response);
            return;
        }
        Long userId = ((Number) userIdObj).longValue();
        SysUser user = userMapper.selectById(userId);
        int currentVersion = user == null || user.getSessionVersion() == null ? 0 : user.getSessionVersion();
        Object sessionVersion = session.getAttribute(SecurityUtils.SESSION_VERSION);
        boolean valid = user != null
                && user.getStatus() != null && user.getStatus() != 0
                && sessionVersion instanceof Number
                && ((Number) sessionVersion).intValue() == currentVersion;
        if (!valid) {
            session.invalidate();
            deny(response);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void deny(HttpServletResponse response) throws IOException {
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"msg\":\"登录状态已失效，请重新登录\"}");
    }
}
