package com.gzus.wandering_campus.dto;

/**
 * 结局评级：到达 ENDING 节点时计算。
 * 分数 0-100，由线索、剩余精神、提示次数三个维度相加；坏结局硬封顶 C。
 * breakdown 是逐维度的可解释说明；hiddenEpilogue 仅在拿到 S 级时下发，作为解锁的隐藏尾声。
 */
public record EndingRating(
        String grade,
        int score,
        int clueCount,
        int hintCount,
        int remainingSanity,
        String breakdown,
        String hiddenEpilogue) {}
