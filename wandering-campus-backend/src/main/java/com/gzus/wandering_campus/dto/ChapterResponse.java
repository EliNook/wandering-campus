package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.Chapter;

/** 章节列表项：只暴露前端渲染需要的字段。 */
public record ChapterResponse(Long id, String code, String title, String summary, int orderIndex) {

    public static ChapterResponse from(Chapter chapter) {
        return new ChapterResponse(chapter.getId(), chapter.getCode(), chapter.getTitle(),
                chapter.getSummary(), chapter.getOrderIndex());
    }
}
