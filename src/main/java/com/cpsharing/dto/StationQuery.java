package com.cpsharing.dto;

/** 站点查询条件：关键字、当前坐标、状态、价格时段、排序、分页 */
public class StationQuery {
    private String keyword;
    private Double lat;
    private Double lng;
    private Integer status;
    /** 数据隔离：站点管理员只能看到自己站点的数据 */
    private Long stationId;
    /** 筛选：当前时段有空闲桩 / 有快充 */
    private Boolean hasIdle;
    private Boolean hasFast;
    /** 当前电价时段：峰 / 平 / 谷（用于按价格排序） */
    private String priceType;
    /** 排序：distance 距离 / price 当前电价 / idle 空闲桩数 / rating 评分 / null 默认 */
    private String sort;
    private Integer page;
    private Integer size;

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
    public Boolean getHasIdle() { return hasIdle; }
    public void setHasIdle(Boolean hasIdle) { this.hasIdle = hasIdle; }
    public Boolean getHasFast() { return hasFast; }
    public void setHasFast(Boolean hasFast) { this.hasFast = hasFast; }
    public String getPriceType() { return priceType; }
    public void setPriceType(String priceType) { this.priceType = priceType; }
    public String getSort() { return sort; }
    public void setSort(String sort) { this.sort = sort; }
    public Integer getPage() { return page; }
    public void setPage(Integer page) { this.page = page; }
    public Integer getSize() { return size; }
    public void setSize(Integer size) { this.size = size; }

    public int getLimit() {
        int s = size == null || size < 1 ? 10 : size;
        return Math.min(s, 200);
    }

    /** MyBatis 取 #{q.offset} 靠 getter，必须叫 getOffset */
    public int getOffset() {
        int p = page == null || page < 1 ? 1 : page;
        return (p - 1) * getLimit();
    }

    public int offset() { return getOffset(); }

    public boolean hasLocation() {
        return lat != null && lng != null
                && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180;
    }
}
