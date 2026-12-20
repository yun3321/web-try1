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

/**
 * 身份鉴别服务：
 * - 密码 BCrypt 加盐哈希存储，数据库与接口均不返回明文；
 * - 注册做用户名 / 手机号 / 密码策略 / 文本长度校验；
 * - 登录连续失败 5 次锁定 15 分钟，禁用账号拒绝登录，关键操作留痕。
 */
@Service
public class AuthService {

    /** 连续失败次数阈值 */
    private static final int MAX_FAIL = 5;
    /** 锁定时长（分钟） */
    private static final int LOCK_MINUTES = 15;

    private final UserMapper userMapper;
    private final PasswordService passwordService;
    private final AuditService auditService;

    public AuthService(UserMapper userMapper, PasswordService passwordService, AuditService auditService) {
        this.userMapper = userMapper;
        this.passwordService = passwordService;
        this.auditService = auditService;
    }

    /**
     * 车主注册：公开入口只允许注册 DRIVER，管理员账号由初始化数据或后台创建。
     */
    @Transactional(rollbackFor = Exception.class)
    public SysUser register(String username, String password, String realName,
                            String phone, String ip) {
        if (username == null || password == null || realName == null || phone == null) {
            throw new BizException(400, "请填写完整的注册信息");
        }
        username = username.trim();
        realName = realName.trim();
        phone = phone.trim();

        ValidationUtil.checkUsername(username);
        ValidationUtil.checkPhone(phone);
        ValidationUtil.checkPassword(password);
        ValidationUtil.checkLength(realName, 50, "姓名");

        if (userMapper.selectByUsername(username) != null) {
            throw new BizException(400, "用户名已存在，请更换后重试");
        }

        // 密码加盐哈希后入库，不保存明文
        String hash = passwordService.encode(password);
        userMapper.insert(username, hash, realName, phone, "DRIVER", null);
        SysUser user = userMapper.selectByUsername(username);
        auditService.log(user.getId(), username, "注册账号", "车主自助注册", ip);
        return user;
    }

    /**
     * 登录校验。验证码由控制器先行校验通过后再进入本方法。
     *
     * @return 登录成功的用户（已清空密码字段）
     */
    public SysUser login(String username, String password, String ip) {
        if (username == null || password == null || username.isBlank()) {
            throw new BizException("账号或密码不能为空");
        }
        SysUser user = userMapper.selectByUsername(username.trim());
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
                auditService.log(user.getId(), user.getUsername(), "登录失败锁定", "连续失败 " + MAX_FAIL + " 次", ip);
                throw new BizException(403, "连续失败 " + MAX_FAIL + " 次，账号已锁定 " + LOCK_MINUTES + " 分钟");
            }
            int left = MAX_FAIL - (fail == null ? 0 : fail);
            throw new BizException(401, "账号或密码错误，还可尝试 " + left + " 次");
        }

        // 历史明文数据兼容：校验通过后自动升级为 BCrypt 哈希
        if (!passwordService.isHashed(user.getPassword())) {
            userMapper.updatePassword(user.getId(), passwordService.encode(password));
        }

        userMapper.resetLoginFail(username);
        auditService.log(user.getId(), user.getUsername(), "登录系统", "用户登录", ip);
        user.setPassword(null);   // 不把密码哈希返回给前端
        return user;
    }
}
