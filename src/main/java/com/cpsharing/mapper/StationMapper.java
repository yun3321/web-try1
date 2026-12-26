package com.cpsharing.mapper;

import com.cpsharing.dto.StationQuery;
import com.cpsharing.entity.Station;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface StationMapper {
    /** 分页查询：可按距离/价格/空闲/评分排序，带空闲桩与评分 */
    List<Station> selectPage(@Param("q") StationQuery query);

    long countPage(@Param("q") StationQuery query);

    Station selectById(@Param("id") Long id);

    int insert(Station station);

    int update(Station station);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /** 站点维度统计（站点管理员/平台管理员看板） */
    Map<String, Object> stat(@Param("stationId") Long stationId);

    /** 站点维度按天充电量（趋势图） */
    List<Map<String, Object>> dailyKwh(@Param("stationId") Long stationId, @Param("days") Integer days);

    /** 删除站点（仅当站点下没有设备时允许） */
    int delete(@Param("id") Long id);

    /** 站点下的设备数 */
    int countDevices(@Param("stationId") Long stationId);
}
