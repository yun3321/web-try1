package com.cpsharing.dto;

/** 开始充电请求 */
public class ChargeRequest {
    private Long deviceId;
    private Long reservationId;   // 可为空：直接扫码充电

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public Long getReservationId() { return reservationId; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
}
