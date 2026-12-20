package com.cpsharing.dto;

/** 预约请求 */
public class ReservationRequest {
    private Long deviceId;
    private String startTime;   // yyyy-MM-ddTHH:mm
    private Integer hours;      // 预约时长（小时）

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public Integer getHours() { return hours; }
    public void setHours(Integer hours) { this.hours = hours; }
}
