package com.cpsharing.service;

import com.cpsharing.entity.PricePlan;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** 峰谷电价时段判定（与 BillingService 保持同一口径） */
public final class PricingHelper {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private PricingHelper() {
    }

    /** 判断某时刻处于峰 / 谷，其余为平 */
    public static String judgePriceType(LocalTime t) {
        boolean peak = (!t.isBefore(LocalTime.of(8, 0)) && t.isBefore(LocalTime.of(11, 0)))
                || (!t.isBefore(LocalTime.of(18, 0)) && t.isBefore(LocalTime.of(21, 0)));
        boolean valley = t.isAfter(LocalTime.of(23, 0)) || t.isBefore(LocalTime.of(7, 0));
        if (peak) return "峰";
        if (valley) return "谷";
        return "平";
    }

    public static String judgePriceTypeNow() {
        return judgePriceType(LocalTime.now());
    }

    public static String label(String priceType) {
        if ("峰".equals(priceType)) return "峰段";
        if ("谷".equals(priceType)) return "谷段";
        return "平段";
    }

    /**
     * 当前时段的电价信息。
     * 说明：<b>当前时段</b>指的是按本地时间与峰谷规则算出的峰/平/谷。
     */
    public static PriceInfo current(PricePlan plan) {
        PriceInfo info = new PriceInfo();
        if (plan == null) {
            return info;
        }
        String type = judgePriceTypeNow();
        info.priceType = type;
        info.priceTypeLabel = label(type);
        info.price = plan.totalPrice(type);
        info.peakPrice = plan.totalPrice("峰");
        info.flatPrice = plan.totalPrice("平");
        info.valleyPrice = plan.totalPrice("谷");
        info.peakStart = plan.getPeakStart() == null ? "08:00" : plan.getPeakStart();
        info.peakEnd = plan.getPeakEnd() == null ? "21:00" : plan.getPeakEnd();
        info.serviceFee = plan.getServiceFee();
        info.planName = plan.getName();
        return info;
    }

    /** 电价信息（用于找桩结果展示） */
    public static class PriceInfo {
        public String priceType;
        public String priceTypeLabel;
        public java.math.BigDecimal price;
        public java.math.BigDecimal peakPrice;
        public java.math.BigDecimal flatPrice;
        public java.math.BigDecimal valleyPrice;
        public String peakStart;
        public String peakEnd;
        public java.math.BigDecimal serviceFee;
        public String planName;

        public String getPriceType() { return priceType; }
        public String getPriceTypeLabel() { return priceTypeLabel; }
        public java.math.BigDecimal getPrice() { return price; }
        public java.math.BigDecimal getPeakPrice() { return peakPrice; }
        public java.math.BigDecimal getFlatPrice() { return flatPrice; }
        public java.math.BigDecimal getValleyPrice() { return valleyPrice; }
        public String getPeakStart() { return peakStart; }
        public String getPeakEnd() { return peakEnd; }
        public java.math.BigDecimal getServiceFee() { return serviceFee; }
        public String getPlanName() { return planName; }
    }
}
