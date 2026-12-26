package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.dto.TicketRequest;
import com.cpsharing.entity.Device;
import com.cpsharing.entity.FaultTicket;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.FaultTicketMapper;
import com.cpsharing.mapper.SysLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** 故障报修与运维：上报 → 派单 → 处理中 → 完成/关闭 */
@Service
public class FaultService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final FaultTicketMapper ticketMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceService deviceService;
    private final SysLogMapper sysLogMapper;

    public FaultService(FaultTicketMapper ticketMapper, DeviceMapper deviceMapper,
                        DeviceService deviceService, SysLogMapper sysLogMapper) {
        this.ticketMapper = ticketMapper;
        this.deviceMapper = deviceMapper;
        this.deviceService = deviceService;
        this.sysLogMapper = sysLogMapper;
    }

    /** 上报故障：同时把设备状态改为维护中 */
    @Transactional(rollbackFor = Exception.class)
    public FaultTicket report(Long userId, TicketRequest req) {
        if (req == null || req.getDeviceId() == null) {
            throw new BizException("请选择故障设备");
        }
        Device device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) throw new BizException(404, "设备不存在");
        if (req.getDescription() == null || req.getDescription().trim().isEmpty()) {
            throw new BizException("请填写故障描述");
        }
        if (req.getDescription().length() > 500) {
            throw new BizException("故障描述不能超过 500 个字");
        }
        FaultTicket t = new FaultTicket();
        t.setTicketNo("FT" + LocalDateTime.now().format(FMT) + String.format("%04d", device.getId() % 10000));
        t.setDeviceId(device.getId());
        t.setStationId(device.getStationId());
        t.setReporterId(userId);
        t.setFaultType(req.getFaultType() == null || req.getFaultType().trim().isEmpty()
                ? "其他" : req.getFaultType());
        t.setDescription(req.getDescription().trim());
        t.setStatus(0);
        ticketMapper.insert(t);
        if (device.getStatus() == null || device.getStatus() != 2) {
            deviceService.changeStatus(device.getId(), 2, userId, "故障上报：" + t.getTicketNo());
        }
        return ticketMapper.selectById(t.getId());
    }

    /** 派单：0 → 1 */
    public void assign(Long ticketId, Long handlerId, String ip) {
        FaultTicket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        if (t.getStatus() != 0) throw new BizException("该工单已被派发");
        ticketMapper.assign(ticketId, handlerId);
        sysLogMapper.insert(handlerId, "admin", "派发工单", "工单 " + t.getTicketNo(), ip);
    }

    /** 处理完成：1 → 2，设备恢复空闲 */
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long ticketId, String result, Long operatorId) {
        FaultTicket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        if (t.getStatus() != 1) throw new BizException("只有处理中的工单才能完成");
        if (result == null || result.trim().isEmpty()) throw new BizException("请填写处理结果");
        ticketMapper.finish(ticketId, result.trim(), LocalDateTime.now());
        Device d = deviceMapper.selectById(t.getDeviceId());
        if (d != null && d.getStatus() != null && d.getStatus() == 2) {
            deviceService.changeStatus(t.getDeviceId(), 0, operatorId, "工单处理完成：" + t.getTicketNo());
        }
    }

    public void close(Long ticketId) {
        FaultTicket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        if (t.getStatus() != null && t.getStatus() == 3) {
            throw new BizException("该工单已关闭");
        }
        if (t.getStatus() != null && t.getStatus() == 0) {
            throw new BizException("待派单的工单请先派发或处理后再关闭");
        }
        ticketMapper.close(ticketId);
    }

    public List<FaultTicket> list(Integer status) {
        return ticketMapper.selectAll(status);
    }

    /** 管理员视图：站点管理员只能看到自己站点的工单 */
    public List<FaultTicket> list(Integer status, Long stationId) {
        return ticketMapper.selectScoped(status, stationId);
    }

    public List<Map<String, Object>> countGroupByStation(Long stationId) {
        return ticketMapper.countGroupByStation(stationId);
    }
}
