package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.PageResult;
import com.cpsharing.common.Scope;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.DeviceQuery;
import com.cpsharing.entity.Device;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.StationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final StationMapper stationMapper;

    public DeviceService(DeviceMapper deviceMapper, StationMapper stationMapper) {
        this.deviceMapper = deviceMapper;
        this.stationMapper = stationMapper;
    }

    public PageResult<Device> page(DeviceQuery query) {
        List<Device> list = deviceMapper.selectPage(query);
        long total = deviceMapper.countPage(query);
        return new PageResult<>(list, total,
                query.getPage() == null ? 1 : query.getPage(),
                query.getSize() == null ? 10 : query.getSize());
    }

    /** 根据数据范围分页：站点管理员只能看自己站点的设备 */
    public PageResult<Device> page(DeviceQuery query, Scope scope) {
        if (scope != null && scope.isStationAdmin()) {
            query.setStationId(scope.getStationId());
        }
        return page(query);
    }

    public Device detail(Long id, Scope scope) {
        Device d = deviceMapper.selectById(id);
        if (d == null) {
            throw new BizException(404, "设备不存在");
        }
        if (scope != null && scope.isStationAdmin()) {
            scope.assertOwnStation(d.getStationId());
        }
        return d;
    }

    public void save(Device device) {
        if (device == null) {
            throw new BizException("设备信息不能为空");
        }
        String deviceNo = device.getDeviceNo() == null ? "" : device.getDeviceNo().trim();
        if (deviceNo.isEmpty()) {
            throw new BizException("桩编号不能为空");
        }
        ValidationUtil.checkSafeText(deviceNo, 50, "桩编号");
        if (device.getPowerKw() == null || device.getPowerKw().doubleValue() <= 0) {
            throw new BizException("额定功率必须大于 0");
        }
        if (device.getPowerKw().doubleValue() > 1000) {
            throw new BizException("额定功率不能超过 1000kW");
        }
        if (device.getGunCount() == null || device.getGunCount() < 1 || device.getGunCount() > 20) {
            throw new BizException("枪口数需在 1~20 之间");
        }
        if (device.getChargeType() == null
                || (!"DC".equals(device.getChargeType()) && !"AC".equals(device.getChargeType()))) {
            throw new BizException("充电类型只能是 DC（直流快充）或 AC（交流慢充）");
        }
        if (device.getStationId() == null || stationMapper.selectById(device.getStationId()) == null) {
            throw new BizException("所属站点不存在");
        }
        if (deviceMapper.selectByNo(deviceNo) != null) {
            throw new BizException("桩编号已存在，请更换");
        }
        if (device.getStatus() == null) {
            device.setStatus(0);
        }
        if (device.getStatus() < 0 || device.getStatus() > 3) {
            throw new BizException("设备状态不合法");
        }
        device.setDeviceNo(deviceNo);
        deviceMapper.insert(device);
        // 新建时记一条初始状态日志，保证统计链路从头就有记录
        deviceMapper.insertStatusLog(device.getId(), -1, device.getStatus(), null, "设备登记");
    }

    public void update(Device device) {
        if (device == null || device.getId() == null) {
            throw new BizException("缺少设备编号");
        }
        Device old = deviceMapper.selectById(device.getId());
        if (old == null) {
            throw new BizException(404, "设备不存在");
        }
        if (device.getDeviceNo() != null && !device.getDeviceNo().trim().isEmpty()) {
            Device sameNo = deviceMapper.selectByNo(device.getDeviceNo().trim());
            if (sameNo != null && !sameNo.getId().equals(device.getId())) {
                throw new BizException("桩编号已被占用");
            }
        }
        if (device.getPowerKw() != null && device.getPowerKw().doubleValue() <= 0) {
            throw new BizException("额定功率必须大于 0");
        }
        if (device.getGunCount() != null && (device.getGunCount() < 1 || device.getGunCount() > 20)) {
            throw new BizException("枪口数需在 1~20 之间");
        }
        // 缺省字段沿用旧值，避免前端只传部分字段时被 NULL 覆盖
        if (device.getDeviceNo() == null || device.getDeviceNo().trim().isEmpty()) {
            device.setDeviceNo(old.getDeviceNo());
        } else {
            device.setDeviceNo(device.getDeviceNo().trim());
        }
        ValidationUtil.checkSafeText(device.getDeviceNo(), 50, "桩编号");
        if (device.getStationId() == null) {
            device.setStationId(old.getStationId());
        }
        if (device.getChargeType() == null) {
            device.setChargeType(old.getChargeType());
        }
        if (!"DC".equals(device.getChargeType()) && !"AC".equals(device.getChargeType())) {
            throw new BizException("充电类型只能是 DC（直流快充）或 AC（交流慢充）");
        }
        if (device.getPowerKw() == null) {
            device.setPowerKw(old.getPowerKw());
        }
        if (device.getPowerKw().doubleValue() > 1000) {
            throw new BizException("额定功率不能超过 1000kW");
        }
        if (device.getGunCount() == null) {
            device.setGunCount(old.getGunCount());
        }
        if (stationMapper.selectById(device.getStationId()) == null) {
            throw new BizException("所属站点不存在");
        }
        deviceMapper.update(device);
    }

    /** 状态变更与日志写入同一事务：要么都成功，要么都回滚 */
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer toStatus, Long operatorId, String remark) {
        if (toStatus == null || toStatus < 0 || toStatus > 3) {
            throw new BizException("设备状态不合法");
        }
        ValidationUtil.checkLength(remark, 200, "变更备注");
        Device old = deviceMapper.selectById(id);
        if (old == null) {
            throw new BizException(404, "设备不存在");
        }
        if (old.getStatus() != null && old.getStatus().equals(toStatus)) {
            throw new BizException("设备已处于该状态");
        }
        if (toStatus == 0 && old.getStatus() != null && old.getStatus() == 1
                && deviceMapper.countRunningOrders(id) > 0) {
            throw new BizException("该设备有进行中的充电订单，请先结束订单");
        }
        deviceMapper.updateStatus(id, toStatus);
        deviceMapper.insertStatusLog(id, old.getStatus(), toStatus, operatorId, remark);
    }

    /** 删除设备：有进行中订单或有未完成工单时不允许删除 */
    public void delete(Long id, Scope scope) {
        Device d = detail(id, scope);
        if (deviceMapper.countRunningOrders(id) > 0) {
            throw new BizException("该设备有进行中的充电订单，不能删除");
        }
        if (deviceMapper.countOpenTickets(id) > 0) {
            throw new BizException("该设备有未完成的故障工单，不能删除");
        }
        deviceMapper.delete(d.getId());
    }

    public List<Map<String, Object>> statusLogs(Long deviceId, Scope scope) {
        detail(deviceId, scope);
        List<Map<String, Object>> logs = deviceMapper.selectStatusLogs(deviceId, 20);
        if (logs != null) {
            for (Map<String, Object> row : logs) {
                Object operatorName = row.get("operatorName");
                if (operatorName != null) {
                    row.put("operatorName", SecurityUtils.maskName(String.valueOf(operatorName)));
                }
            }
        }
        return logs;
    }

    public List<Map<String, Object>> countGroupByStatus() {
        return deviceMapper.countGroupByStatus();
    }

    public List<Map<String, Object>> countGroupByStatus(Long stationId) {
        return deviceMapper.countGroupByStatusScoped(stationId);
    }

    public List<Map<String, Object>> countByStation() {
        return deviceMapper.countByStation();
    }

    public List<Map<String, Object>> countByStation(Long stationId) {
        return deviceMapper.countByStationScoped(stationId);
    }

    /** 找桩：返回指定站点空闲设备（null 则返回全部站点空闲设备） */
    public List<Device> idleDevices(Long stationId) {
        return deviceMapper.selectIdleByStation(stationId);
    }
}
