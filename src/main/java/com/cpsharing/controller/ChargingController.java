package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.dto.ChargeRequest;
import com.cpsharing.dto.StopChargeRequest;
import com.cpsharing.entity.ChargingOrder;
import com.cpsharing.service.BillingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class ChargingController {

    private final BillingService billingService;
    private final AuditService auditService;

    public ChargingController(BillingService billingService, AuditService auditService) {
        this.billingService = billingService;
        this.auditService = auditService;
    }

    /** 开始充电 */
    @PostMapping("/start")
    public Result<ChargingOrder> start(@RequestBody ChargeRequest req, HttpServletRequest request) {
        ChargingOrder order = billingService.start(Scope.of(request).getUserId(), req);
        auditService.logRequest(request, "开始充电", "设备 " + (req == null ? "" : req.getDeviceId()));
        return Result.ok(order);
    }

    /** 结束充电，按峰谷电价生成账单 */
    @PostMapping("/stop")
    public Result<ChargingOrder> stop(@RequestBody StopChargeRequest req, HttpServletRequest request) {
        ChargingOrder order = billingService.stop(Scope.of(request).getUserId(), req);
        auditService.logRequest(request, "结束充电", "订单 " + (order == null ? "" : order.getOrderNo()));
        return Result.ok(order);
    }

    /** 支付模拟 */
    @PostMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable("id") Long id, HttpServletRequest request) {
        billingService.pay(Scope.of(request).getUserId(), id);
        auditService.logRequest(request, "支付订单", "订单 " + id);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<ChargingOrder>> my(HttpServletRequest request) {
        return Result.ok(billingService.myOrders(Scope.of(request).getUserId()));
    }

    /** 正在进行中的订单（用于页面提示） */
    @GetMapping("/running")
    public Result<ChargingOrder> running(HttpServletRequest request) {
        return Result.ok(billingService.running(Scope.of(request).getUserId()));
    }

    /** 全部订单（管理员）：站点管理员只看自己站点 */
    @GetMapping
    public Result<List<ChargingOrder>> all(@RequestParam(value = "status", required = false) Integer status,
                                           HttpServletRequest request) {
        Scope scope = Scope.of(request);
        return Result.ok(billingService.all(status, scope.isStationAdmin() ? scope.getStationId() : null));
    }

    /**
     * 导出脱敏订单 CSV（仅管理员，站点管理员只导出本站数据）。
     * 导出内容中的车主姓名已脱敏，不包含手机号；导出动作写入审计日志。
     */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(value = "status", required = false) Integer status,
                                         HttpServletRequest request) {
        Scope scope = Scope.of(request);
        String csv = billingService.exportCsv(status, scope.isStationAdmin() ? scope.getStationId() : null);
        auditService.logRequest(request, "导出订单", "脱敏订单导出");
        byte[] body = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        String name = "orders_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".csv";
        headers.setContentDisposition(ContentDisposition.attachment().filename(name).build());
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(body, headers, HttpStatus.OK);
    }
}
