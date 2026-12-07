package com.gzus.wandering_campus.dto;

/**
 * 密码校验结果。
 * correct=true：密码对，node 为成功后跳转的节点。
 * correct=false：密码错；若 exhausted=true 说明次数耗尽，node 为失败结局节点，前端应直接跳转；
 *                否则 node 为 null，前端留在当前节点继续尝试（attemptsLeft 为剩余次数）。
 */
public record PuzzleResult(
        boolean correct, boolean exhausted, NodeResponse node, String message, Integer attemptsLeft) {}
