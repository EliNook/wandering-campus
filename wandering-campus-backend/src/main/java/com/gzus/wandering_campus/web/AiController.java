package com.gzus.wandering_campus.web;

import com.gzus.wandering_campus.dto.AiChatRequest;
import com.gzus.wandering_campus.dto.AiChatResponse;
import com.gzus.wandering_campus.dto.AiHintResponse;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.service.AiService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 守夜人接口（需登录）。
 * - POST /api/ai/chat  带当前章节/节点上下文与对话历史，返回守夜人的回复（自由对话，不消耗状态）
 * - POST /api/ai/hint  求一次正式提示：质量按已收集线索数分级，消耗精神值，返回最新状态
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/chat")
    public AiChatResponse chat(
            @AuthenticationPrincipal Account account, @Valid @RequestBody AiChatRequest request) {
        return new AiChatResponse(
                aiService.chat(
                        account.getId(),
                        request.chapterId(),
                        request.nodeId(),
                        request.messages()));
    }

    @PostMapping("/hint")
    public AiHintResponse hint(
            @AuthenticationPrincipal Account account, @Valid @RequestBody AiChatRequest request) {
        return aiService.hint(
                account.getId(),
                request.chapterId(),
                request.nodeId(),
                request.messages());
    }
}
