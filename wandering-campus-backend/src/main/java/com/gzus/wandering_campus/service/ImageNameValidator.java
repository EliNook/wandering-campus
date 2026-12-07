package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.exception.InvalidImageNameException;

/**
 * 图片名称校验：去除首尾空白后长度 1–80 字符，不含斜杠与控制字符。
 */
public final class ImageNameValidator {

    public static final int MIN_LENGTH = 1;
    public static final int MAX_LENGTH = 80;

    private ImageNameValidator() {
    }

    /** 校验通过返回去除首尾空白后的名称；违规抛 InvalidImageNameException。 */
    public static String validate(String raw) {
        if (raw == null) {
            throw new InvalidImageNameException("图片名称不能为空");
        }
        String name = raw.trim();
        if (name.isEmpty()) {
            throw new InvalidImageNameException("图片名称不能为空");
        }
        if (name.length() > MAX_LENGTH) {
            throw new InvalidImageNameException("图片名称不能超过 80 字符");
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '/' || c == '\\' || c < 0x20 || c == 0x7F) {
                throw new InvalidImageNameException("图片名称不能包含斜杠或控制字符");
            }
        }
        return name;
    }
}
