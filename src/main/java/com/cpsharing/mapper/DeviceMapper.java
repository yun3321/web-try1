package com.cpsharing.mapper;

import com.cpsharing.dto.DeviceQuery;
import com.cpsharing.entity.Device;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface DeviceMapper {
    List<Device> selectPage(@Param("q") DeviceQuery query);

    long countPage(@Param("q") DeviceQuery query);

    Device selectById(@Param("id") Long id);

    Device selectByNo(@Param("deviceNo") String deviceNo);

    int insert(Device device);

    int update(Device device);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int insertStatusLog(@Param("deviceId") Long deviceId,
                        @Param("fromStatus") Integer fromStatus,
                        @Param("toStatus") Integer toStatus,
                        @Param("operatorId") Long operatorId,
                        @Param("remark") String remark);

    /** 看板：各状态的设备数量 */
    List<Map<String, Object>> countGroupByStatus();

    /** 看板：每个站点的设备数、空闲数 */
    List<Map<String, Object>> countByStation();

    /** 看板（站点管理员数据隔离）：指定站点/全部的状态分布 */
    List<Map<String, Object>> countGroupByStatusScoped(@Param("stationId") Long stationId);

    /** 看板（站点管理员数据隔离）：各站点设备数、空闲数 */
    List<Map<String, Object>> countByStationScoped(@Param("stationId") Long stationId);

    /** 删除设备（仅允许无订单/无进行中状态） */
    int delete(@Param("id") Long id);

    /** 该设备是否存在进行中的订单 */
    int countRunningOrders(@Param("deviceId") Long deviceId);

    /** 该设备是否存在未完成的工单 */
    int countOpenTickets(@Param("deviceId") Long deviceId);

    /** 设备最近状态变更记录 */
    List<Map<String, Object>> selectStatusLogs(@Param("deviceId") Long deviceId, @Param("limit") Integer limit);

    /** 空闲设备（找桩/预约下拉，按站点与类型） */
    List<Device> selectIdleByStation(@Param("stationId") Long stationId);
}
