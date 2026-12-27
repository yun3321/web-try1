package com.cpsharing.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface SysLogMapper {
    int insert(@Param("userId") Long userId, @Param("username") String username,
               @Param("action") String action, @Param("target") String target,
               @Param("ip") String ip);

    List<Map<String, Object>> selectAll(@Param("limit") Integer limit);

    /** 按关键字/操作人筛选审计日志 */
    List<Map<String, Object>> selectFiltered(@Param("keyword") String keyword,
                                             @Param("username") String username,
                                             @Param("limit") Integer limit);

    /** 个人中心：最近登录记录 */
    List<Map<String, Object>> selectLoginHistory(@Param("userId") Long userId,
                                                 @Param("limit") Integer limit);
}
