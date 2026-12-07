package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.StoryNode;
import java.util.List;

/**
 * 一个剧情节点，连带它的全部选项。
 * collectedClue：进入这个节点时新获得的线索（首次发现才有值，用于前端弹提示）。
 * hasPuzzle：该节点是否是密码锁节点；若是，前端会渲染密码输入框（正确密码不下发）。
 * sceneObjects：该节点的可探索物件（非空时线索需手动探索获得）。
 * endingRating：仅 ENDING 节点有值，展示本次通关的评级。
 */
public record NodeResponse(
        Long id,
        String code,
        String title,
        String content,
        String type,
        Long chapterId,
        List<ChoiceResponse> choices,
        ClueResponse collectedClue,
        boolean hasPuzzle,
        String puzzleType,
        Integer puzzleLength,
        String puzzleHint,
        Integer puzzleAttemptsLeft,
        List<SceneObjectView> sceneObjects,
        Integer sanity,
        Integer battery,
        EndingRating endingRating) {

    public static NodeResponse from(
            StoryNode node,
            List<ChoiceResponse> choices,
            ClueResponse collectedClue,
            Integer puzzleAttemptsLeft,
            List<SceneObjectView> sceneObjects,
            Integer sanity,
            Integer battery,
            EndingRating endingRating) {
        boolean hasPuzzle = node.getPuzzlePassword() != null && !node.getPuzzlePassword().isBlank();
        // null 视为 PASSWORD，兼容旧数据（ddl-auto 加列前已存在的行）。
        String puzzleType = hasPuzzle
                ? (node.getPuzzleType() != null ? node.getPuzzleType() : "PASSWORD")
                : null;
        return new NodeResponse(
                node.getId(),
                node.getCode(),
                node.getTitle(),
                node.getContent(),
                node.getType(),
                node.getChapterId(),
                choices,
                collectedClue,
                hasPuzzle,
                puzzleType,
                hasPuzzle ? node.getPuzzlePassword().length() : null,
                hasPuzzle ? node.getPuzzleHint() : null,
                hasPuzzle ? puzzleAttemptsLeft : null,
                sceneObjects,
                sanity,
                battery,
                endingRating);
    }
}
