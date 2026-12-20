package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.entity.Eval;
import com.cpsharing.mapper.CreditMapper;
import com.cpsharing.mapper.EvalMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 评价与信用 */
@Service
public class EvalService {

    private final EvalMapper evalMapper;
    private final CreditMapper creditMapper;
    private final AuditService auditService;

    public EvalService(EvalMapper evalMapper, CreditMapper creditMapper, AuditService auditService) {
        this.evalMapper = evalMapper;
        this.creditMapper = creditMapper;
        this.auditService = auditService;
    }

    /** 提交评价：好评 +2 信用分，差评（≤2 星）-3 信用分 */
    public void submit(Long userId, Eval eval) {
        if (eval.getStationId() == null || eval.getStationId() <= 0) throw new BizException("请选择评价站点");
        ValidationUtil.checkRange(eval.getScore(), 1, 5, "评分");
        ValidationUtil.checkSafeText(eval.getContent(), 500, "评价内容");
        eval.setContent(eval.getContent() == null ? null : eval.getContent().trim());
        eval.setUserId(userId);
        evalMapper.insert(eval);
        auditService.log(userId, null, "提交评价", "站点 " + eval.getStationId() + " · " + eval.getScore() + " 星", null);

        Integer before = creditMapper.currentScore(userId);
        int b = before == null ? 100 : before;
        if (eval.getScore() >= 4) {
            creditMapper.insert(userId, 2, b, b + 2, "给出好评（" + eval.getScore() + " 星）");
        } else if (eval.getScore() <= 2) {
            creditMapper.insert(userId, -3, b, Math.max(0, b - 3), "给出差评（" + eval.getScore() + " 星）");
        }
    }

    public List<Eval> list() {
        return evalMapper.selectAll();
    }

    public List<Map<String, Object>> stationAvg() {
        return evalMapper.avgScoreByStation();
    }

    public Map<String, Object> avg() {
        return evalMapper.avgScore();
    }

    public Integer credit(Long userId) {
        Integer s = creditMapper.currentScore(userId);
        return s == null ? 100 : s;
    }

    public List<Map<String, Object>> creditLogs(Long userId) {
        return creditMapper.selectLogs(userId);
    }
}
