package com.cpsharing.common;

import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * 登录 + RBAC 角色鉴权拦截器。
 *
 * 角色：PLATFORM_ADMIN（平台管理员）/ STATION_ADMIN（站点管理员）/ DRIVER（普通车主）。
 * 规则：
 * 1) 未登录访问 /api/** 一律 401；
 * 2) 系统管理 /api/admin/** 仅平台管理员；运营看板仅管理员；
 * 3) 站点、设备档案的增删改仅管理员，车主不得维护；
 * 4) 全量集合查询（全部预约 / 订单 / 工单 / 评价）仅管理员，车主只能访问本人 /my 数据；
 * 5) 工单派单 / 完成 / 关闭仅管理员；
 * 6) 所有状态变更请求（POST/PUT/DELETE）携带 CSRF Token 校验，防范跨站请求伪造。
 * 资源级水平越权（能否操作某条具体记录）由业务服务层按归属二次校验。
 */
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        // 静态资源与登录相关接口放行
        if (uri.startsWith("/api/auth/") || !uri.startsWith("/api/")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        SessionUser user = SecurityUtils.currentUser(request);
        if (session == null || user == null) {
            return deny(response, 401, "未登录，请先登录");
        }

        // 1) CSRF Token 校验：状态变更请求必须携带与会话一致的 Token
        String method = request.getMethod();
        if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method) || "DELETE".equals(method)) {
            String token = request.getHeader("X-CSRF-Token");
            String sessionToken = (String) session.getAttribute(SecurityUtils.SESSION_CSRF);
            if (sessionToken == null || !sessionToken.equals(token)) {
                return deny(response, 403, "请求校验失败，请刷新页面后重试");
            }
        }

        String role = user.getRole();
        boolean write = "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method);
        boolean isDriver = SessionUser.ROLE_DRIVER.equals(role);

        // 2) 系统管理接口：仅平台管理员
        if (uri.startsWith("/api/admin/") && !user.isPlatformAdmin()) {
            return deny(response, 403, "仅平台管理员可访问系统管理");
        }

        // 3) 运营看板：仅管理员
        if (uri.startsWith("/api/dashboard/") && !user.isAdmin()) {
            return deny(response, 403, "仅管理员可查看运营看板");
        }

        // 4) 站点 / 设备档案维护：车主不得增删改
        if (write && isDriver && (uri.startsWith("/api/stations") || uri.startsWith("/api/devices"))) {
            return deny(response, 403, "车主账号无权限维护站点与设备");
        }

        // 5) 全量集合查询：仅管理员；车主只能查看本人 /my 数据
        if (isDriver && isFullListUri(uri)) {
            return deny(response, 403, "普通用户只能查看本人相关数据");
        }

        // 6) 工单派发 / 完成 / 关闭：仅管理员
        if ((uri.startsWith("/api/tickets/") && (uri.endsWith("/assign") || uri.endsWith("/finish") || uri.endsWith("/close")))
                && !user.isAdmin()) {
            return deny(response, 403, "仅管理员可派发、完成或关闭工单");
        }

        return true;
    }

    /** 判断是否为跨用户的全量集合查询接口（不含 /my 个人口径） */
    private boolean isFullListUri(String uri) {
        return "/api/reservations".equals(uri)
                || "/api/orders".equals(uri)
                || "/api/tickets".equals(uri)
                || "/api/evals".equals(uri);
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
