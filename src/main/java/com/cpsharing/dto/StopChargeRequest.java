package com.cpsharing.dto;

/** 结束充电请求：录入模拟电量与时长 */
public class StopChargeRequest {
    private Long orderId;
    private Double powerKwh;
    private Integer durationMin;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Double getPowerKwh() { return powerKwh; }
    public void setPowerKwh(Double powerKwh) { this.powerKwh = powerKwh; }
    public Integer getDurationMin() { return durationMin; }
    public void setDurationMin(Integer durationMin) { this.durationMin = durationMin; }
}
