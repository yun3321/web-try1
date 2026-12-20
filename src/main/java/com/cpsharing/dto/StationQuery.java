package com.cpsharing.dto;

/** 站点查询条件：关键字、当前坐标、状态、分页 */
public class StationQuery {
    private String keyword;
    private Double lat;
    private Double lng;
    private Integer status;
    private Long stationId;
    private Integer page = 1;
    private Integer size = 10;

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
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
