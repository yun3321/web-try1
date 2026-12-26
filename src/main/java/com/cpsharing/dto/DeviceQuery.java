package com.cpsharing.dto;

/** 设备查询条件 */
public class DeviceQuery {
    private Long stationId;
    private String chargeType;
    private Integer status;
    private String keyword;
    private Integer page;
    private Integer size;

    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public String getChargeType() { return chargeType; }
    public void setChargeType(String chargeType) { this.chargeType = chargeType; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public Integer getPage() { return page; }
    public void setPage(Integer page) { this.page = page; }
    public Integer getSize() { return size; }
    public void setSize(Integer size) { this.size = size; }

    public int getLimit() {
        int s = size == null || size < 1 ? 10 : size;
        return Math.min(s, 500);
    }

    /** MyBatis 取 #{q.offset} 靠 getter，必须叫 getOffset */
    public int getOffset() {
        int p = page == null || page < 1 ? 1 : page;
        return (p - 1) * getLimit();
    }

    public int offset() { return getOffset(); }
}
