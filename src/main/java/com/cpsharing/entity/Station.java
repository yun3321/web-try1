package com.cpsharing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 充电站点：经纬度用于距离排序 */
public class Station {
    private Long id;
    private String name;
    private String address;
    private BigDecimal longitude;   // 经度
    private BigDecimal latitude;    // 纬度
    private String operatorName;
    private String openTime;
    private Integer status;         // 1 营业 0 停用
    private LocalDateTime createTime;

    // 查询时动态带出的字段
    private Double distanceKm;
    private Integer deviceTotal;
    private Integer deviceIdle;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
    public String getOpenTime() { return openTime; }
    public void setOpenTime(String openTime) { this.openTime = openTime; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
    public Integer getDeviceTotal() { return deviceTotal; }
    public void setDeviceTotal(Integer deviceTotal) { this.deviceTotal = deviceTotal; }
    public Integer getDeviceIdle() { return deviceIdle; }
    public void setDeviceIdle(Integer deviceIdle) { this.deviceIdle = deviceIdle; }
}
