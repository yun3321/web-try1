package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.FileUploadValidator;
import com.cpsharing.common.security.PasswordService;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.PasswordChangeRequest;
import com.cpsharing.dto.ProfileUpdateRequest;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.SysLogMapper;
import com.cpsharing.mapper.UserMapper;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 个人中心：昵称/联系方式、头像、修改密码与最近登录信息。
 * 所有操作只允许修改当前登录用户自己的资料。
 */
@Service
public class ProfileService {

    /** 头像单独存放目录，不加入 Web 静态资源映射 */
    private static final Path AVATAR_DIR = Paths.get("uploads", "avatars").toAbsolutePath().normalize();
    private static final int MAX_AVATAR_EDGE = 4096;
    private static final long MAX_AVATAR_SIZE = 2L * 1024 * 1024;

    private final UserMapper userMapper;
    private final PasswordService passwordService;
    private final FileUploadValidator uploadValidator;
    private final SysLogMapper sysLogMapper;

    public ProfileService(UserMapper userMapper, PasswordService passwordService,
                          FileUploadValidator uploadValidator, SysLogMapper sysLogMapper) {
        this.userMapper = userMapper;
        this.passwordService = passwordService;
        this.uploadValidator = uploadValidator;
        this.sysLogMapper = sysLogMapper;
    }

    /** 个人中心资料与安全信息（不包含密码哈希） */
    public Map<String, Object> profile(Long userId) {
        SysUser u = loadUser(userId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("nickname", u.getNickname());
        m.put("realName", u.getRealName());
        m.put("phone", u.getPhone());
        m.put("role", u.getRole());
        m.put("stationId", u.getStationId());
        m.put("stationName", u.getStationName());
        m.put("avatar", u.getAvatar());
        m.put("lastLoginTime", u.getLastLoginTime());
        m.put("lastLoginIp", u.getLastLoginIp());
        m.put("createTime", u.getCreateTime());
        m.put("sessionTimeoutMinutes", 30);
        m.put("recentLogins", sysLogMapper.selectLoginHistory(userId, 5));
        return m;
    }

    /** 修改昵称、真实姓名、手机号 */
    public void updateProfile(Long userId, ProfileUpdateRequest req) {
        SysUser u = loadUser(userId);
        if (req == null) {
            throw new BizException(400, "资料不能为空");
        }
        String nickname = req.getNickname() == null ? u.getNickname() : req.getNickname().trim();
        if (nickname == null || nickname.isEmpty()) {
            nickname = u.getUsername();
        }
        ValidationUtil.checkDisplayName(nickname, 30, "昵称");

        String realName = req.getRealName() == null ? u.getRealName() : req.getRealName().trim();
        if (realName != null && realName.isEmpty()) {
            realName = null;
        }
        ValidationUtil.checkDisplayName(realName, 50, "真实姓名");

        String phone = req.getPhone() == null ? u.getPhone() : req.getPhone().trim();
        if (phone == null || phone.isEmpty()) {
            throw new BizException(400, "手机号不能为空");
        }
        ValidationUtil.checkPhone(phone);

        userMapper.updateProfile(userId, nickname, realName, phone);
    }

    /** 用户本人修改密码：校验原密码、强度与是否重复，并让该用户全部会话失效 */
    public void changePassword(Long userId, PasswordChangeRequest req) {
        SysUser u = loadUser(userId);
        if (req == null || req.getOldPassword() == null || req.getOldPassword().isEmpty()) {
            throw new BizException(400, "请输入原密码");
        }
        if (!passwordService.matches(req.getOldPassword(), u.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        String newPassword = req.getNewPassword();
        ValidationUtil.checkPassword(newPassword);
        if (passwordService.matches(newPassword, u.getPassword())) {
            throw new BizException(400, "新密码不能与原密码相同");
        }
        userMapper.updatePassword(userId, passwordService.encode(newPassword));
        // 递增会话版本：本次及所有其他设备上的旧会话都会失效，必须重新登录
        userMapper.bumpSessionVersion(userId);
    }

    /** 上传/更换头像：图片类型白名单 + MIME/魔数 + 2MB + 尺寸上限 + UUID 随机文件名 */
    public String updateAvatar(Long userId, MultipartFile file) {
        SysUser old = loadUser(userId);
        String storedName = uploadValidator.validateImage(file);
        checkImageDimensions(file);
        try {
            if (!Files.exists(AVATAR_DIR)) {
                Files.createDirectories(AVATAR_DIR);
            }
            Path target = AVATAR_DIR.resolve(storedName).normalize();
            if (!target.startsWith(AVATAR_DIR)) {
                throw new BizException(400, "非法的头像路径");
            }
            file.transferTo(target.toFile());
            try {
                userMapper.updateAvatar(userId, storedName);
            } catch (RuntimeException e) {
                safeDelete(target);
                throw e;
            }
            deleteAvatarFile(old.getAvatar());
            return storedName;
        } catch (IOException e) {
            throw new BizException("头像保存失败，请稍后重试");
        }
    }

    /** 移除头像 */
    public void removeAvatar(Long userId) {
        SysUser u = loadUser(userId);
        userMapper.updateAvatar(userId, null);
        deleteAvatarFile(u.getAvatar());
    }

    /** 读取当前用户头像；没有头像或文件丢失时返回 null */
    public AvatarData avatar(Long userId) {
        SysUser u = loadUser(userId);
        if (u.getAvatar() == null || u.getAvatar().isEmpty()) {
            return null;
        }
        String fileName = Paths.get(u.getAvatar()).getFileName().toString();
        Path p = AVATAR_DIR.resolve(fileName).normalize();
        if (!p.startsWith(AVATAR_DIR) || !Files.isRegularFile(p)) {
            return null;
        }
        try {
            byte[] bytes = Files.readAllBytes(p);
            MediaType type = fileName.toLowerCase().endsWith(".png")
                    ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return new AvatarData(bytes, type);
        } catch (IOException e) {
            return null;
        }
    }

    /** 仅读取图片元数据中的宽高，避免超大尺寸图片占用过多内存 */
    private void checkImageDimensions(MultipartFile file) {
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new BizException(400, "头像大小不能超过 2MB");
        }
        try (ImageInputStream iis = ImageIO.createImageInputStream(file.getInputStream())) {
            if (iis == null) {
                throw new BizException(400, "头像图片无法读取");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new BizException(400, "头像不是有效的图片文件");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_AVATAR_EDGE || height > MAX_AVATAR_EDGE) {
                    throw new BizException(400, "头像尺寸不能超过 " + MAX_AVATAR_EDGE + "×" + MAX_AVATAR_EDGE);
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new BizException(400, "头像图片无法读取");
        }
    }

    private SysUser loadUser(Long userId) {
        if (userId == null) {
            throw new BizException(401, "请先登录");
        }
        SysUser u = userMapper.selectById(userId);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        return u;
    }

    private void deleteAvatarFile(String avatar) {
        if (avatar == null || avatar.isEmpty()) {
            return;
        }
        try {
            String fileName = Paths.get(avatar).getFileName().toString();
            Path p = AVATAR_DIR.resolve(fileName).normalize();
            if (p.startsWith(AVATAR_DIR)) {
                safeDelete(p);
            }
        } catch (Exception ignore) {
            // 清理旧头像失败不影响本次操作
        }
    }

    private void safeDelete(Path p) {
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignore) {
            // ignore
        }
    }

    /** 头像字节与 MIME 类型 */
    public record AvatarData(byte[] bytes, MediaType mediaType) {
    }
}
