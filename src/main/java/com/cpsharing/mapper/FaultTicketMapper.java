package com.cpsharing.mapper;

import com.cpsharing.entity.FaultTicket;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface FaultTicketMapper {
    int insert(FaultTicket ticket);

    FaultTicket selectById(@Param("id") Long id);

    List<FaultTicket> selectAll(@Param("status") Integer status, @Param("stationId") Long stationId);

    int assign(@Param("id") Long id, @Param("handlerId") Long handlerId);

    int finish(@Param("id") Long id, @Param("result") String result,
               @Param("finishTime") LocalDateTime finishTime);

    int close(@Param("id") Long id);

    int countByStatus(@Param("status") Integer status);
}
