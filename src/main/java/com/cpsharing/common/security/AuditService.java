package com.cpsharing.common.security;

import com.cpsharing.mapper.SysLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

/**
 * 操作审计留痕：关键操作（登录、登出、注册、业务变更、工单处置、参数修改等）
 * 一律写入只增不改的审计日志，记录操作人、动作、对象、来源 IP 与时间，便于追溯。
 * 入库的账号统一脱敏，避免日志中泄露敏感身份信息。
 */
@Service
public class AuditService {

    private final SysLogMapper sysLogMapper;

    public AuditService(SysLogMapper sysLogMapper) {
        this.sysLogMapper = sysLogMapper;
    }

    public void log(Long userId, String username, String action, String target, String ip) {
        String safeTarget = target == null ? null : target.length() > 200 ? target.substring(0, 200) : target;
        sysLogMapper.insert(userId, SecurityUtils.maskAccount(username), action, safeTarget, ip);
    }

    /** 从当前请求的会话中取操作人并记录审计日志；未登录时静默跳过 */
    public void logRequest(HttpServletRequest request, String action, String target) {
        SessionUser user = SecurityUtils.currentUser(request);
        if (user == null) {
            return;
        }
        log(user.getId(), user.getUsername(), action, target, request.getRemoteAddr());
    }
}
