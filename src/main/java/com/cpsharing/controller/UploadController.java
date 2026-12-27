package com.cpsharing.controller;

import com.cpsharing.common.BizException;
import com.cpsharing.common.Result;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.FileUploadValidator;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 文件上传演示接口：统一走 FileUploadValidator 做类型白名单、大小限制与文件名净化。
 * 上传目录不纳入 Web 静态资源直接映射，文件不通过 URL 直接执行，降低上传漏洞风险。
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final Path UPLOAD_DIR = Paths.get("uploads").toAbsolutePath().normalize();

    private final FileUploadValidator validator;
    private final AuditService auditService;

    public UploadController(FileUploadValidator validator, AuditService auditService) {
        this.validator = validator;
        this.auditService = auditService;
    }

    @PostMapping
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              HttpServletRequest request) {
        SessionUser user = SecurityUtils.currentUser(request);
        String storedName = validator.validate(file);

        try {
            if (!Files.exists(UPLOAD_DIR)) {
                Files.createDirectories(UPLOAD_DIR);
            }
            Path target = UPLOAD_DIR.resolve(storedName).normalize();
            // 二次校验：最终路径必须位于上传目录之内，防路径穿越
            if (!target.startsWith(UPLOAD_DIR)) {
                throw new BizException(400, "非法的文件路径");
            }
            file.transferTo(target.toFile());
        } catch (IOException e) {
            throw new BizException("文件保存失败，请稍后重试");
        }

        auditService.log(user.getId(), user.getUsername(), "上传文件", storedName, request.getRemoteAddr());

        Map<String, Object> data = new HashMap<>();
        data.put("fileName", storedName);
        data.put("size", file.getSize());
        return Result.ok(data);
    }
}
