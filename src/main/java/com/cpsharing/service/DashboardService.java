package com.cpsharing.service;

import com.cpsharing.common.Scope;
import com.cpsharing.mapper.ChargingOrderMapper;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.EvalMapper;
import com.cpsharing.mapper.FaultTicketMapper;
import com.cpsharing.mapper.StationMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 运营看板：充电量、收入、利用率、故障率、评价。支持按站点过滤（站点管理员数据隔离） */
@Service
public class DashboardService {

    private final ChargingOrderMapper orderMapper;
    private final DeviceMapper deviceMapper;
    private final FaultTicketMapper ticketMapper;
    private final EvalMapper evalMapper;
    private final StationMapper stationMapper;

    public DashboardService(ChargingOrderMapper orderMapper, DeviceMapper deviceMapper,
                            FaultTicketMapper ticketMapper, EvalMapper evalMapper,
                            StationMapper stationMapper) {
        this.orderMapper = orderMapper;
        this.deviceMapper = deviceMapper;
        this.ticketMapper = ticketMapper;
        this.evalMapper = evalMapper;
        this.stationMapper = stationMapper;
    }

    public Map<String, Object> overview() {
        return overview((Long) null);
    }

    public Map<String, Object> overview(Long stationId) {
        Map<String, Object> m = new HashMap<>();
        Map<String, Object> summary = stationId == null
                ? orderMapper.statSummary() : orderMapper.statSummaryScoped(stationId);
        m.putAll(summary == null ? new HashMap<>() : summary);

        List<Map<String, Object>> statusList = stationId == null
                ? deviceMapper.countGroupByStatus() : deviceMapper.countGroupByStatusScoped(stationId);
        int total = 0, idle = 0, busy = 0, maint = 0, offline = 0;
        for (Map<String, Object> row : statusList) {
            int s = ((Number) row.get("status")).intValue();
            int n = ((Number) row.get("num")).intValue();
            total += n;
            if (s == 0) idle = n;
            if (s == 1) busy = n;
            if (s == 2) maint = n;
            if (s == 3) offline = n;
        }
        m.put("deviceTotal", total);
        m.put("deviceIdle", idle);
        m.put("deviceBusy", busy);
        m.put("deviceMaint", maint);
        m.put("deviceOffline", offline);

        // 利用率 = 占用桩数 / 在册桩数（演示口径，说明书里写清楚）
        double rate = total == 0 ? 0 : (busy * 100.0 / total);
        m.put("utilization", Math.round(rate * 10) / 10.0);
        // 故障率 = (维护中 + 离线) / 在册桩数
        double faultRate = total == 0 ? 0 : ((maint + offline) * 100.0 / total);
        m.put("faultRate", Math.round(faultRate * 10) / 10.0);

        int pending0 = stationId == null ? ticketMapper.countByStatus(0) : ticketMapper.countByStatusScoped(0, stationId);
        int pending1 = stationId == null ? ticketMapper.countByStatus(1) : ticketMapper.countByStatusScoped(1, stationId);
        m.put("pendingTickets", pending0 + pending1);

        Map<String, Object> avg = evalMapper.avgScore();
        m.put("avgScore", avg == null ? 0 : avg.get("avgScore"));
        m.put("evalCount", avg == null ? 0 : avg.get("cnt"));

        Map<String, Object> stat = stationMapper.stat(stationId);
        if (stat != null) {
            m.put("stationTotal", stat.get("stationTotal"));
            m.put("activeReservations", stat.get("activeReservations"));
            m.put("unpaidOrders", stat.get("unpaidOrders"));
        }
        m.put("stationId", stationId);
        return m;
    }

    public List<Map<String, Object>> daily(int days) {
        return daily(days, null);
    }

    public List<Map<String, Object>> daily(int days, Long stationId) {
        int d = days <= 0 ? 7 : Math.min(days, 90);
        return stationId == null ? orderMapper.statDaily(d) : orderMapper.statDailyScoped(d, stationId);
    }

    public List<Map<String, Object>> byStation() {
        return byStation(null);
    }

    public List<Map<String, Object>> byStation(Long stationId) {
        return stationId == null ? orderMapper.statByStation() : orderMapper.statByStationScoped(stationId);
    }

    public List<Map<String, Object>> byPriceType() {
        return byPriceType(null);
    }

    public List<Map<String, Object>> byPriceType(Long stationId) {
        return stationId == null ? orderMapper.statByPriceType() : orderMapper.statByPriceTypeScoped(stationId);
    }

    /** 按数据范围取概况 */
    public Map<String, Object> overview(Scope scope) {
        if (scope == null) {
            return overview((Long) null);
        }
        return overview(scope.isStationAdmin() ? scope.getStationId() : null);
    }
}
