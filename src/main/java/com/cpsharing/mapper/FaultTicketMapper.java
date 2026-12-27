package com.cpsharing.mapper;

import com.cpsharing.entity.FaultTicket;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface FaultTicketMapper {
    int insert(FaultTicket ticket);

    FaultTicket selectById(@Param("id") Long id);

    List<FaultTicket> selectAll(@Param("status") Integer status);

    /** 管理员视图：按站点隔离（站点管理员只能看到自己站点的工单） */
    List<FaultTicket> selectScoped(@Param("status") Integer status, @Param("stationId") Long stationId);

    /** 车主视图：只返回本人上报的工单 */
    List<FaultTicket> selectByReporter(@Param("status") Integer status, @Param("reporterId") Long reporterId);

    int assign(@Param("id") Long id, @Param("handlerId") Long handlerId);

    int finish(@Param("id") Long id, @Param("result") String result,
               @Param("finishTime") LocalDateTime finishTime);

    int close(@Param("id") Long id);

    int countByStatus(@Param("status") Integer status);

    int countByStatusScoped(@Param("status") Integer status, @Param("stationId") Long stationId);

    /** 工单按站点分组统计 */
    List<Map<String, Object>> countGroupByStation(@Param("stationId") Long stationId);
}
