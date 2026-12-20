package com.cpsharing.service;

import com.cpsharing.mapper.ChargingOrderMapper;
import com.cpsharing.mapper.DeviceMapper;
import com.cpsharing.mapper.EvalMapper;
import com.cpsharing.mapper.FaultTicketMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 运营看板：充电量、收入、利用率、故障率、评价 */
@Service
public class DashboardService {

    private final ChargingOrderMapper orderMapper;
    private final DeviceMapper deviceMapper;
    private final FaultTicketMapper ticketMapper;
    private final EvalMapper evalMapper;

    public DashboardService(ChargingOrderMapper orderMapper, DeviceMapper deviceMapper,
                            FaultTicketMapper ticketMapper, EvalMapper evalMapper) {
        this.orderMapper = orderMapper;
        this.deviceMapper = deviceMapper;
        this.ticketMapper = ticketMapper;
        this.evalMapper = evalMapper;
    }

    public Map<String, Object> overview() {
        Map<String, Object> m = new HashMap<>();
        m.putAll(orderMapper.statSummary());

        List<Map<String, Object>> statusList = deviceMapper.countGroupByStatus();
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
        m.put("pendingTickets", ticketMapper.countByStatus(0) + ticketMapper.countByStatus(1));
        m.put("avgScore", evalMapper.avgScore());
        return m;
    }

    public List<Map<String, Object>> daily(int days) {
        return orderMapper.statDaily(days <= 0 ? 7 : days);
    }

    public List<Map<String, Object>> byStation() {
        return orderMapper.statByStation();
    }

    public List<Map<String, Object>> byPriceType() {
        return orderMapper.statByPriceType();
    }
}
