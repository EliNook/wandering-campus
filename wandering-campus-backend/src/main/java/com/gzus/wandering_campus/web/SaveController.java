package com.gzus.wandering_campus.web;

import com.gzus.wandering_campus.dto.SaveRequest;
import com.gzus.wandering_campus.dto.SaveSlotResponse;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.service.SaveService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 存档接口（需登录）。
 * - GET    /api/saves        当前账号的存档列表（最新在前）
 * - POST   /api/saves        存盘：在 chapterId 的 nodeId 处存一条
 * - GET    /api/saves/{id}   读档：取某条存档的章节/节点信息
 * - DELETE /api/saves/{id}   删除某条存档
 */
@RestController
@RequestMapping("/api/saves")
public class SaveController {

    private final SaveService saveService;

    public SaveController(SaveService saveService) {
        this.saveService = saveService;
    }

    @GetMapping
    public List<SaveSlotResponse> list(@AuthenticationPrincipal Account account) {
        return saveService.list(account.getId());
    }

    @PostMapping
    public ResponseEntity<SaveSlotResponse> create(
            @AuthenticationPrincipal Account account, @Valid @RequestBody SaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        saveService.create(
                                account.getId(),
                                request.chapterId(),
                                request.nodeId(),
                                request.label()));
    }

    @GetMapping("/{id}")
    public SaveSlotResponse get(@AuthenticationPrincipal Account account, @PathVariable Long id) {
        return saveService.get(account.getId(), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal Account account, @PathVariable Long id) {
        saveService.delete(account.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
