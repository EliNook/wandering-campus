package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 玩家点击场景物件：nodeId 是当前节点，objectCode 是被点击的物件编码。 */
public record ExploreRequest(@NotNull Long nodeId, @NotBlank String objectCode) {}
