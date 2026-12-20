package com.cpsharing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 充电订单：状态 0充电中 1待支付 2已支付 3已取消 */
public class ChargingOrder {
    private Long id;
    private String orderNo;
    private Long userId;
    private Long deviceId;
    private Long stationId;
    private Long reservationId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal powerKwh;
    private Integer durationMin;
    private BigDecimal elecFee;
    private BigDecimal serviceFee;
    private BigDecimal totalFee;
    private String priceType;
    private Integer status;
    private LocalDateTime payTime;
    private LocalDateTime createTime;

    // 连表带出
    private String deviceNo;
    private String stationName;
    private String userName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public Long getReservationId() { return reservationId; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public BigDecimal getPowerKwh() { return powerKwh; }
    public void setPowerKwh(BigDecimal powerKwh) { this.powerKwh = powerKwh; }
    public Integer getDurationMin() { return durationMin; }
    public void setDurationMin(Integer durationMin) { this.durationMin = durationMin; }
    public BigDecimal getElecFee() { return elecFee; }
    public void setElecFee(BigDecimal elecFee) { this.elecFee = elecFee; }
    public BigDecimal getServiceFee() { return serviceFee; }
    public void setServiceFee(BigDecimal serviceFee) { this.serviceFee = serviceFee; }
    public BigDecimal getTotalFee() { return totalFee; }
    public void setTotalFee(BigDecimal totalFee) { this.totalFee = totalFee; }
    public String getPriceType() { return priceType; }
    public void setPriceType(String priceType) { this.priceType = priceType; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getPayTime() { return payTime; }
    public void setPayTime(LocalDateTime payTime) { this.payTime = payTime; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public String getDeviceNo() { return deviceNo; }
    public void setDeviceNo(String deviceNo) { this.deviceNo = deviceNo; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
}
