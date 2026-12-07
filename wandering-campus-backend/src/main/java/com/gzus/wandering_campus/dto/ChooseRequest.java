package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotNull;

/** 玩家点了哪个选项。 */
public record ChooseRequest(@NotNull(message = "选项不能为空") Long choiceId) {}
