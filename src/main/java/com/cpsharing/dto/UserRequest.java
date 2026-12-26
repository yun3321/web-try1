package com.cpsharing.dto;

/** 平台管理员：新建 / 修改用户 */
public class UserRequest {
    private String username;
    private String password;
    private String realName;
    private String phone;
    /** PLATFORM_ADMIN / STATION_ADMIN / DRIVER */
    private String role;
    /** 站点管理员所属站点 */
    private Long stationId;
    /** 1 正常 0 禁用 */
    private Integer status;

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
}
