package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotNull;

/** 存盘请求：当前在某章的某个节点，可选备注。 */
public record SaveRequest(
        @NotNull Long chapterId,
        @NotNull Long nodeId,
        String label) {
}
