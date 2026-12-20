package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
import com.cpsharing.entity.PricePlan;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.PricePlanMapper;
import com.cpsharing.mapper.SysLogMapper;
import com.cpsharing.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** 系统管理：电价参数、用户管理、操作日志 */
@Service
public class AdminService {

    /** 手机号脱敏：138****0003 */
    private static final Pattern PHONE = Pattern.compile("(\\d{3})\\d{4}(\\d{4})");

    private final PricePlanMapper pricePlanMapper;
    private final UserMapper userMapper;
    private final SysLogMapper sysLogMapper;
    private final AuditService auditService;

    public AdminService(PricePlanMapper pricePlanMapper, UserMapper userMapper,
                         SysLogMapper sysLogMapper, AuditService auditService) {
        this.pricePlanMapper = pricePlanMapper;
        this.userMapper = userMapper;
        this.sysLogMapper = sysLogMapper;
        this.auditService = auditService;
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.length() != 11) return phone;
        return PHONE.matcher(phone).replaceAll("$1****$2");
    }

    public PricePlan pricePlan() {
        return pricePlanMapper.selectActive();
    }

    public void savePricePlan(PricePlan plan, SessionUser operator, String ip) {
        if (plan.getPeakPrice() == null || plan.getFlatPrice() == null || plan.getValleyPrice() == null) {
            throw new BizException("请填写完整的电价");
        }
        if (plan.getPeakPrice().signum() < 0 || plan.getValleyPrice().signum() < 0
                || plan.getFlatPrice().signum() < 0) {
            throw new BizException("电价不能为负数");
        }
        pricePlanMapper.update(plan);
        auditService.log(operator.getId(), operator.getUsername(), "修改电价方案", plan.getName(), ip);
    }

    /** 用户列表：手机号、姓名脱敏后返回，密码哈希不下发，避免敏感信息外泄 */
    public List<SysUser> users() {
        List<SysUser> list = userMapper.selectAll();
        for (SysUser u : list) {
            u.setPhone(SecurityUtils.maskPhone(u.getPhone()));
            u.setRealName(SecurityUtils.maskName(u.getRealName()));
            u.setPassword(null);
        }
        return list;
    }

    public List<Map<String, Object>> logs(int limit) {
        return sysLogMapper.selectAll(limit <= 0 ? 100 : limit);
    }
}
