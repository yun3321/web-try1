package com.cpsharing.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 会话与鉴权辅助工具：统一从 Session 读取当前用户，集中角色判断与信息脱敏。
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static final String SESSION_USER_ID = "loginUser";
    public static final String SESSION_USERNAME = "username";
    public static final String SESSION_REAL_NAME = "loginName";
    public static final String SESSION_ROLE = "role";
    public static final String SESSION_STATION_ID = "stationId";
    public static final String SESSION_NICKNAME = "nickname";
    public static final String SESSION_AVATAR = "avatar";
    public static final String SESSION_VERSION = "sessionVersion";
    public static final String SESSION_CSRF = "csrfToken";
    public static final String SESSION_CAPTCHA = "captchaCode";
    public static final String SESSION_CAPTCHA_TIME = "captchaTime";

    /** 验证码有效期（分钟） */
    public static final long CAPTCHA_EXPIRE_MINUTES = 5;

    /** 从会话组装当前用户；未登录返回 null。 */
    public static SessionUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object id = session.getAttribute(SESSION_USER_ID);
        if (id == null) return null;
        Long uid = ((Number) id).longValue();
        String username = (String) session.getAttribute(SESSION_USERNAME);
        String realName = (String) session.getAttribute(SESSION_REAL_NAME);
        String role = (String) session.getAttribute(SESSION_ROLE);
        Object stationId = session.getAttribute(SESSION_STATION_ID);
        Long sid = stationId == null ? null : ((Number) stationId).longValue();
        return new SessionUser(uid, username, realName, role, sid);
    }

    /** 手机号脱敏：138****0003 */
    public static String maskPhone(String phone) {
        if (phone == null) return null;
        String p = phone.trim();
        if (p.length() != 11) return p;
        return p.substring(0, 3) + "****" + p.substring(7);
    }

    /** 姓名脱敏：张*、欧阳** */
    public static String maskName(String name) {
        if (name == null) return null;
        String n = name.trim();
        if (n.isEmpty()) return n;
        if (n.length() == 1) return n + "*";
        return n.charAt(0) + "*".repeat(Math.max(1, n.length() - 1));
    }

    /** 账号脱敏：保留前 3 位，其余打码，用于日志等非展示场景 */
    public static String maskAccount(String account) {
        if (account == null) return null;
        String a = account.trim();
        if (a.length() <= 3) return "***";
        return a.substring(0, 3) + "***";
    }
}
