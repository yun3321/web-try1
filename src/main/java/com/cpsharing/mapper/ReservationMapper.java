package com.cpsharing.mapper;

import com.cpsharing.entity.Reservation;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationMapper {
    /** 时间冲突校验：同一设备在 [start,end) 内是否已有有效预约 */
    int countConflict(@Param("deviceId") Long deviceId,
                      @Param("start") LocalDateTime start,
                      @Param("end") LocalDateTime end);

    /** 当天该设备已预约数量，用于生成排队号 */
    int countByDeviceToday(@Param("deviceId") Long deviceId);

    int insert(Reservation reservation);

    Reservation selectById(@Param("id") Long id);

    List<Reservation> selectByUser(@Param("userId") Long userId);

    List<Reservation> selectAll();

    /** 管理员视图：按站点过滤（站点管理员数据隔离） */
    List<Reservation> selectAllScoped(@Param("stationId") Long stationId);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /** 超时释放：开始时间已过 30 分钟仍未签到的预约；stationId 非空时只处理该站点 */
    List<Reservation> selectTimeout(@Param("now") LocalDateTime now, @Param("stationId") Long stationId);

    int cancelOthersByDevice(@Param("deviceId") Long deviceId, @Param("userId") Long userId);

    /** 超过结束时间仍处于已签到状态的预约，自动置为已完成；stationId 非空时只处理该站点 */
    int finishCheckedIn(@Param("now") LocalDateTime now, @Param("stationId") Long stationId);
}
