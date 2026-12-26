package com.cpsharing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 充电站点：经纬度用于距离排序，附带空闲桩、价格、评分等展示字段 */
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
    private Integer deviceBusy;
    private Integer deviceMaint;
    private Integer deviceOffline;
    private Integer dcCount;
    private Integer acCount;
    private Double avgScore;
    private Integer evalCount;
    /** 当前时段（峰/平/谷）每度合价 = 电价 + 服务费 */
    private BigDecimal currentPrice;
    private String priceType;
    private BigDecimal peakPrice;
    private BigDecimal flatPrice;
    private BigDecimal valleyPrice;
    private BigDecimal serviceFee;
    /** 找桩卡片上显示的那个空闲桩编号 */
    private String nearestIdleDeviceNo;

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
    public Integer getDeviceBusy() { return deviceBusy; }
    public void setDeviceBusy(Integer deviceBusy) { this.deviceBusy = deviceBusy; }
    public Integer getDeviceMaint() { return deviceMaint; }
    public void setDeviceMaint(Integer deviceMaint) { this.deviceMaint = deviceMaint; }
    public Integer getDeviceOffline() { return deviceOffline; }
    public void setDeviceOffline(Integer deviceOffline) { this.deviceOffline = deviceOffline; }
    public Integer getDcCount() { return dcCount; }
    public void setDcCount(Integer dcCount) { this.dcCount = dcCount; }
    public Integer getAcCount() { return acCount; }
    public void setAcCount(Integer acCount) { this.acCount = acCount; }
    public Double getAvgScore() { return avgScore; }
    public Double getDistanceKmSafe() { return distanceKm == null ? 0.0 : distanceKm; }
    public void setAvgScore(Double avgScore) { this.avgScore = avgScore; }
    public Integer getEvalCount() { return evalCount; }
    public void setEvalCount(Integer evalCount) { this.evalCount = evalCount; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(BigDecimal currentPrice) { this.currentPrice = currentPrice; }
    public String getPriceType() { return priceType; }
    public void setPriceType(String priceType) { this.priceType = priceType; }
    public BigDecimal getPeakPrice() { return peakPrice; }
    public void setPeakPrice(BigDecimal peakPrice) { this.peakPrice = peakPrice; }
    public BigDecimal getFlatPrice() { return flatPrice; }
    public void setFlatPrice(BigDecimal flatPrice) { this.flatPrice = flatPrice; }
    public BigDecimal getValleyPrice() { return valleyPrice; }
    public void setValleyPrice(BigDecimal valleyPrice) { this.valleyPrice = valleyPrice; }
    public BigDecimal getServiceFee() { return serviceFee; }
    public void setServiceFee(BigDecimal serviceFee) { this.serviceFee = serviceFee; }
    public String getNearestIdleDeviceNo() { return nearestIdleDeviceNo; }
    public void setNearestIdleDeviceNo(String nearestIdleDeviceNo) { this.nearestIdleDeviceNo = nearestIdleDeviceNo; }

    /** 找桩：当前空闲桩中功率最大的那台（最快的快充） */
    private String fastestIdleDeviceNo;
    private BigDecimal fastestIdlePower;

    public String getFastestIdleDeviceNo() { return fastestIdleDeviceNo; }
    public void setFastestIdleDeviceNo(String fastestIdleDeviceNo) { this.fastestIdleDeviceNo = fastestIdleDeviceNo; }
    public BigDecimal getFastestIdlePower() { return fastestIdlePower; }
    public void setFastestIdlePower(BigDecimal fastestIdlePower) { this.fastestIdlePower = fastestIdlePower; }
}
