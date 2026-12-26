package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.SysLogMapper;
import com.cpsharing.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final SysLogMapper sysLogMapper;

    /** 新注册用户的默认角色：车主 */
    private static final String DEFAULT_ROLE = "DRIVER";
    /** 账号：字母开头，4-20 位字母、数字、下划线 */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{3,19}$");
    /** 密码：6-20 位，必须同时包含字母和数字 */
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z0-9_@.*#]{6,20}$");
    /** 手机号：11 位大陆手机号 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private static final SecureRandom RANDOM = new SecureRandom();

    public AuthService(UserMapper userMapper, SysLogMapper sysLogMapper) {
        this.userMapper = userMapper;
        this.sysLogMapper = sysLogMapper;
    }

    /**
     * 注册：校验 -> 密码加盐哈希 -> 写入 sys_user（默认角色 DRIVER、状态正常）-> 记录审计日志。
     *
     * @return 新用户的主键 id
     */
    public Long register(String username, String password, String realName, String phone, String ip) {
        username = username == null ? "" : username.trim();
        realName = realName == null ? "" : realName.trim();
        phone = phone == null ? "" : phone.trim();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BizException("账号须以字母开头，4-20 位字母、数字或下划线");
        }
        if (password == null || !PASSWORD_PATTERN.matcher(password).matches()) {
            throw new BizException("密码须为 6-20 位，且同时包含字母和数字");
        }
        if (realName.isEmpty() || realName.length() > 50) {
            throw new BizException("请填写真实姓名（不超过 50 个字）");
        }
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("手机号格式不正确");
        }
        if (userMapper.selectByUsername(username) != null) {
            throw new BizException("账号已存在，请更换账号");
        }
        // 密码加盐哈希后入库：salt$hash，任何明文都不落库
        String hashed = hashPassword(password);
        userMapper.insert(username, hashed, realName, phone, DEFAULT_ROLE, null);
        SysUser saved = userMapper.selectByUsername(username);
        sysLogMapper.insert(saved.getId(), username, "用户注册", "注册账号", ip);
        return saved.getId();
    }

    /**
     * 登录：校验密码 -> 失败次数锁定 -> 重置失败计数 -> 审计留痕。
     * 新用户密码为 salt$hash；种子账号是历史明文密码，登录时保持兼容。
     */
    public SysUser login(String username, String password, String ip) {
        if (username == null || password == null) {
            throw new BizException("账号或密码不能为空");
        }
        SysUser user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getLockUntil() != null && user.getLockUntil().isAfter(LocalDateTime.now())) {
            throw new BizException(403, "账号已锁定，请 15 分钟后再试");
        }
        if (!matches(password, user.getPassword())) {
            userMapper.incrLoginFail(username);
            Integer fail = userMapper.loginFailCount(username);
            if (fail != null && fail >= 5) {
                userMapper.lockAccount(username);
                throw new BizException(403, "连续失败 5 次，账号已锁定 15 分钟");
            }
            int left = 5 - (fail == null ? 0 : fail);
            throw new BizException(401, "账号或密码错误，还可尝试 " + left + " 次");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用");
        }
        userMapper.resetLoginFail(username);
        sysLogMapper.insert(user.getId(), user.getUsername(), "登录系统", "用户登录", ip);
        user.setPassword(null);   // 不把密码（哈希）返回给前端
        return user;
    }

    /** 明文 + 随机盐 -> "salt$hash"（SHA-256），16 字节随机盐编码为 32 位十六进制。 */
    public static String hashPassword(String raw) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        return saltHex + "$" + sha256Hex(saltHex + raw);
    }

    /** 校验密码：含 $ 的按加盐哈希校验，否则按历史明文比较。 */
    public static boolean matches(String raw, String stored) {
        if (stored == null || raw == null) {
            return false;
        }
        int idx = stored.indexOf('$');
        if (idx < 0) {
            return raw.equals(stored);
        }
        String saltHex = stored.substring(0, idx);
        return sha256Hex(saltHex + raw).equals(stored.substring(idx + 1));
    }

    private static String sha256Hex(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
