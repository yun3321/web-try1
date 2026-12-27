package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.entity.Eval;
import com.cpsharing.mapper.CreditMapper;
import com.cpsharing.mapper.EvalMapper;
import com.cpsharing.mapper.StationMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 评价与信用 */
@Service
public class EvalService {

    private final EvalMapper evalMapper;
    private final CreditMapper creditMapper;
    private final StationMapper stationMapper;

    public EvalService(EvalMapper evalMapper, CreditMapper creditMapper, StationMapper stationMapper) {
        this.evalMapper = evalMapper;
        this.creditMapper = creditMapper;
        this.stationMapper = stationMapper;
    }

    /** 提交评价：好评（≥4 星）+2 信用分，差评（≤2 星）-3 信用分 */
    public void submit(Long userId, Eval eval) {
        if (eval == null) throw new BizException("评价内容不能为空");
        if (eval.getStationId() == null) throw new BizException("请选择评价站点");
        if (stationMapper.selectById(eval.getStationId()) == null) {
            throw new BizException("评价的站点不存在");
        }
        if (eval.getScore() == null || eval.getScore() < 1 || eval.getScore() > 5) {
            throw new BizException("评分需在 1~5 星之间");
        }
        if (eval.getContent() != null && eval.getContent().length() > 500) {
            throw new BizException("评价内容不能超过 500 字");
        }
        eval.setUserId(userId);
        evalMapper.insert(eval);

        Integer before = creditMapper.currentScore(userId);
        int b = before == null ? 100 : before;
        if (eval.getScore() >= 4) {
            creditMapper.insert(userId, 2, b, b + 2, "给出好评（" + eval.getScore() + " 星）");
        } else if (eval.getScore() <= 2) {
            creditMapper.insert(userId, -3, b, Math.max(0, b - 3), "给出差评（" + eval.getScore() + " 星）");
        }
    }

    public List<Eval> list() {
        List<Eval> list = evalMapper.selectAll();
        if (list != null) {
            for (Eval e : list) {
                // 评价列表公开展示，评价人姓名脱敏
                e.setUserName(SecurityUtils.maskName(e.getUserName()));
            }
        }
        return list;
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
