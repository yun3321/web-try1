package com.cpsharing.entity;

import java.time.LocalDateTime;

/** 站点评价 */
public class Eval {
    private Long id;
    private Long userId;
    private Long stationId;
    private Long deviceId;
    private Integer score;
    private String content;
    private LocalDateTime createTime;

    private String stationName;
    private String userName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
}
