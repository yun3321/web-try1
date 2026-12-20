package com.cpsharing.common.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 密码加盐哈希服务。
 * <p>
 * 采用 BCrypt：每次哈希内部生成随机盐并并入摘要，数据库不存明文、不可逆向解密；
 * 校验时由算法按哈希自带的盐重新计算比对。强度因子 10，可抵御常见离线撞库。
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
     * 兼容历史明文数据：若库里仍是明文，相等即通过，由上层在登录成功后自动升级为哈希。
     */
    public boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isEmpty()) {
            return false;
        }
        if (isHashed(storedHash)) {
            return encoder.matches(rawPassword, storedHash);
        }
        return rawPassword.equals(storedHash);
    }

    /** 存储值是否已经是 BCrypt 哈希 */
    public boolean isHashed(String storedHash) {
        return storedHash != null && storedHash.startsWith("$2");
    }
}
