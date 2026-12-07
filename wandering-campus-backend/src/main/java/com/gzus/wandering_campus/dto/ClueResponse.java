package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.Clue;

/**
 * 一条线索，附带当前账号是否已收集。
 * 未收集时前端只展示标题（详情打码），收集后才展示 description。
 */
public record ClueResponse(
        Long id,
        String code,
        String title,
        String description,
        Long chapterId,
        int orderIndex,
        boolean collected) {

    public static ClueResponse from(Clue clue, boolean collected) {
        return new ClueResponse(
                clue.getId(),
                clue.getCode(),
                clue.getTitle(),
                clue.getDescription(),
                clue.getChapterId(),
                clue.getOrderIndex(),
                collected);
    }

    public static ClueResponse from(Clue clue) {
        return from(clue, true);
    }
}
