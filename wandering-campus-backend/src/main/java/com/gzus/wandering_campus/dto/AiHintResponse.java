package com.gzus.wandering_campus.dto;

/**
 * 守夜人提示的返回：回复 + 扣减后的最新状态 + 本次提示的线索等级。
 * clueCount：当前已收集线索数；hintLevel：0~3，越大透露越多；
 * afforded：false 表示精神不足、本次未扣费也未调用大模型。
 */
public record AiHintResponse(
        String reply,
        Integer sanity,
        Integer battery,
        int clueCount,
        int hintLevel,
        boolean afforded) {}
