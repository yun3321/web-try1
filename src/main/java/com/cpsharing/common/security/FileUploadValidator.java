package com.cpsharing.common.security;

import com.cpsharing.common.BizException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传安全校验组件：
 * - 类型白名单：仅允许 jpg / jpeg / png / pdf，并校验 MIME 与扩展名一致；
 * - 大小限制：单文件不超过 2MB；
 * - 文件名净化：剥离目录路径与上级目录引用，落盘文件名重命名为 UUID，避免路径穿越与可执行文件上传。
 */
@Component
public class FileUploadValidator {

    /** 单文件大小上限：2MB */
    public static final long MAX_SIZE = 2L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "pdf");
    private static final Set<String> ALLOWED_MIME = Set.of("image/jpeg", "image/png", "application/pdf");

    /**
     * 头像校验：在通用白名单基础上只允许 jpg/jpeg/png 图片，拒绝 PDF 等其他文件。
     */
    public String validateImage(MultipartFile file) {
        String storedName = validate(file);
        String ext = getExtension(storedName);
        if (!"jpg".equals(ext) && !"jpeg".equals(ext) && !"png".equals(ext)) {
            throw new BizException(400, "头像仅支持 jpg / jpeg / png 图片");
        }
        return storedName;
    }

    /**
     * 校验上传文件，通过后返回安全的落盘文件名（UUID + 合法扩展名）。
     */
    public String validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(400, "文件大小不能超过 2MB");
        }

        String originalName = ValidationUtil.safeFileName(file.getOriginalFilename());
        String ext = getExtension(originalName);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(400, "仅支持 jpg / jpeg / png / pdf 格式文件");
        }

        String mime = file.getContentType();
        if (mime == null || !ALLOWED_MIME.contains(mime)) {
            throw new BizException(400, "文件类型不合法，已拒绝上传");
        }
        // 扩展名与 MIME 必须一致，防止改后缀绕过白名单
        if (("jpg".equals(ext) || "jpeg".equals(ext)) && !"image/jpeg".equals(mime)) {
            throw new BizException(400, "文件后缀与真实类型不一致");
        }
        if ("png".equals(ext) && !"image/png".equals(mime)) {
            throw new BizException(400, "文件后缀与真实类型不一致");
        }
        if ("pdf".equals(ext) && !"application/pdf".equals(mime)) {
            throw new BizException(400, "文件后缀与真实类型不一致");
        }
        // 读取文件头魔数做二次校验，防止伪造 Content-Type 或仅改后缀绕过白名单
        if (!magicMatches(file, ext)) {
            throw new BizException(400, "文件内容与扩展名不一致，已拒绝上传");
        }

        // 重命名落盘，不保留用户原始文件名，杜绝路径穿越与文件名注入
        return UUID.randomUUID().toString().replace("-", "") + "." + ext;
    }

    /** 校验文件头魔数：JPEG / PNG / PDF */
    private boolean magicMatches(MultipartFile file, String ext) {
        byte[] head = new byte[8];
        int n;
        try (InputStream in = file.getInputStream()) {
            n = in.read(head);
        } catch (IOException e) {
            return false;
        }
        if (n < 4) {
            return false;
        }
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            return (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8;
        }
        if ("png".equals(ext)) {
            return (head[0] & 0xFF) == 0x89 && head[1] == 0x50 && head[2] == 0x4E && head[3] == 0x47;
        }
        if ("pdf".equals(ext)) {
            return head[0] == 0x25 && head[1] == 0x50 && head[2] == 0x44 && head[3] == 0x46;
        }
        return false;
    }

    private String getExtension(String fileName) {
        if (fileName == null) return "";
        int idx = fileName.lastIndexOf('.');
        return idx < 0 ? "" : fileName.substring(idx + 1).toLowerCase();
    }
}
