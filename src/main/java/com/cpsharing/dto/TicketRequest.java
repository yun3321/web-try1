package com.cpsharing.dto;

/** 故障上报请求 */
public class TicketRequest {
    private Long deviceId;
    private String faultType;
    private String description;

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getFaultType() { return faultType; }
    public void setFaultType(String faultType) { this.faultType = faultType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
