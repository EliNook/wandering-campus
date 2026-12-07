package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 与守夜人对话请求：带上当前章节 / 节点作为上下文，以及对话历史。
 * nodeId 可为空（在章节列表页时）。
 */
public record AiChatRequest(
        @NotNull Long chapterId,
        Long nodeId,
        List<ChatMessage> messages) {
}
