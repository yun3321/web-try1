package com.cpsharing.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface CreditMapper {
    Integer currentScore(@Param("userId") Long userId);

    int insert(@Param("userId") Long userId,
               @Param("changeVal") Integer changeVal,
               @Param("beforeVal") Integer beforeVal,
               @Param("afterVal") Integer afterVal,
               @Param("reason") String reason);

    List<Map<String, Object>> selectLogs(@Param("userId") Long userId);
}
