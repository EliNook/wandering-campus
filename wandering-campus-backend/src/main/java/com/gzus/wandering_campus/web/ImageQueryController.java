package com.gzus.wandering_campus.web;

import com.gzus.wandering_campus.dto.ImagePageResponse;
import com.gzus.wandering_campus.dto.ImageResponse;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.service.ImageQueryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 图片列表与更名接口（api.md「图库图片管理」模块，任务 B）。
 * 均需登录（未登录由安全层返回 401）；错误复用全局异常处理的统一错误结构。
 */
@RestController
@RequestMapping("/api/images")
public class ImageQueryController {

    private final ImageQueryService imageQueryService;

    public ImageQueryController(ImageQueryService imageQueryService) {
        this.imageQueryService = imageQueryService;
    }

    /** 当前用户图片分页列表：page 1 起正整数（默认 1），size 1–50 整数（默认 10）。 */
    @GetMapping
    public ImagePageResponse list(@AuthenticationPrincipal Account user,
                                  @RequestParam(required = false) String page,
                                  @RequestParam(required = false) String size) {
        return imageQueryService.list(user.getId(),
                parseInt(page, 1, "page 须为正整数"),
                parseInt(size, 10, "size 须为 1–50 的整数"));
    }

    /** 重命名图片：只改 name，保留原文件与上传时间。 */
    @PatchMapping("/{id}")
    public ImageResponse rename(@AuthenticationPrincipal Account user,
                                @PathVariable Long id,
                                @RequestBody RenameRequest request) {
        return imageQueryService.rename(id, user.getId(), request.name());
    }

    /** 查询参数转整数：缺省用默认值，非数字抛 IllegalArgumentException（→400 VALIDATION_ERROR）。 */
    private static int parseInt(String raw, int defaultValue, String errorMessage) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(errorMessage);
        }
    }

    /** 重命名请求体：{ "name": "新名称" }。 */
    record RenameRequest(String name) {
    }
}
