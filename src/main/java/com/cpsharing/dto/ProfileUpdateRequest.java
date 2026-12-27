package com.cpsharing.dto;

/** 个人中心资料修改请求 */
public class ProfileUpdateRequest {
    private String nickname;
    private String realName;
    private String phone;

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
