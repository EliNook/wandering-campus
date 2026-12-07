package com.gzus.wandering_campus.service;

import java.util.regex.Pattern;

/**
 * 注册凭据（identifier）格式规则，对应 api.md：
 * 含 @ 按邮箱校验；否则按用户名校验（2–32 字符、不含空格）。
 */
public final class IdentifierValidator {

    /** 邮箱：本地部分@域名。 */
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private IdentifierValidator() {
    }

    public static boolean isEmail(String identifier) {
        return identifier != null && EMAIL.matcher(identifier).matches();
    }

    public static boolean isValidUsername(String username) {
        // 用户名 2–32 字符且不含任何空白字符（含全角空格，Character.isWhitespace 可覆盖）
        if (username == null || username.length() < 2 || username.length() > 32) {
            return false;
        }
        return username.chars().noneMatch(Character::isWhitespace);
    }
}
