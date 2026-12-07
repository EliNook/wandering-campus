package com.gzus.wandering_campus.web;

import com.gzus.wandering_campus.dto.ClueResponse;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.service.ClueService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 线索接口（需登录）。
 * - GET  /api/clues                 线索册：全部线索，带当前账号是否已收集
 * - GET  /api/clues?chapterId=2     只看某一章的线索（多章节下隔离线索册 / 提示进度）
 * - POST /api/clues/{clueId}/collect  手动收集某条线索（幂等）
 */
@RestController
@RequestMapping("/api/clues")
public class ClueController {

    private final ClueService clueService;

    public ClueController(ClueService clueService) {
        this.clueService = clueService;
    }

    @GetMapping
    public List<ClueResponse> list(
            @AuthenticationPrincipal Account account,
            @RequestParam(required = false) Long chapterId) {
        if (chapterId != null) {
            return clueService.listForChapter(account.getId(), chapterId);
        }
        return clueService.listForAccount(account.getId());
    }

    @PostMapping("/{clueId}/collect")
    public ClueResponse collect(
            @AuthenticationPrincipal Account account, @PathVariable Long clueId) {
        return clueService.collect(account.getId(), clueId);
    }
}
