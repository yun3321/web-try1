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
 * 2) 所有状态变更请求（POST/PUT/PATCH/DELETE）校验 CSRF Token，防范跨站请求伪造；
 * 3) 系统管理 /api/admin/** 仅平台管理员；运营看板仅管理员；
 * 4) 站点、设备档案的增删改仅管理员，车主不得维护；
 * 5) 全量订单 / 预约列表仅管理员，车主只能访问本人 /my 数据；
 *    工单列表对车主只返回本人上报的工单（控制层按 reporterId 过滤）；
 * 6) 工单派单 / 完成 / 关闭仅管理员；超时预约释放仅管理员；
 * 7) 资源级水平越权（能否操作某条具体记录）由业务服务层按归属二次校验。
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
        SessionUser user = SecurityUtils.currentUser(request);
        if (session == null || user == null) {
            return deny(response, 401, "未登录，请先登录");
        }

        String method = request.getMethod();
        boolean write = "POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)
                || "DELETE".equals(method);

        // 1) CSRF Token 校验：状态变更请求必须携带与会话一致的 Token
        if (write) {
            String token = request.getHeader("X-CSRF-Token");
            String sessionToken = (String) session.getAttribute(SecurityUtils.SESSION_CSRF);
            if (sessionToken == null || !sessionToken.equals(token)) {
                return deny(response, 403, "请求校验失败，请刷新页面后重试");
            }
        }

        boolean isDriver = SessionUser.ROLE_DRIVER.equals(user.getRole());
        boolean isAdmin = user.isAdmin();

        // 2) 系统管理接口：仅平台管理员
        if (uri.startsWith("/api/admin/") && !user.isPlatformAdmin()) {
            return deny(response, 403, "仅平台管理员可访问系统管理");
        }

        // 3) 运营看板：仅管理员（含站点管理员，其数据范围由 Scope 限制到本站）
        if ((uri.startsWith("/api/dashboard/") || uri.startsWith("/api/devices/dashboard/")) && !isAdmin) {
            return deny(response, 403, "仅管理员可查看运营看板");
        }

        // 4) 站点 / 设备档案维护：车主不得增删改
        if (write && isDriver && (uri.startsWith("/api/stations") || uri.startsWith("/api/devices"))) {
            return deny(response, 403, "车主账号无权限维护站点与设备");
        }

        // 5) 全量集合查询：仅管理员；车主只能查看本人 /my 数据
        if ("GET".equals(method) && isDriver
                && ("/api/reservations".equals(uri) || "/api/orders".equals(uri))) {
            return deny(response, 403, "普通用户只能查看本人相关数据");
        }

        // 5.1) 订单导出仅管理员可用（站点管理员范围由服务层按站点隔离）
        if ("/api/orders/export".equals(uri) && !isAdmin) {
            return deny(response, 403, "仅管理员可导出订单数据");
        }

        // 6) 超时预约释放属于管理员维护操作
        if ("/api/reservations/release-timeout".equals(uri) && !isAdmin) {
            return deny(response, 403, "仅管理员可执行超时预约释放");
        }

        // 7) 工单派发 / 完成 / 关闭：仅管理员
        if (uri.startsWith("/api/tickets/")
                && (uri.endsWith("/assign") || uri.endsWith("/finish") || uri.endsWith("/close"))
                && !isAdmin) {
            return deny(response, 403, "仅管理员可派发、完成或关闭工单");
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
