package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 注册请求：identifier 为用户名或邮箱，password 6–64 字符。
 */
public record RegisterRequest(
        @NotBlank(message = "identifier 不能为空") String identifier,
        @NotBlank(message = "password 不能为空")
        @Size(min = 6, max = 64, message = "password 长度须为 6–64 字符") String password) {
}
