package com.cpsharing.common.security;

/**
 * 当前登录用户的会话快照。
 * 只存放鉴权与业务归属判断所需的最小信息，绝不存放密码等敏感凭据。
 */
public class SessionUser {

    /** 角色：平台管理员 */
    public static final String ROLE_PLATFORM_ADMIN = "PLATFORM_ADMIN";
    /** 角色：站点管理员 */
    public static final String ROLE_STATION_ADMIN = "STATION_ADMIN";
    /** 角色：普通车主（普通用户） */
    public static final String ROLE_DRIVER = "DRIVER";

    private final Long id;
    private final String username;
    private final String realName;
    private final String role;
    private final Long stationId;

    public SessionUser(Long id, String username, String realName, String role, Long stationId) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.role = role;
        this.stationId = stationId;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getRealName() { return realName; }
    public String getRole() { return role; }
    public Long getStationId() { return stationId; }

    public boolean isPlatformAdmin() { return ROLE_PLATFORM_ADMIN.equals(role); }
    public boolean isStationAdmin() { return ROLE_STATION_ADMIN.equals(role); }
    public boolean isAdmin() { return isPlatformAdmin() || isStationAdmin(); }

    /** 是否为站点管理员（用于按所属站点做数据隔离） */
    public boolean isScopedToStation() { return isStationAdmin(); }
}
