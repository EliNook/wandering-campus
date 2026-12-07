package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.SaveSlot;

/** 一个存档槽：在哪一章的哪个节点，展示用的章节名/节点名一起带回去。 */
public record SaveSlotResponse(
        Long id,
        Long chapterId,
        String chapterTitle,
        Long nodeId,
        String nodeTitle,
        String label,
        String createdAt) {

    public static SaveSlotResponse from(SaveSlot slot, String chapterTitle, String nodeTitle) {
        return new SaveSlotResponse(
                slot.getId(),
                slot.getChapterId(),
                chapterTitle,
                slot.getNodeId(),
                nodeTitle,
                slot.getLabel(),
                slot.getCreatedAt().toString());
    }
}
