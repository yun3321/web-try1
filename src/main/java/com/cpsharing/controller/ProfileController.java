package com.cpsharing.controller;

import com.cpsharing.common.Result;
import com.cpsharing.common.Scope;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.dto.PasswordChangeRequest;
import com.cpsharing.dto.ProfileUpdateRequest;
import com.cpsharing.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/** 个人中心：资料、头像、修改密码、最近登录 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;
    private final AuditService auditService;

    public ProfileController(ProfileService profileService, AuditService auditService) {
        this.profileService = profileService;
        this.auditService = auditService;
    }

    private Long uid(HttpServletRequest request) {
        return Scope.of(request).getUserId();
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest request) {
        return Result.ok(profileService.profile(uid(request)));
    }

    @PutMapping("/me")
    public Result<Map<String, Object>> update(@RequestBody ProfileUpdateRequest req,
                                              HttpServletRequest request) {
        Long uid = uid(request);
        profileService.updateProfile(uid, req);
        Map<String, Object> data = profileService.profile(uid);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(SecurityUtils.SESSION_NICKNAME, data.get("nickname"));
            session.setAttribute(SecurityUtils.SESSION_REAL_NAME, data.get("realName"));
        }
        auditService.logRequest(request, "修改个人资料", "昵称/联系方式");
        return Result.ok(data);
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody PasswordChangeRequest req,
                                       HttpServletRequest request) {
        Long uid = uid(request);
        profileService.changePassword(uid, req);
        // 先记录审计日志，再销毁当前会话；其他设备上的旧会话也会因为 session_version 变化而失效
        auditService.logRequest(request, "修改密码", "账号安全");
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Result.ok();
    }

    @PostMapping("/avatar")
    public Result<Map<String, Object>> uploadAvatar(@RequestParam("file") MultipartFile file,
                                                    HttpServletRequest request) {
        Long uid = uid(request);
        String storedName = profileService.updateAvatar(uid, file);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(SecurityUtils.SESSION_AVATAR, storedName);
        }
        auditService.logRequest(request, "更换头像", "个人头像");
        return Result.ok(Map.of("avatar", storedName));
    }

    @DeleteMapping("/avatar")
    public Result<Void> removeAvatar(HttpServletRequest request) {
        Long uid = uid(request);
        profileService.removeAvatar(uid);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(SecurityUtils.SESSION_AVATAR, null);
        }
        auditService.logRequest(request, "移除头像", "个人头像");
        return Result.ok();
    }

    /** 读取当前用户头像；只对已登录用户开放，不走静态资源映射 */
    @GetMapping("/avatar")
    public ResponseEntity<byte[]> avatar(HttpServletRequest request) {
        ProfileService.AvatarData data = profileService.avatar(uid(request));
        if (data == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(data.mediaType())
                .cacheControl(CacheControl.noStore())
                .body(data.bytes());
    }
}
