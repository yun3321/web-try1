package com.cpsharing.common.security;

import com.cpsharing.common.BizException;

import java.util.regex.Pattern;

/**
 * 统一输入校验与输出编码工具。
 * 所有进入业务层的查询参数、表单、接口入参先在此做白名单/长度/范围校验，
 * 从源头降低 SQL 注入、XSS、非法参数带来的风险。
 */
public final class ValidationUtil {

    private ValidationUtil() {}

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{4,20}$");
    private static final Pattern PHONE = Pattern.compile("^1\\d{10}$");
    private static final Pattern SAFE_TEXT = Pattern.compile("^[\\u4e00-\\u9fa5A-Za-z0-9_\\-·，。、！？！？：；“”‘’（）() /@.]*$");

    public static void checkUsername(String username) {
        if (username == null || !USERNAME.matcher(username.trim()).matches()) {
            throw new BizException(400, "用户名必须为 4-20 位字母、数字或下划线");
        }
    }

    public static void checkPhone(String phone) {
        if (phone == null || !PHONE.matcher(phone.trim()).matches()) {
            throw new BizException(400, "请输入正确的 11 位手机号");
        }
    }

    /** 密码策略：6~64 位，须同时包含字母与数字；不允许空白字符 */
    public static void checkPassword(String password) {
        if (password == null || password.length() < 6 || password.length() > 64) {
            throw new BizException(400, "密码长度需为 6~64 位");
        }
        if (password.matches(".*\\s.*")) {
            throw new BizException(400, "密码不能包含空格");
        }
        boolean hasLetter = password.matches(".*[A-Za-z].*");
        boolean hasDigit = password.matches(".*\\d.*");
        if (!hasLetter || !hasDigit) {
            throw new BizException(400, "密码须同时包含字母和数字");
        }
    }

    public static void checkLength(String text, int max, String field) {
        if (text != null && text.length() > max) {
            throw new BizException(400, field + "不能超过 " + max + " 字");
        }
    }

    public static void checkRange(Integer value, int min, int max, String field) {
        if (value == null || value < min || value > max) {
            throw new BizException(400, field + "需在 " + min + "~" + max + " 之间");
        }
    }

    /** 枚举白名单校验：值必须落在允许集合内 */
    public static void checkOneOf(String value, String[] allowed, String field) {
        if (value == null) {
            throw new BizException(400, field + "不能为空");
        }
        for (String a : allowed) {
            if (a.equals(value)) return;
        }
        throw new BizException(400, field + "取值不合法");
    }

    /** 展示名（昵称/真实姓名）：限制长度并拒绝控制字符与尖括号，防止注入 HTML */
    public static void checkDisplayName(String text, int max, String field) {
        if (text == null) return;
        if (text.length() > max) {
            throw new BizException(400, field + "不能超过 " + max + " 个字");
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isISOControl(c) || c == '<' || c == '>') {
                throw new BizException(400, field + "包含非法字符");
            }
        }
    }

    /** 文本合法性粗校验：拦截明显的脚本/控制字符，长度受限 */
    public static void checkSafeText(String text, int max, String field) {
        checkLength(text, max, field);
        if (text != null && !text.isEmpty() && !SAFE_TEXT.matcher(text).matches()) {
            throw new BizException(400, field + "包含非法字符");
        }
    }

    /** 净化文件名：剥离目录路径、去除上级目录引用，只保留纯文件名 */
    public static String safeFileName(String fileName) {
        if (fileName == null) return null;
        String name = fileName.replace("\\", "/");
        int idx = name.lastIndexOf('/');
        if (idx >= 0) name = name.substring(idx + 1);
        if ("..".equals(name) || name.isEmpty()) {
            throw new BizException(400, "文件名不合法");
        }
        return name;
    }

    /** HTML 输出编码：转义 < > & " '，用于回显用户输入内容时做双保险 */
    public static String escapeHtml(String text) {
        if (text == null) return null;
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
