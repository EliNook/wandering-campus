package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.StoryChoice;

/** 节点下方的一个选项。 */
public record ChoiceResponse(Long id, String text, int orderIndex) {

    public static ChoiceResponse from(StoryChoice choice) {
        return new ChoiceResponse(choice.getId(), choice.getText(), choice.getOrderIndex());
    }
}
