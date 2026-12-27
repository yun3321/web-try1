package com.cpsharing;

import com.cpsharing.common.security.PasswordService;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

/** 密码加盐哈希与历史数据兼容测试 */
class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService();

    @Test
    void bcryptHashIsSaltedAndVerifies() {
        String hash1 = passwordService.encode("Lock12345");
        String hash2 = passwordService.encode("Lock12345");
        assertNotEquals("Lock12345", hash1);
        assertNotEquals(hash1, hash2, "每次哈希应使用不同随机盐");
        assertTrue(passwordService.isHashed(hash1));
        assertTrue(passwordService.matches("Lock12345", hash1));
        assertFalse(passwordService.matches("Wrong12345", hash1));
        assertFalse(passwordService.needsUpgrade(hash1));
    }

    @Test
    void plaintextDataIsAcceptedAndMarkedForUpgrade() {
        assertTrue(passwordService.matches("123456", "123456"));
        assertFalse(passwordService.matches("654321", "123456"));
        assertTrue(passwordService.needsUpgrade("123456"));
    }

    @Test
    void legacySaltedSha256IsAccepted() throws Exception {
        String salt = "0123456789abcdef0123456789abcdef";
        String digest = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                        .digest((salt + "123456").getBytes(StandardCharsets.UTF_8)));
        String stored = salt + "$" + digest;
        assertTrue(passwordService.matches("123456", stored));
        assertFalse(passwordService.matches("1234567", stored));
        assertTrue(passwordService.needsUpgrade(stored));
    }
}
