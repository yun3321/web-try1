package com.cpsharing.dto;

/** 设备查询条件 */
public class DeviceQuery {
    private Long stationId;
    private String chargeType;
    private Integer status;
    private Integer page = 1;
    private Integer size = 10;

    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public String getChargeType() { return chargeType; }
    public void setChargeType(String chargeType) { this.chargeType = chargeType; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getPage() { return page; }
    public void setPage(Integer page) { this.page = page; }
    public Integer getSize() { return size; }
    public void setSize(Integer size) { this.size = size; }

    /** MyBatis 取 #{q.offset} 靠 getter，必须叫 getOffset */
    public int getOffset() {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        return (p - 1) * s;
    }

    public int offset() {
        return getOffset();
    }
}
