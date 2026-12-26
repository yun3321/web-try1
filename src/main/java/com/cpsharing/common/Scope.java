package com.cpsharing.common;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 当前登录用户的数据范围。
 * 站点管理员只能看到自己站点（stationId）的数据；平台管理员不加限制（stationId = null）。
 */
public final class Scope {

    private final Long userId;
    private final String role;
    private final Long stationId;
    private final String username;
    private final String ip;

    private Scope(Long userId, String role, Long stationId, String username, String ip) {
        this.userId = userId;
        this.role = role;
        this.stationId = stationId;
        this.username = username;
        this.ip = ip;
    }

    public static Scope of(HttpServletRequest request) {
        Object uid = request.getSession(false) == null ? null : request.getSession(false).getAttribute("loginUser");
        Object role = request.getSession(false) == null ? null : request.getSession(false).getAttribute("role");
        Object sid = request.getSession(false) == null ? null : request.getSession(false).getAttribute("stationId");
        Object uname = request.getSession(false) == null ? null : request.getSession(false).getAttribute("username");
        Long userId = uid instanceof Number ? ((Number) uid).longValue() : null;
        Long stationId = sid instanceof Number ? ((Number) sid).longValue() : null;
        return new Scope(userId, role == null ? "" : String.valueOf(role), stationId,
                uname == null ? "" : String.valueOf(uname), request.getRemoteAddr());
    }

    public Long getUserId() { return userId; }
    public String getRole() { return role; }
    public Long getStationId() { return stationId; }
    public String getUsername() { return username; }
    public String getIp() { return ip; }

    public boolean isPlatformAdmin() { return "PLATFORM_ADMIN".equals(role); }
    public boolean isStationAdmin() { return "STATION_ADMIN".equals(role); }
    public boolean isDriver() { return "DRIVER".equals(role); }
    public boolean isAdmin() { return isPlatformAdmin() || isStationAdmin(); }

    /**
     * 管理视图下的有效站点过滤：
     * - 平台管理员：返回 null（全部）
     * - 站点管理员：返回自己的站点
     */
    public Long getScopeStationId() {
        if (isPlatformAdmin()) {
            return null;
        }
        if (isStationAdmin()) {
            return stationId;
        }
        return null;
    }

    /** 站点管理员只能操作自己的站点；不是自己的站点则抛 403 */
    public void assertOwnStation(Long stationId) {
        if (isPlatformAdmin()) {
            return;
        }
        if (isStationAdmin() && (stationId == null || !stationId.equals(this.stationId))) {
            throw new BizException(403, "无权操作该站点，你只能管理自己的站点");
        }
    }
}
