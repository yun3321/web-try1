package com.cpsharing.common.security;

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
import java.util.UUID;

/**
 * 安全响应头过滤器：
 * 1) 补充浏览器安全响应头，防范点击劫持、MIME 嗅探、资源越界加载与反射型 XSS；
 * 2) 为每个会话初始化 CSRF Token，供后续状态变更请求校验。
 *
 * 说明：本项目前端是内联脚本 + onclick 属性的传统写法（无构建工具），
 * 因此 script-src 需要放行内联脚本，否则整页 JS 会被浏览器拦截、按钮全部失效。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 安全响应头
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("X-XSS-Protection", "1; mode=block");
        // 允许同源脚本 + 内联脚本（页面大量使用内联 onclick 与 <script> 块）；
        // 其余资源仍限制同源，图片允许 data: 以支持内联图标。
        response.setHeader("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; "
                        + "script-src 'self' 'unsafe-inline'; connect-src 'self'; "
                        + "base-uri 'self'; form-action 'self'; frame-ancestors 'none'");
        response.setHeader("Permissions-Policy", "geolocation=(self), camera=(), microphone=()");
        // 接口响应不缓存，避免浏览器/代理缓存含个人信息的返回内容
        if (request.getRequestURI().startsWith("/api/")) {
            response.setHeader("Cache-Control", "no-store");
        }

        // 会话 CSRF Token 初始化
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SecurityUtils.SESSION_CSRF) == null) {
            session.setAttribute(SecurityUtils.SESSION_CSRF, UUID.randomUUID().toString());
        }

        filterChain.doFilter(request, response);
    }
}
