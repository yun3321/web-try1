package com.cpsharing.dto;

/** 找桩查询条件：按当前坐标返回最近的充电站及价格、空闲桩数等 */
public class NearbyQuery {
    private Double lat;
    private Double lng;
    /** 返回条数，默认 5，最大 20 */
    private Integer limit;
    /** 只返回有空闲桩的站点 */
    private Boolean idleOnly;
    /** 只返回有快充的站点 */
    private Boolean fastOnly;
    /** 距离上限（公里），可选 */
    private Double maxKm;

    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
    public Integer getLimit() { return limit; }
    public void setLimit(Integer limit) { this.limit = limit; }
    public Boolean getIdleOnly() { return idleOnly; }
    public void setIdleOnly(Boolean idleOnly) { this.idleOnly = idleOnly; }
    public Boolean getFastOnly() { return fastOnly; }
    public void setFastOnly(Boolean fastOnly) { this.fastOnly = fastOnly; }
    public Double getMaxKm() { return maxKm; }
    public void setMaxKm(Double maxKm) { this.maxKm = maxKm; }

    public int getLimitValue() {
        int l = limit == null || limit < 1 ? 5 : limit;
        return Math.min(l, 20);
    }
}
