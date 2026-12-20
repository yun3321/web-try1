package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.PageResult;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.StationQuery;
import com.cpsharing.entity.Station;
import com.cpsharing.mapper.StationMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StationService {

    private final StationMapper stationMapper;

    public StationService(StationMapper stationMapper) {
        this.stationMapper = stationMapper;
    }

    public PageResult<Station> page(StationQuery query) {
        // SQL 注入演示：全部走 #{}，即使关键字是 ' OR 1=1 -- 也只会当成普通字符串
        List<Station> list = stationMapper.selectPage(query);
        long total = stationMapper.countPage(query);
        return new PageResult<>(list, total, query.getPage(), query.getSize());
    }

    public Station detail(Long id) {
        Station s = stationMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "站点不存在");
        }
        return s;
    }

    public void save(Station station) {
        if (station.getName() == null || station.getName().trim().isEmpty()) {
            throw new BizException("站点名称不能为空");
        }
        ValidationUtil.checkLength(station.getName(), 100, "站点名称");
        ValidationUtil.checkLength(station.getAddress(), 200, "站点地址");
        ValidationUtil.checkLength(station.getOperatorName(), 100, "运营商");
        if (station.getLongitude() == null || station.getLatitude() == null) {
            throw new BizException("经纬度不能为空，否则无法计算距离");
        }
        if (station.getLongitude().doubleValue() < 73 || station.getLongitude().doubleValue() > 135
                || station.getLatitude().doubleValue() < 3 || station.getLatitude().doubleValue() > 54) {
            throw new BizException("经纬度取值不合法");
        }
        stationMapper.insert(station);
    }

    public void update(Station station) {
        detail(station.getId());
        stationMapper.update(station);
    }

    public void changeStatus(Long id, Integer status) {
        detail(id);
        stationMapper.updateStatus(id, status);
    }
}
