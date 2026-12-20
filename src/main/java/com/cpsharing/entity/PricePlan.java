package com.cpsharing.entity;

import java.math.BigDecimal;

/** 峰谷电价方案 */
public class PricePlan {
    private Long id;
    private String name;
    private String peakStart;
    private String peakEnd;
    private BigDecimal peakPrice;
    private BigDecimal flatPrice;
    private BigDecimal valleyPrice;
    private BigDecimal serviceFee;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPeakStart() { return peakStart; }
    public void setPeakStart(String peakStart) { this.peakStart = peakStart; }
    public String getPeakEnd() { return peakEnd; }
    public void setPeakEnd(String peakEnd) { this.peakEnd = peakEnd; }
    public BigDecimal getPeakPrice() { return peakPrice; }
    public void setPeakPrice(BigDecimal peakPrice) { this.peakPrice = peakPrice; }
    public BigDecimal getFlatPrice() { return flatPrice; }
    public void setFlatPrice(BigDecimal flatPrice) { this.flatPrice = flatPrice; }
    public BigDecimal getValleyPrice() { return valleyPrice; }
    public void setValleyPrice(BigDecimal valleyPrice) { this.valleyPrice = valleyPrice; }
    public BigDecimal getServiceFee() { return serviceFee; }
    public void setServiceFee(BigDecimal serviceFee) { this.serviceFee = serviceFee; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
