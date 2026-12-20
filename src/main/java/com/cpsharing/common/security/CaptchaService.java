package com.cpsharing.common.security;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 图形验证码服务：生成干扰线条纹验证码图片，校验通过后立即作废，防止暴力破解与反复试错。
 */
@Service
public class CaptchaService {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 44;
    private static final int LENGTH = 4;
    private static final SecureRandom RANDOM = new SecureRandom();

    /** 生成验证码并写入会话，返回前端可直接展示的 Base64 图片 */
    public Map<String, Object> generate(HttpSession session) {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(240, 244, 250));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // 干扰曲线
        for (int i = 0; i < 5; i++) {
            g.setColor(new Color(180, 190, 210));
            g.drawLine(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT),
                    RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT));
        }
        // 噪点
        for (int i = 0; i < 30; i++) {
            g.setColor(new Color(RANDOM.nextInt(180), RANDOM.nextInt(180), RANDOM.nextInt(180)));
            g.drawRect(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT), 1, 1);
        }

        g.setFont(new Font("SansSerif", Font.BOLD, 26));
        for (int i = 0; i < LENGTH; i++) {
            g.setColor(new Color(30 + RANDOM.nextInt(60), 50 + RANDOM.nextInt(60), 120));
            g.drawString(String.valueOf(code.charAt(i)), 14 + i * 24, 30 + RANDOM.nextInt(6) - 3);
        }
        g.dispose();

        String base64;
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            base64 = Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("验证码生成失败", e);
        }

        session.setAttribute(SecurityUtils.SESSION_CAPTCHA, code.toString());
        session.setAttribute(SecurityUtils.SESSION_CAPTCHA_TIME, System.currentTimeMillis());

        Map<String, Object> result = new HashMap<>();
        result.put("image", "data:image/png;base64," + base64);
        return result;
    }

    /**
     * 校验验证码：5 分钟内有效，忽略大小写；校验成功或失败都立即作废，避免重放。
     */
    public boolean validate(HttpSession session, String input) {
        if (session == null || input == null || input.isBlank()) {
            return false;
        }
        String code = (String) session.getAttribute(SecurityUtils.SESSION_CAPTCHA);
        Long time = (Long) session.getAttribute(SecurityUtils.SESSION_CAPTCHA_TIME);
        session.removeAttribute(SecurityUtils.SESSION_CAPTCHA);
        session.removeAttribute(SecurityUtils.SESSION_CAPTCHA_TIME);
        if (code == null || time == null) {
            return false;
        }
        if (System.currentTimeMillis() - time > SecurityUtils.CAPTCHA_EXPIRE_MINUTES * 60_000L) {
            return false;
        }
        return code.equalsIgnoreCase(input.trim());
    }
}
