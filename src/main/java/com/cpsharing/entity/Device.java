package com.cpsharing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 充电桩：状态 0 空闲 1 占用 2 维护中 3 离线，附带所属站点的经纬度用于就近展示 */
public class Device {
    private Long id;
    private String deviceNo;
    private Long stationId;
    private String chargeType;     // DC 直流快充 / AC 交流慢充
    private BigDecimal powerKw;    // 额定功率 kW
    private Integer gunCount;      // 枪口数
    private Integer status;
    private LocalDateTime createTime;

    // 连表带出的站点信息
    private String stationName;
    private String stationAddress;
    private BigDecimal stationLng;
    private BigDecimal stationLat;
    private String stationOperator;
    private Integer stationStatus;
    private Double distanceKm;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDeviceNo() { return deviceNo; }
    public void setDeviceNo(String deviceNo) { this.deviceNo = deviceNo; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public String getChargeType() { return chargeType; }
    public void setChargeType(String chargeType) { this.chargeType = chargeType; }
    public BigDecimal getPowerKw() { return powerKw; }
    public void setPowerKw(BigDecimal powerKw) { this.powerKw = powerKw; }
    public Integer getGunCount() { return gunCount; }
    public void setGunCount(Integer gunCount) { this.gunCount = gunCount; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getStationAddress() { return stationAddress; }
    public void setStationAddress(String stationAddress) { this.stationAddress = stationAddress; }
    public BigDecimal getStationLng() { return stationLng; }
    public void setStationLng(BigDecimal stationLng) { this.stationLng = stationLng; }
    public BigDecimal getStationLat() { return stationLat; }
    public void setStationLat(BigDecimal stationLat) { this.stationLat = stationLat; }
    public String getStationOperator() { return stationOperator; }
    public void setStationOperator(String stationOperator) { this.stationOperator = stationOperator; }
    public Integer getStationStatus() { return stationStatus; }
    public void setStationStatus(Integer stationStatus) { this.stationStatus = stationStatus; }
    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
}
