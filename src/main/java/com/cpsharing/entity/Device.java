package com.cpsharing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 充电桩：状态 0 空闲 1 占用 2 维护中 3 离线 */
public class Device {
    private Long id;
    private String deviceNo;
    private Long stationId;
    private String chargeType;     // DC 直流快充 / AC 交流慢充
    private BigDecimal powerKw;    // 额定功率 kW
    private Integer gunCount;      // 枪口数
    private Integer status;
    private LocalDateTime createTime;

    // 连表带出的站点名
    private String stationName;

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
}
