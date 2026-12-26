package com.cpsharing.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * 登录 + 角色校验拦截器。
 * 规则：
 *   1) 未登录访问 /api/** 一律 401
 *   2) 管理类接口（/api/admin/**）仅平台管理员；站点/设备写操作不允许车主
 *   3) 工单派发与关闭仅管理员
 *   4) 站点管理员的数据隔离在 Controller / Service 的 Scope 中进一步校验（只能看自己站点）
 */
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        // 静态资源与登录相关接口放行
        if (uri.startsWith("/api/auth/") || !uri.startsWith("/api/")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loginUser") == null) {
            return deny(response, 401, "未登录，请先登录");
        }

        String role = String.valueOf(session.getAttribute("role"));
        String method = request.getMethod();
        boolean write = "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method);
        boolean isDriver = "DRIVER".equals(role);

        // 1) 系统管理接口：仅平台管理员
        if (uri.startsWith("/api/admin/") && !"PLATFORM_ADMIN".equals(role)) {
            return deny(response, 403, "仅平台管理员可访问系统管理");
        }

        // 2) 站点 / 设备档案维护：车主不得增删改
        if (write && isDriver && (uri.startsWith("/api/stations") || uri.startsWith("/api/devices"))) {
            return deny(response, 403, "车主账号无权限维护站点与设备");
        }

        // 3) 工单派发与关闭：仅管理员
        if (uri.startsWith("/api/tickets/") && (uri.endsWith("/assign") || uri.endsWith("/close"))
                && !"PLATFORM_ADMIN".equals(role) && !"STATION_ADMIN".equals(role)) {
            return deny(response, 403, "仅管理员可派发或关闭工单");
        }

        // 4) 站点 / 设备 / 工单 / 订单的写操作：车主不能改站点档案（前端已隐藏入口，这里兜底）
        if (write && isDriver && (uri.startsWith("/api/tickets/") && uri.endsWith("/finish"))) {
            return deny(response, 403, "仅管理员可完成工单");
        }

        return true;
    }

    private boolean deny(HttpServletResponse response, int code, String msg) throws Exception {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + msg + "\"}");
        return false;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    }
}
