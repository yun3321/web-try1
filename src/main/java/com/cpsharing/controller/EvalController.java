package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.entity.Eval;
import com.cpsharing.service.EvalService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/evals")
public class EvalController {

    private final EvalService evalService;
    private final AuditService auditService;

    public EvalController(EvalService evalService, AuditService auditService) {
        this.evalService = evalService;
        this.auditService = auditService;
    }

    private Long uid(HttpServletRequest request) {
        return ((Number) request.getSession().getAttribute("loginUser")).longValue();
    }

    @PostMapping
    public Result<Void> submit(@RequestBody Eval eval, HttpServletRequest request) {
        evalService.submit(uid(request), eval);
        auditService.logRequest(request, "提交评价", "站点 " + (eval == null ? "" : eval.getStationId()));
        return Result.ok();
    }

    @GetMapping
    public Result<List<Eval>> list() {
        return Result.ok(evalService.list());
    }

    @GetMapping("/avg")
    public Result<List<Map<String, Object>>> avg() {
        return Result.ok(evalService.stationAvg());
    }

    /** 当前用户信用分 */
    @GetMapping("/credit")
    public Result<Integer> credit(HttpServletRequest request) {
        return Result.ok(evalService.credit(uid(request)));
    }

    @GetMapping("/credit/logs")
    public Result<List<Map<String, Object>>> creditLogs(HttpServletRequest request) {
        return Result.ok(evalService.creditLogs(uid(request)));
    }
}
