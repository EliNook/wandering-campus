package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotBlank;

/** 一条聊天消息：role 为 user / assistant，content 为文本。 */
public record ChatMessage(
        @NotBlank String role,
        @NotBlank String content) {
}
