package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.Geo;
import com.cpsharing.common.PageResult;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.StationQuery;
import com.cpsharing.entity.PricePlan;
import com.cpsharing.entity.Station;
import com.cpsharing.mapper.PricePlanMapper;
import com.cpsharing.mapper.StationMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

@Service
public class StationService {

    private final StationMapper stationMapper;
    private final PricePlanMapper pricePlanMapper;

    public StationService(StationMapper stationMapper, PricePlanMapper pricePlanMapper) {
        this.stationMapper = stationMapper;
        this.pricePlanMapper = pricePlanMapper;
    }

    /**
     * 分页查询：支持关键字、状态、空闲/快充过滤，按距离 / 空闲 / 评分排序。
     * 排序在 SQL 里完成，保证分页结果正确。
     */
    public PageResult<Station> page(StationQuery query) {
        if (query == null) {
            query = new StationQuery();
        }
        if (!query.hasLocation()) {
            query.setLat(null);
            query.setLng(null);
        }
        if (query.getSort() != null && !query.getSort().isEmpty()) {
            String sort = query.getSort();
            if (!"distance".equals(sort) && !"price".equals(sort)
                    && !"idle".equals(sort) && !"rating".equals(sort)) {
                query.setSort(null);
            }
        }
        // 距离排序必须有坐标，否则退化为默认排序
        if ("distance".equals(query.getSort()) && !query.hasLocation()) {
            query.setSort(null);
        }
        List<Station> list = stationMapper.selectPage(query);
        long total = stationMapper.countPage(query);
        fillPrice(list);
        return new PageResult<>(list, total,
                query.getPage() == null ? 1 : query.getPage(),
                query.getSize() == null ? 10 : query.getSize());
    }

    /** 为站点补充"当前时段价格"字段并规整距离 */
    private void fillPrice(List<Station> list) {
        PricePlan plan = pricePlanMapper.selectActive();
        PricingHelper.PriceInfo info = PricingHelper.current(plan);
        for (Station s : list) {
            s.setPriceType(info.getPriceType());
            s.setCurrentPrice(info.getPrice());
            s.setPeakPrice(info.getPeakPrice());
            s.setFlatPrice(info.getFlatPrice());
            s.setValleyPrice(info.getValleyPrice());
            s.setServiceFee(info.getServiceFee());
            if (s.getDistanceKm() != null) {
                s.setDistanceKm(Geo.round(s.getDistanceKm(), 3));
            }
            s.setAvgScore(s.getAvgScore() == null ? 0.0 : s.getAvgScore());
            s.setDeviceTotal(s.getDeviceTotal() == null ? 0 : s.getDeviceTotal());
            s.setDeviceIdle(s.getDeviceIdle() == null ? 0 : s.getDeviceIdle());
            s.setDcCount(s.getDcCount() == null ? 0 : s.getDcCount());
            s.setAcCount(s.getAcCount() == null ? 0 : s.getAcCount());
        }
    }

    public Station detail(Long id) {
        Station s = stationMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "站点不存在");
        }
        fillPrice(Collections.singletonList(s));
        return s;
    }

    public void save(Station station) {
        if (station == null) {
            throw new BizException("站点信息不能为空");
        }
        if (station.getName() == null || station.getName().trim().isEmpty()) {
            throw new BizException("站点名称不能为空");
        }
        station.setName(station.getName().trim());
        ValidationUtil.checkSafeText(station.getName(), 100, "站点名称");
        if (station.getLongitude() == null || station.getLatitude() == null) {
            throw new BizException("经纬度不能为空，否则无法计算距离");
        }
        validateCoord(station.getLongitude(), station.getLatitude());
        if (station.getAddress() == null || station.getAddress().trim().isEmpty()) {
            station.setAddress("");
        } else {
            station.setAddress(station.getAddress().trim());
        }
        ValidationUtil.checkSafeText(station.getAddress(), 200, "站点地址");
        if (station.getOperatorName() != null) {
            station.setOperatorName(station.getOperatorName().trim());
            ValidationUtil.checkSafeText(station.getOperatorName(), 100, "运营商");
        }
        if (station.getStatus() == null) {
            station.setStatus(1);
        }
        if (station.getStatus() != 0 && station.getStatus() != 1) {
            throw new BizException("站点状态只能是 1（营业）或 0（停用）");
        }
        if (station.getOpenTime() == null || station.getOpenTime().trim().isEmpty()) {
            station.setOpenTime("00:00-24:00");
        } else {
            station.setOpenTime(station.getOpenTime().trim());
        }
        ValidationUtil.checkSafeText(station.getOpenTime(), 50, "营业时间");
        stationMapper.insert(station);
    }

    public void update(Station station) {
        if (station == null || station.getId() == null) {
            throw new BizException("缺少站点编号");
        }
        detail(station.getId());
        if (station.getName() == null || station.getName().trim().isEmpty()) {
            throw new BizException("站点名称不能为空");
        }
        station.setName(station.getName().trim());
        ValidationUtil.checkSafeText(station.getName(), 100, "站点名称");
        if (station.getLongitude() == null || station.getLatitude() == null) {
            throw new BizException("经纬度不能为空");
        }
        validateCoord(station.getLongitude(), station.getLatitude());
        if (station.getAddress() != null) {
            station.setAddress(station.getAddress().trim());
            ValidationUtil.checkSafeText(station.getAddress(), 200, "站点地址");
        }
        if (station.getOperatorName() != null) {
            station.setOperatorName(station.getOperatorName().trim());
            ValidationUtil.checkSafeText(station.getOperatorName(), 100, "运营商");
        }
        if (station.getOpenTime() != null) {
            station.setOpenTime(station.getOpenTime().trim());
            ValidationUtil.checkSafeText(station.getOpenTime(), 50, "营业时间");
        }
        stationMapper.update(station);
    }

    public void changeStatus(Long id, Integer status) {
        detail(id);
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("站点状态只能是 1（营业）或 0（停用）");
        }
        stationMapper.updateStatus(id, status);
    }

    /** 删除站点：站点下还有设备时不允许删除 */
    public void delete(Long id) {
        detail(id);
        int devices = stationMapper.countDevices(id);
        if (devices > 0) {
            throw new BizException("该站点下还有 " + devices + " 台充电桩，请先删除设备后再删除站点");
        }
        stationMapper.delete(id);
    }

    private void validateCoord(BigDecimal lng, BigDecimal lat) {
        if (lng.doubleValue() < -180 || lng.doubleValue() > 180) {
            throw new BizException("经度需在 -180 ~ 180 之间");
        }
        if (lat.doubleValue() < -90 || lat.doubleValue() > 90) {
            throw new BizException("纬度需在 -90 ~ 90 之间");
        }
    }
}
