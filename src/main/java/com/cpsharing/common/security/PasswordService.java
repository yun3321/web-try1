package com.cpsharing.common.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * 密码加盐哈希服务。
 * <p>
 * 采用 BCrypt：每次哈希内部生成随机盐并并入摘要，数据库不存明文、不可逆向解密；
 * 校验时由算法按哈希自带的盐重新计算比对。强度因子 10，可抵御常见离线撞库。
 * <p>
 * 为兼容历史数据，仍能校验旧版 salt$SHA-256 摘要与最初的明文口令；
 * 登录成功后由 AuthService 自动升级为 BCrypt，因此数据库中的历史明文会被逐步替换。
 */
@Service
public class PasswordService {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(10);

    /** 对原始密码加盐哈希，返回可入库的摘要串（形如 $2a$10$...） */
    public String encode(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    /**
     * 校验密码是否匹配。
     * 兼容：BCrypt 哈希、旧版 salt$SHA-256 摘要、最初版本的明文数据。
     */
    public boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isEmpty()) {
            return false;
        }
        if (isHashed(storedHash)) {
            return encoder.matches(rawPassword, storedHash);
        }
        if (isLegacySaltedSha256(storedHash)) {
            return legacyMatches(rawPassword, storedHash);
        }
        // 最初版本的明文数据：相等即通过，由上层在登录成功后自动升级为 BCrypt
        return MessageDigest.isEqual(rawPassword.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }

    /** 存储值是否已经是 BCrypt 哈希 */
    public boolean isHashed(String storedHash) {
        return storedHash != null
                && (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$")
                || storedHash.startsWith("$2y$"));
    }

    /** 是否需要升级为 BCrypt（明文或旧版 SHA-256 摘要在登录成功后都会升级） */
    public boolean needsUpgrade(String storedHash) {
        return !isHashed(storedHash);
    }

    /** 旧版格式：32 位十六进制盐 + '$' + 64 位 SHA-256 摘要 */
    private boolean isLegacySaltedSha256(String stored) {
        int idx = stored.indexOf('$');
        return idx == 32 && stored.length() == 97;
    }

    private boolean legacyMatches(String rawPassword, String stored) {
        int idx = stored.indexOf('$');
        String salt = stored.substring(0, idx);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String calc = HexFormat.of().formatHex(
                    md.digest((salt + rawPassword).getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(calc.getBytes(StandardCharsets.UTF_8),
                    stored.substring(idx + 1).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }
}
