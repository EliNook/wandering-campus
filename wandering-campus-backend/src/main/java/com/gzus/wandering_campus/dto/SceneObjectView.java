package com.gzus.wandering_campus.dto;

/** 下发给前端的可探索物件：只暴露 code 和名称，不暴露它是否藏线索、反馈是什么（防作弊）。 */
public record SceneObjectView(String code, String name) {}
