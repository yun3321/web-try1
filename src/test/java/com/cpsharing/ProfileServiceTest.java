package com.cpsharing;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.FileUploadValidator;
import com.cpsharing.common.security.PasswordService;
import com.cpsharing.dto.PasswordChangeRequest;
import com.cpsharing.dto.ProfileUpdateRequest;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.SysLogMapper;
import com.cpsharing.mapper.UserMapper;
import com.cpsharing.service.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 个人中心：修改密码与资料修改测试（不依赖数据库） */
class ProfileServiceTest {

    private UserMapper userMapper;
    private PasswordService passwordService;
    private ProfileService profileService;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        passwordService = new PasswordService();
        profileService = new ProfileService(userMapper, passwordService,
                mock(FileUploadValidator.class), mock(SysLogMapper.class));
    }

    private SysUser user(String password) {
        SysUser u = new SysUser();
        u.setId(1L);
        u.setUsername("mine");
        u.setPassword(password);
        u.setRealName("测试用户");
        u.setNickname("小测");
        u.setPhone("13800000000");
        u.setRole("DRIVER");
        u.setStatus(1);
        return u;
    }

    @Test
    void changePasswordRejectsWrongOldPassword() {
        when(userMapper.selectById(1L)).thenReturn(user(passwordService.encode("Old12345")));
        PasswordChangeRequest req = new PasswordChangeRequest();
        req.setOldPassword("Wrong12345");
        req.setNewPassword("New12345");

        BizException ex = assertThrows(BizException.class, () -> profileService.changePassword(1L, req));
        assertEquals(400, ex.getCode());
        verify(userMapper, never()).updatePassword(anyLong(), anyString());
        verify(userMapper, never()).bumpSessionVersion(anyLong());
    }

    @Test
    void changePasswordRejectsSamePassword() {
        when(userMapper.selectById(1L)).thenReturn(user(passwordService.encode("Old12345")));
        PasswordChangeRequest req = new PasswordChangeRequest();
        req.setOldPassword("Old12345");
        req.setNewPassword("Old12345");

        BizException ex = assertThrows(BizException.class, () -> profileService.changePassword(1L, req));
        assertEquals(400, ex.getCode());
        verify(userMapper, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void changePasswordHashesNewPasswordAndInvalidatesSessions() {
        when(userMapper.selectById(1L)).thenReturn(user(passwordService.encode("Old12345")));
        PasswordChangeRequest req = new PasswordChangeRequest();
        req.setOldPassword("Old12345");
        req.setNewPassword("New12345");

        profileService.changePassword(1L, req);

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(userMapper).updatePassword(eq(1L), hashCaptor.capture());
        assertTrue(hashCaptor.getValue().startsWith("$2"));
        assertTrue(passwordService.matches("New12345", hashCaptor.getValue()));
        verify(userMapper).bumpSessionVersion(1L);
    }

    @Test
    void updateProfileTrimsAndValidatesFields() {
        when(userMapper.selectById(1L)).thenReturn(user(passwordService.encode("Old12345")));
        ProfileUpdateRequest req = new ProfileUpdateRequest();
        req.setNickname("  小明  ");
        req.setRealName("  张三  ");
        req.setPhone(" 13900000000 ");

        profileService.updateProfile(1L, req);
        verify(userMapper).updateProfile(1L, "小明", "张三", "13900000000");
    }

    @Test
    void updateProfileRejectsHtmlInNickname() {
        when(userMapper.selectById(1L)).thenReturn(user(passwordService.encode("Old12345")));
        ProfileUpdateRequest req = new ProfileUpdateRequest();
        req.setNickname("<script>");
        req.setRealName("张三");
        req.setPhone("13900000000");

        BizException ex = assertThrows(BizException.class, () -> profileService.updateProfile(1L, req));
        assertEquals(400, ex.getCode());
        verify(userMapper, never()).updateProfile(anyLong(), anyString(), anyString(), anyString());
    }

    @Test
    void updateProfileRejectsInvalidPhone() {
        when(userMapper.selectById(1L)).thenReturn(user(passwordService.encode("Old12345")));
        ProfileUpdateRequest req = new ProfileUpdateRequest();
        req.setNickname("小明");
        req.setRealName("张三");
        req.setPhone("12345");

        BizException ex = assertThrows(BizException.class, () -> profileService.updateProfile(1L, req));
        assertEquals(400, ex.getCode());
    }
}
