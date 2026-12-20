package com.cpsharing.entity;

import java.time.LocalDateTime;

/** 充电预约记录：状态 0待签到 1已签到 2已完成 3超时释放 4已取消 */
public class Reservation {
    private Long id;
    private Long userId;
    private Long deviceId;
    private Long stationId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    private Integer queueNo;
    private LocalDateTime createTime;

    // 连表带出
    private String deviceNo;
    private String stationName;
    private String userName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getQueueNo() { return queueNo; }
    public void setQueueNo(Integer queueNo) { this.queueNo = queueNo; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public String getDeviceNo() { return deviceNo; }
    public void setDeviceNo(String deviceNo) { this.deviceNo = deviceNo; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
}
