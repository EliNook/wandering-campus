package com.gzus.wandering_campus.web;

import com.gzus.wandering_campus.dto.ChapterResponse;
import com.gzus.wandering_campus.dto.ChooseRequest;
import com.gzus.wandering_campus.dto.ExploreRequest;
import com.gzus.wandering_campus.dto.ExploreResult;
import com.gzus.wandering_campus.dto.NodeResponse;
import com.gzus.wandering_campus.dto.PuzzleRequest;
import com.gzus.wandering_campus.dto.PuzzleResult;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.service.StoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 剧情接口（需登录，未登录由安全层返回 401 UNAUTHORIZED）。
 * - 章节列表
 * - 取某章节入口节点
 * - 按 id 取节点
 * - 提交选项，跳到下一个节点
 * 读取节点时会顺带给当前账号发现该节点绑定的线索。
 */
@RestController
@RequestMapping("/api/story")
public class StoryController {

    private final StoryService storyService;

    public StoryController(StoryService storyService) {
        this.storyService = storyService;
    }

    @GetMapping("/chapters")
    public List<ChapterResponse> listChapters(@AuthenticationPrincipal Account account) {
        return storyService.listChapters();
    }

    @GetMapping("/chapters/{chapterId}/entry")
    public NodeResponse entry(
            @AuthenticationPrincipal Account account, @PathVariable Long chapterId) {
        return storyService.entryNode(chapterId, account.getId());
    }

    @GetMapping("/nodes/{nodeId}")
    public NodeResponse node(
            @AuthenticationPrincipal Account account, @PathVariable Long nodeId) {
        return storyService.getNode(nodeId, account.getId());
    }

    @PostMapping("/choices")
    public NodeResponse choose(
            @AuthenticationPrincipal Account account, @Valid @RequestBody ChooseRequest request) {
        return storyService.choose(request.choiceId(), account.getId());
    }

    /** 提交密码：正确返回成功节点，错误返回剩余次数，次数耗尽返回失败结局节点。 */
    @PostMapping("/puzzle")
    public PuzzleResult puzzle(
            @AuthenticationPrincipal Account account, @Valid @RequestBody PuzzleRequest request) {
        return storyService.submitPuzzle(request.nodeId(), request.password(), account.getId());
    }

    /** 点击场景里的可探索物件，返回反馈；若藏有线索且首次发现则附上新线索。 */
    @PostMapping("/explore")
    public ExploreResult explore(
            @AuthenticationPrincipal Account account, @Valid @RequestBody ExploreRequest request) {
        return storyService.explore(request.nodeId(), request.objectCode(), account.getId());
    }
}
