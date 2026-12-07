package com.gzus.wandering_campus.web;

/**
 * 统一错误响应结构（对应 api.md：{ status, key, message }）。
 */
public record ErrorResponse(int status, String key, String message) {
}
