package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.SessionUser;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.TicketRequest;
import com.cpsharing.entity.Device;
import com.cpsharing.entity.FaultTicket;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.FaultTicketMapper;
import com.cpsharing.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 故障报修与运维：上报 → 派单 → 处理中 → 完成/关闭 */
@Service
public class FaultService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String[] FAULT_TYPES = {"设备故障", "设备离线", "支付失败", "充电中断", "其他"};

    private final FaultTicketMapper ticketMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceService deviceService;
    private final UserMapper userMapper;
    private final AuditService auditService;

    public FaultService(FaultTicketMapper ticketMapper, DeviceMapper deviceMapper,
                        DeviceService deviceService, UserMapper userMapper, AuditService auditService) {
        this.ticketMapper = ticketMapper;
        this.deviceMapper = deviceMapper;
        this.deviceService = deviceService;
        this.userMapper = userMapper;
        this.auditService = auditService;
    }

    /** 上报故障：同时把设备状态改为维护中 */
    @Transactional(rollbackFor = Exception.class)
    public FaultTicket report(Long userId, TicketRequest req) {
        if (req.getDeviceId() == null || req.getDeviceId() <= 0) throw new BizException("请选择故障设备");
        Device device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) throw new BizException(404, "设备不存在");
        if (req.getDescription() == null || req.getDescription().trim().isEmpty()) {
            throw new BizException("请填写故障描述");
        }
        ValidationUtil.checkOneOf(req.getFaultType() == null ? "其他" : req.getFaultType(), FAULT_TYPES, "故障类型");
        ValidationUtil.checkSafeText(req.getDescription(), 500, "故障描述");
        FaultTicket t = new FaultTicket();
        t.setTicketNo("FT" + LocalDateTime.now().format(FMT) + String.format("%04d", device.getId()));
        t.setDeviceId(device.getId());
        t.setStationId(device.getStationId());
        t.setReporterId(userId);
        t.setFaultType(req.getFaultType() == null ? "其他" : req.getFaultType());
        t.setDescription(req.getDescription().trim());
        t.setStatus(0);
        ticketMapper.insert(t);
        if (device.getStatus() == null || device.getStatus() != 2) {
            deviceService.changeStatus(device.getId(), 2, userId, "故障上报：" + t.getTicketNo());
        }
        return ticketMapper.selectById(t.getId());
    }

    /** 派单：0 → 1；处理人必须为管理员，并记录操作审计 */
    public void assign(Long ticketId, Long handlerId, SessionUser operator, String ip) {
        FaultTicket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        if (t.getStatus() != 0) throw new BizException("该工单已被派发");
        SysUser handler = userMapper.selectById(handlerId);
        if (handler == null || !isAdmin(handler.getRole())) {
            throw new BizException(403, "指派的处理人必须为管理员账号");
        }
        ticketMapper.assign(ticketId, handlerId);
        auditService.log(operator.getId(), operator.getUsername(), "派发工单", "工单 " + t.getTicketNo(), ip);
    }

    /** 处理完成：1 → 2，设备恢复空闲；记录操作审计 */
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long ticketId, String result, SessionUser operator) {
        FaultTicket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        if (t.getStatus() != 1) throw new BizException("只有处理中的工单才能完成");
        if (result == null || result.trim().isEmpty()) throw new BizException("请填写处理结果");
        ticketMapper.finish(ticketId, result, LocalDateTime.now());
        deviceService.changeStatus(t.getDeviceId(), 0, operator.getId(), "工单处理完成：" + t.getTicketNo());
        auditService.log(operator.getId(), operator.getUsername(), "完成工单", "工单 " + t.getTicketNo(), null);
    }

    /** 关闭工单；记录操作审计 */
    public void close(Long ticketId, SessionUser operator) {
        FaultTicket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        ticketMapper.close(ticketId);
        auditService.log(operator.getId(), operator.getUsername(), "关闭工单", "工单 " + t.getTicketNo(), null);
    }

    private boolean isAdmin(String role) {
        return SessionUser.ROLE_PLATFORM_ADMIN.equals(role) || SessionUser.ROLE_STATION_ADMIN.equals(role);
    }

    public List<FaultTicket> list(Integer status, Long stationId) {
        return ticketMapper.selectAll(status, stationId);
    }
}
