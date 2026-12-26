package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.dto.StationQuery;
import com.cpsharing.entity.Device;
import com.cpsharing.entity.PricePlan;
import com.cpsharing.entity.Station;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.PricePlanMapper;
import com.cpsharing.mapper.StationMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 就近找桩：根据用户当前位置（经纬度）计算到各站点的距离，
 * 返回最近的若干站点，并附带价格、空闲桩、快充、评分等信息。
 */
@Service
public class GeoService {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private final StationMapper stationMapper;
    private final DeviceMapper deviceMapper;
    private final PricePlanMapper pricePlanMapper;

    public GeoService(StationMapper stationMapper, DeviceMapper deviceMapper, PricePlanMapper pricePlanMapper) {
        this.stationMapper = stationMapper;
        this.deviceMapper = deviceMapper;
        this.pricePlanMapper = pricePlanMapper;
    }

    /** 当前位置附近的充电站（按距离升序） */
    public Map<String, Object> nearby(Double lat, Double lng, Integer limit,
                                      Boolean idleOnly, Boolean fastOnly, Double maxKm) {
        if (lat == null || lng == null) {
            throw new BizException("请先获取当前位置");
        }
        if (lat < -90 || lat > 90) {
            throw new BizException("纬度不合法");
        }
        if (lng < -180 || lng > 180) {
            throw new BizException("经度不合法");
        }
        int lim = limit == null || limit < 1 ? 5 : Math.min(limit, 20);

        StationQuery q = new StationQuery();
        q.setPage(1);
        q.setSize(200);
        q.setStatus(1);
        List<Station> all = stationMapper.selectPage(q);
        PricePlan plan = pricePlanMapper.selectActive();
        PricingHelper.PriceInfo priceInfo = PricingHelper.current(plan);

        List<Station> result = new ArrayList<>();
        for (Station s : all) {
            if (s.getLatitude() == null || s.getLongitude() == null) {
                continue;
            }
            double d = haversine(lat, lng, s.getLatitude().doubleValue(), s.getLongitude().doubleValue());
            s.setDistanceKm(Math.round(d * 1000.0) / 1000.0);
            if (maxKm != null && d > maxKm) {
                continue;
            }
            if (Boolean.TRUE.equals(idleOnly) && (s.getDeviceIdle() == null || s.getDeviceIdle() <= 0)) {
                continue;
            }
            if (Boolean.TRUE.equals(fastOnly) && (s.getDcCount() == null || s.getDcCount() <= 0)) {
                continue;
            }
            s.setPriceType(priceInfo.getPriceType());
            s.setCurrentPrice(priceInfo.getPrice());
            s.setPeakPrice(priceInfo.getPeakPrice());
            s.setFlatPrice(priceInfo.getFlatPrice());
            s.setValleyPrice(priceInfo.getValleyPrice());
            s.setServiceFee(priceInfo.getServiceFee());
            result.add(s);
        }
        result.sort(Comparator.comparingDouble(Station::getDistanceKmSafe));
        if (result.size() > lim) {
            result = new ArrayList<>(result.subList(0, lim));
        }

        // 为每个站点补充空闲桩详情（最近的空闲桩、最快功率）
        for (Station s : result) {
            List<Device> idle = deviceMapper.selectIdleByStation(s.getId());
            s.setDeviceIdle(idle.size());
            Device nearest = null;
            Device fastest = null;
            for (Device d : idle) {
                if (nearest == null) {
                    nearest = d;
                }
                if (fastest == null || (d.getPowerKw() != null
                        && (fastest.getPowerKw() == null
                        || d.getPowerKw().compareTo(fastest.getPowerKw()) > 0))) {
                    fastest = d;
                }
            }
            s.setNearestIdleDeviceNo(nearest == null ? null : nearest.getDeviceNo());
            s.setFastestIdleDeviceNo(fastest == null ? null : fastest.getDeviceNo());
            s.setFastestIdlePower(fastest == null ? null : fastest.getPowerKw());
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("lat", lat);
        out.put("lng", lng);
        out.put("priceType", priceInfo.getPriceType());
        out.put("priceTypeLabel", priceInfo.getPriceTypeLabel());
        out.put("currentPrice", priceInfo.getPrice());
        out.put("peakPrice", priceInfo.getPeakPrice());
        out.put("flatPrice", priceInfo.getFlatPrice());
        out.put("valleyPrice", priceInfo.getValleyPrice());
        out.put("serviceFee", priceInfo.getServiceFee());
        out.put("planName", priceInfo.getPlanName());
        out.put("stations", result);
        out.put("total", result.size());
        return out;
    }

    public static double haversine(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    /** 把价格数值规整为两位小数 */
    public static BigDecimal money(BigDecimal v) {
        return v == null ? null : v.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
