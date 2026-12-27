package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.PasswordService;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

/**
 * 身份鉴别服务：
 * - 密码 BCrypt 加盐哈希存储，数据库与接口均不返回明文；
 * - 注册做用户名 / 手机号 / 密码策略 / 文本长度校验；
 * - 登录连续失败 5 次锁定 15 分钟，禁用账号拒绝登录，关键操作留痕；
 * - 兼容早期 salt$SHA-256 与明文数据，登录成功后自动升级为 BCrypt。
 */
@Service
public class AuthService {

    /** 连续失败次数阈值 */
    private static final int MAX_FAIL = 5;
    /** 锁定时长（分钟） */
    private static final int LOCK_MINUTES = 15;
    /** 新注册用户的默认角色：车主 */
    private static final String DEFAULT_ROLE = "DRIVER";
    /** 账号：字母开头，4-20 位字母、数字、下划线 */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{3,19}$");
    /** 手机号：11 位大陆手机号 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final UserMapper userMapper;
    private final PasswordService passwordService;
    private final AuditService auditService;

    public AuthService(UserMapper userMapper, PasswordService passwordService, AuditService auditService) {
        this.userMapper = userMapper;
        this.passwordService = passwordService;
        this.auditService = auditService;
    }

    /**
     * 注册：校验 -> 密码加盐哈希 -> 写入 sys_user（默认角色 DRIVER、状态正常）-> 记录审计日志。
     *
     * @return 新用户的主键 id
     */
    @Transactional(rollbackFor = Exception.class)
    public Long register(String username, String password, String realName, String phone, String ip) {
        return register(username, password, realName, phone, null, ip);
    }

    /**
     * 注册（可选昵称）：昵称只影响前端展示，真实姓名仍供管理员侧脱敏展示。
     * 昵称为空时默认使用账号名，避免把密码或其他敏感内容误当昵称展示。
     */
    @Transactional(rollbackFor = Exception.class)
    public Long register(String username, String password, String realName, String phone,
                         String nickname, String ip) {
        username = username == null ? "" : username.trim();
        realName = realName == null ? "" : realName.trim();
        phone = phone == null ? "" : phone.trim();
        String nick = nickname == null || nickname.trim().isEmpty() ? username : nickname.trim();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BizException("账号须以字母开头，4-20 位字母、数字或下划线");
        }
        ValidationUtil.checkPassword(password);
        if (realName.isEmpty() || realName.length() > 50) {
            throw new BizException("请填写真实姓名（不超过 50 个字）");
        }
        ValidationUtil.checkDisplayName(realName, 50, "姓名");
        ValidationUtil.checkDisplayName(nick, 30, "昵称");
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("手机号格式不正确");
        }
        if (userMapper.selectByUsername(username) != null) {
            throw new BizException("账号已存在，请更换账号");
        }
        // 密码加盐哈希后入库：BCrypt 内部生成随机盐并并入摘要，任何明文都不落库
        String hashed = passwordService.encode(password);
        userMapper.insert(username, hashed, realName, nick, phone, DEFAULT_ROLE, null);
        SysUser saved = userMapper.selectByUsername(username);
        auditService.log(saved.getId(), username, "注册账号", "车主自助注册", ip);
        return saved.getId();
    }

    /**
     * 登录：校验密码 -> 失败次数锁定 -> 重置失败计数 -> 审计留痕。
     * 验证码由控制器先行校验通过后再进入本方法。
     */
    public SysUser login(String username, String password, String ip) {
        if (username == null || password == null || username.isBlank()) {
            throw new BizException("账号或密码不能为空");
        }
        username = username.trim();
        SysUser user = userMapper.selectByUsername(username);
        if (user == null) {
            // 账号不存在：统一提示，避免账号枚举
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getLockUntil() != null && user.getLockUntil().isAfter(LocalDateTime.now())) {
            throw new BizException(403, "账号已锁定，请 " + LOCK_MINUTES + " 分钟后再试");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用，请联系管理员");
        }
        if (!passwordService.matches(password, user.getPassword())) {
            userMapper.incrLoginFail(username);
            Integer fail = userMapper.loginFailCount(username);
            if (fail != null && fail >= MAX_FAIL) {
                userMapper.lockAccount(username);
                auditService.log(user.getId(), user.getUsername(), "登录失败锁定",
                        "连续失败 " + MAX_FAIL + " 次", ip);
                throw new BizException(403, "连续失败 " + MAX_FAIL + " 次，账号已锁定 " + LOCK_MINUTES + " 分钟");
            }
            int left = MAX_FAIL - (fail == null ? 0 : fail);
            throw new BizException(401, "账号或密码错误，还可尝试 " + left + " 次");
        }

        // 历史明文 / 旧版 SHA-256 数据兼容：校验通过后自动升级为 BCrypt 哈希
        if (passwordService.needsUpgrade(user.getPassword())) {
            userMapper.updatePassword(user.getId(), passwordService.encode(password));
        }

        userMapper.recordLogin(username, ip);
        auditService.log(user.getId(), user.getUsername(), "登录系统", "用户登录", ip);
        user.setPassword(null);   // 不把密码（哈希）返回给前端
        return user;
    }
}
