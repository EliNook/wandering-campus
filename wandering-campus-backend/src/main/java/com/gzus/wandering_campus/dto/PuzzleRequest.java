package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 提交密码：nodeId 是当前密码锁节点，password 是玩家输入。 */
public record PuzzleRequest(@NotNull Long nodeId, @NotBlank String password) {}
