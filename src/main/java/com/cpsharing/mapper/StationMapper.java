package com.cpsharing.mapper;

import com.cpsharing.dto.StationQuery;
import com.cpsharing.entity.Station;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface StationMapper {
    List<Station> selectPage(@Param("q") StationQuery query);

    long countPage(@Param("q") StationQuery query);

    Station selectById(@Param("id") Long id);

    int insert(Station station);

    int update(Station station);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
}
