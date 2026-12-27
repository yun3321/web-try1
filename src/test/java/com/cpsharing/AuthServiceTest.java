package com.cpsharing;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.PasswordService;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.UserMapper;
import com.cpsharing.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 登录锁定、禁用账号、历史密码自动升级、注册哈希测试（不依赖数据库） */
class AuthServiceTest {

    private UserMapper userMapper;
    private AuditService auditService;
    private AuthService authService;
    private PasswordService passwordService;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        auditService = mock(AuditService.class);
        passwordService = new PasswordService();
        authService = new AuthService(userMapper, passwordService, auditService);
    }

    private SysUser user(String username, String password) {
        SysUser u = new SysUser();
        u.setId(1L);
        u.setUsername(username);
        u.setPassword(password);
        u.setRealName("测试用户");
        u.setPhone("13800000000");
        u.setRole("DRIVER");
        u.setStatus(1);
        return u;
    }

    @Test
    void fifthFailureLocksAccount() {
        when(userMapper.selectByUsername("u")).thenReturn(user("u", passwordService.encode("Right123")));
        when(userMapper.loginFailCount("u")).thenReturn(5);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login("u", "Wrong123", "127.0.0.1"));
        assertEquals(403, ex.getCode());
        verify(userMapper).incrLoginFail("u");
        verify(userMapper).lockAccount("u");
        verify(userMapper, never()).recordLogin(anyString(), anyString());
        verify(auditService).log(eq(1L), eq("u"), eq("登录失败锁定"), anyString(), eq("127.0.0.1"));
    }

    @Test
    void wrongPasswordBeforeLimitDoesNotLock() {
        when(userMapper.selectByUsername("u")).thenReturn(user("u", passwordService.encode("Right123")));
        when(userMapper.loginFailCount("u")).thenReturn(4);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login("u", "Wrong123", "127.0.0.1"));
        assertEquals(401, ex.getCode());
        assertTrue(ex.getMessage().contains("1"));
        verify(userMapper, never()).lockAccount("u");
    }

    @Test
    void disabledAccountIsRejected() {
        SysUser u = user("u", passwordService.encode("Right123"));
        u.setStatus(0);
        when(userMapper.selectByUsername("u")).thenReturn(u);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login("u", "Right123", "127.0.0.1"));
        assertEquals(403, ex.getCode());
        verify(userMapper, never()).recordLogin(anyString(), anyString());
    }

    @Test
    void lockedAccountIsRejectedBeforePasswordCheck() {
        SysUser u = user("u", passwordService.encode("Right123"));
        u.setLockUntil(LocalDateTime.now().plusMinutes(10));
        when(userMapper.selectByUsername("u")).thenReturn(u);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login("u", "Right123", "127.0.0.1"));
        assertEquals(403, ex.getCode());
        verify(userMapper, never()).incrLoginFail("u");
        verify(userMapper, never()).recordLogin(anyString(), anyString());
    }

    @Test
    void loginUpgradesLegacyPlaintextToBcrypt() {
        SysUser u = user("u", "123456");
        when(userMapper.selectByUsername("u")).thenReturn(u);

        SysUser result = authService.login("u", "123456", "127.0.0.1");
        assertNull(result.getPassword(), "返回给前端的用户不应携带密码");
        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(userMapper).updatePassword(eq(1L), hashCaptor.capture());
        assertTrue(hashCaptor.getValue().startsWith("$2"));
        verify(userMapper).recordLogin("u", "127.0.0.1");
        verify(auditService).log(eq(1L), eq("u"), eq("登录系统"), anyString(), eq("127.0.0.1"));
    }

    @Test
    void successDoesNotRehashBcryptPassword() {
        String hash = passwordService.encode("Right123");
        when(userMapper.selectByUsername("u")).thenReturn(user("u", hash));

        authService.login("u", "Right123", "127.0.0.1");
        verify(userMapper, never()).updatePassword(anyLong(), anyString());
        verify(userMapper).recordLogin("u", "127.0.0.1");
    }

    @Test
    void registerStoresBcryptHashNotPlaintext() {
        SysUser saved = user("newuser", null);
        saved.setId(2L);
        when(userMapper.selectByUsername("newuser")).thenReturn(null, saved);

        Long id = authService.register("newuser", "Lock12345", "张三", "13800000000", "127.0.0.1");
        assertEquals(2L, id);
        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(userMapper).insert(eq("newuser"), hashCaptor.capture(), eq("张三"),
                eq("newuser"), eq("13800000000"), eq("DRIVER"), isNull());
        assertNotEquals("Lock12345", hashCaptor.getValue());
        assertTrue(hashCaptor.getValue().startsWith("$2"));
        assertTrue(passwordService.matches("Lock12345", hashCaptor.getValue()));
        verify(auditService).log(eq(2L), eq("newuser"), eq("注册账号"), anyString(), eq("127.0.0.1"));
    }

    @Test
    void registerUsesProvidedNickname() {
        SysUser saved = user("nickuser", null);
        saved.setId(3L);
        when(userMapper.selectByUsername("nickuser")).thenReturn(null, saved);

        authService.register("nickuser", "Lock12345", "张三", "13800000000", "小张", "127.0.0.1");
        verify(userMapper).insert(eq("nickuser"), anyString(), eq("张三"),
                eq("小张"), eq("13800000000"), eq("DRIVER"), isNull());
    }
}
