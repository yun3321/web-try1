package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.PageResult;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.DeviceQuery;
import com.cpsharing.entity.Device;
import com.cpsharing.mapper.DeviceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;

    public DeviceService(DeviceMapper deviceMapper) {
        this.deviceMapper = deviceMapper;
    }

    public PageResult<Device> page(DeviceQuery query) {
        List<Device> list = deviceMapper.selectPage(query);
        long total = deviceMapper.countPage(query);
        return new PageResult<>(list, total, query.getPage(), query.getSize());
    }

    public void save(Device device) {
        if (device.getDeviceNo() == null || device.getDeviceNo().trim().isEmpty()) {
            throw new BizException("桩编号不能为空");
        }
        ValidationUtil.checkLength(device.getDeviceNo(), 50, "桩编号");
        if (device.getStationId() == null || device.getStationId() <= 0) {
            throw new BizException("请选择所属站点");
        }
        ValidationUtil.checkOneOf(device.getChargeType(), new String[]{"DC", "AC"}, "充电类型");
        if (device.getPowerKw() == null || device.getPowerKw().doubleValue() <= 0
                || device.getPowerKw().doubleValue() > 500) {
            throw new BizException("额定功率需在 0~500 kW 之间");
        }
        ValidationUtil.checkRange(device.getGunCount(), 1, 8, "枪口数");
        if (device.getStatus() == null) {
            device.setStatus(0);
        }
        deviceMapper.insert(device);
        // 新建时记一条初始状态日志，保证统计链路从头就有记录
        deviceMapper.insertStatusLog(device.getId(), -1, device.getStatus(), null, "设备登记");
    }

    public void update(Device device) {
        Device old = deviceMapper.selectById(device.getId());
        if (old == null) {
            throw new BizException(404, "设备不存在");
        }
        deviceMapper.update(device);
    }

    /** 状态变更与日志写入同一事务：要么都成功，要么都回滚 */
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer toStatus, Long operatorId, String remark) {
        Device old = deviceMapper.selectById(id);
        if (old == null) {
            throw new BizException(404, "设备不存在");
        }
        if (old.getStatus() != null && old.getStatus().equals(toStatus)) {
            throw new BizException("设备已处于该状态");
        }
        deviceMapper.updateStatus(id, toStatus);
        deviceMapper.insertStatusLog(id, old.getStatus(), toStatus, operatorId, remark);
    }

    public List<Map<String, Object>> countGroupByStatus() {
        return deviceMapper.countGroupByStatus();
    }

    public List<Map<String, Object>> countByStation() {
        return deviceMapper.countByStation();
    }
}
