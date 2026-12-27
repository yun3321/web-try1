package com.cpsharing.entity;

import java.time.LocalDateTime;

/** 用户表（骨架阶段明文密码仅供演示，正式版改 BCrypt） */
public class SysUser {
    private Long id;
    private String username;
    private String password;
    private String realName;
    private String phone;
    private String role;          // PLATFORM_ADMIN / STATION_ADMIN / DRIVER
    private Long stationId;       // 站点管理员所属站点
    private Integer status;       // 1 正常 0 禁用
    private LocalDateTime createTime;
    private String nickname;        // 昵称（前端展示名，可在个人中心修改）
    private String avatar;          // 头像文件名
    private LocalDateTime lastLoginTime;
    private String lastLoginIp;
    private Integer sessionVersion; // 会话版本：改密/改角色后递增
    private Integer loginFail;      // 连续失败次数
    private LocalDateTime lockUntil; // 锁定截止时间
    private String stationName;     // 连表带出：站点管理员所属站点名

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public Integer getLoginFail() { return loginFail; }
    public void setLoginFail(Integer loginFail) { this.loginFail = loginFail; }
    public LocalDateTime getLockUntil() { return lockUntil; }
    public void setLockUntil(LocalDateTime lockUntil) { this.lockUntil = lockUntil; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public LocalDateTime getLastLoginTime() { return lastLoginTime; }
    public void setLastLoginTime(LocalDateTime lastLoginTime) { this.lastLoginTime = lastLoginTime; }
    public String getLastLoginIp() { return lastLoginIp; }
    public void setLastLoginIp(String lastLoginIp) { this.lastLoginIp = lastLoginIp; }
    public Integer getSessionVersion() { return sessionVersion; }
    public void setSessionVersion(Integer sessionVersion) { this.sessionVersion = sessionVersion; }
}
