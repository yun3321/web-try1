package com.cpsharing.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 安全响应头过滤器：
 * 1) 补充浏览器安全响应头，防范点击劫持、MIME 嗅探、资源越界加载与反射型 XSS；
 * 2) 为每个会话初始化 CSRF Token，供后续状态变更请求校验。
 */
@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 安全响应头
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("X-XSS-Protection", "1; mode=block");
        response.setHeader("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; script-src 'self'");

        // 会话 CSRF Token 初始化
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SecurityUtils.SESSION_CSRF) == null) {
            session.setAttribute(SecurityUtils.SESSION_CSRF, UUID.randomUUID().toString());
        }

        filterChain.doFilter(request, response);
    }
}
