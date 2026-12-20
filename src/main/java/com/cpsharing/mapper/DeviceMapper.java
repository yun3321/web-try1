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
}
