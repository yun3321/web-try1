package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.Scope;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.SecurityUtils;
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
import java.util.Map;
import java.util.Set;

/** 故障报修与运维：上报 → 派单 → 处理中 → 完成/关闭 */
@Service
public class FaultService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    /** 故障类型白名单（与前端下拉一致） */
    private static final Set<String> FAULT_TYPES = Set.of(
            "设备故障", "设备离线", "支付失败", "充电中断", "其他");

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
    public FaultTicket report(Scope scope, TicketRequest req) {
        if (scope == null || scope.getUserId() == null) {
            throw new BizException(401, "请先登录");
        }
        if (req == null || req.getDeviceId() == null) {
            throw new BizException("请选择故障设备");
        }
        Device device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) throw new BizException(404, "设备不存在");
        String description = req.getDescription() == null ? "" : req.getDescription().trim();
        if (description.isEmpty()) {
            throw new BizException("请填写故障描述");
        }
        if (description.length() > 500) {
            throw new BizException("故障描述不能超过 500 个字");
        }
        String faultType = req.getFaultType() == null || req.getFaultType().trim().isEmpty()
                ? "其他" : req.getFaultType().trim();
        if (!FAULT_TYPES.contains(faultType)) {
            throw new BizException("故障类型不合法");
        }
        FaultTicket t = new FaultTicket();
        t.setTicketNo("FT" + LocalDateTime.now().format(FMT) + String.format("%04d", device.getId() % 10000));
        t.setDeviceId(device.getId());
        t.setStationId(device.getStationId());
        t.setReporterId(scope.getUserId());
        t.setFaultType(faultType);
        t.setDescription(description);
        t.setStatus(0);
        ticketMapper.insert(t);
        if (device.getStatus() == null || device.getStatus() != 2) {
            deviceService.changeStatus(device.getId(), 2, scope.getUserId(), "故障上报：" + t.getTicketNo());
        }
        auditService.log(scope.getUserId(), scope.getUsername(), "上报故障",
                "工单 " + t.getTicketNo(), scope.getIp());
        return ticketMapper.selectById(t.getId());
    }

    /** 派单：0 → 1；处理人必须是管理员且与工单同站 */
    public void assign(Long ticketId, Long handlerId, Scope scope) {
        FaultTicket t = loadForAdmin(ticketId, scope);
        if (t.getStatus() != 0) throw new BizException("该工单已被派发");
        if (handlerId == null) throw new BizException("请选择处理人");
        SysUser handler = userMapper.selectById(handlerId);
        if (handler == null) throw new BizException(404, "处理人不存在");
        boolean handlerOk = "PLATFORM_ADMIN".equals(handler.getRole())
                || ("STATION_ADMIN".equals(handler.getRole())
                    && t.getStationId() != null && t.getStationId().equals(handler.getStationId()));
        if (!handlerOk) {
            throw new BizException(403, "处理人必须是管理员账号，且只能处理自己站点的工单");
        }
        ticketMapper.assign(ticketId, handlerId);
        auditService.log(scope.getUserId(), scope.getUsername(), "派发工单",
                "工单 " + t.getTicketNo(), scope.getIp());
    }

    /** 处理完成：1 → 2，设备恢复空闲 */
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long ticketId, String result, Scope scope) {
        FaultTicket t = loadForAdmin(ticketId, scope);
        if (t.getStatus() != 1) throw new BizException("只有处理中的工单才能完成");
        if (result == null || result.trim().isEmpty()) throw new BizException("请填写处理结果");
        if (result.trim().length() > 500) throw new BizException("处理结果不能超过 500 个字");
        ticketMapper.finish(ticketId, result.trim(), LocalDateTime.now());
        Device d = deviceMapper.selectById(t.getDeviceId());
        if (d != null && d.getStatus() != null && d.getStatus() == 2) {
            deviceService.changeStatus(t.getDeviceId(), 0, scope.getUserId(), "工单处理完成：" + t.getTicketNo());
        }
        auditService.log(scope.getUserId(), scope.getUsername(), "完成工单",
                "工单 " + t.getTicketNo(), scope.getIp());
    }

    public void close(Long ticketId, Scope scope) {
        FaultTicket t = loadForAdmin(ticketId, scope);
        if (t.getStatus() != null && t.getStatus() == 3) {
            throw new BizException("该工单已关闭");
        }
        if (t.getStatus() != null && t.getStatus() == 0) {
            throw new BizException("待派单的工单请先派发或处理后再关闭");
        }
        ticketMapper.close(ticketId);
        auditService.log(scope.getUserId(), scope.getUsername(), "关闭工单",
                "工单 " + t.getTicketNo(), scope.getIp());
    }

    public List<FaultTicket> list(Integer status) {
        return maskNames(ticketMapper.selectAll(status));
    }

    /** 管理员视图：站点管理员只能看到自己站点的工单 */
    public List<FaultTicket> list(Integer status, Long stationId) {
        return maskNames(ticketMapper.selectScoped(status, stationId));
    }

    /** 普通车主视图：只能看到本人上报的工单 */
    public List<FaultTicket> listByReporter(Integer status, Long reporterId) {
        if (reporterId == null) {
            throw new BizException(401, "请先登录");
        }
        return maskNames(ticketMapper.selectByReporter(status, reporterId));
    }

    public List<Map<String, Object>> countGroupByStation(Long stationId) {
        return ticketMapper.countGroupByStation(stationId);
    }

    /** 资源级水平越权校验：仅管理员可见/可操作，站点管理员只能操作本站工单 */
    private FaultTicket loadForAdmin(Long ticketId, Scope scope) {
        if (scope == null || !scope.isAdmin()) {
            throw new BizException(403, "仅管理员可操作工单");
        }
        FaultTicket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        if (scope.isStationAdmin()
                && (t.getStationId() == null || !t.getStationId().equals(scope.getStationId()))) {
            throw new BizException(403, "无权操作该工单，只能处理自己站点的工单");
        }
        return t;
    }

    /** 列表中的上报人/处理人姓名脱敏后返回 */
    private List<FaultTicket> maskNames(List<FaultTicket> list) {
        if (list != null) {
            for (FaultTicket t : list) {
                t.setReporterName(SecurityUtils.maskName(t.getReporterName()));
                t.setHandlerName(SecurityUtils.maskName(t.getHandlerName()));
            }
        }
        return list;
    }
}
