package com.cpsharing.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface SysLogMapper {
    int insert(@Param("userId") Long userId, @Param("username") String username,
               @Param("action") String action, @Param("target") String target,
               @Param("ip") String ip);

    List<Map<String, Object>> selectAll(@Param("limit") Integer limit);
}
