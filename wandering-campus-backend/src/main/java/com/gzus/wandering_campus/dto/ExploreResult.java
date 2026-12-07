package com.gzus.wandering_campus.dto;

/**
 * 探索结果：feedback 是点击后给玩家看的描述；
 * 若该物件藏有线索且是首次发现，collectedClue 有值（前端据此弹线索提示）。
 */
public record ExploreResult(String feedback, ClueResponse collectedClue) {}
