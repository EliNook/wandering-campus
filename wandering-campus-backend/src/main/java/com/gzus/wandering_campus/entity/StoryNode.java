package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 剧情节点：玩家在某一刻看到的「一屏内容」。
 * type 取值：START（章节入口）、NORMAL（普通节点）、ENDING（结局，无选项）。
 */
@Entity
@Table(name = "story_node")
public class StoryNode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属章节 id，对应 chapter.id。 */
    @Column(name = "chapter_id", nullable = false)
    private Long chapterId;

    /** 节点编码，便于写剧本时互相引用，如 n1。 */
    @Column(nullable = false, length = 60, unique = true)
    private String code;

    @Column(nullable = false, length = 80)
    private String title;

    /** 正文，可能较长，用 TEXT 存。 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false, length = 20)
    private String type;

    /** 到达这个节点时会自动发现的线索 id，对应 clue.id；没有则为 null。 */
    @Column(name = "clue_id")
    private Long clueId;

    /** 密码谜题：正确密码。非空表示该节点是一个密码锁节点，需校验密码才能推进。 */
    @Column(name = "puzzle_password", length = 40)
    private String puzzlePassword;

    /** 密码正确后跳转到的节点 id（通常是好结局）。 */
    @Column(name = "puzzle_success_node_id")
    private Long puzzleSuccessNodeId;

    /** 密码输错次数耗尽后跳转到的节点 id（通常是坏结局）。 */
    @Column(name = "puzzle_fail_node_id")
    private Long puzzleFailNodeId;

    /** 给玩家的密码提示，会下发到前端。 */
    @Column(name = "puzzle_hint", length = 200)
    private String puzzleHint;

    /** 最多可尝试次数，默认 3。 */
    @Column(name = "puzzle_max_attempts")
    private Integer puzzleMaxAttempts;

    /**
     * 谜题类型：PASSWORD（数字密码，默认）/ KEYWORD（关键词文本）。
     * 前端据此渲染不同的输入框；后端统一用字符串相等校验。
     */
    @Column(name = "puzzle_type", length = 20)
    private String puzzleType;

    /**
     * 该节点的可探索物件（JSON 数组）。非空时，线索不再自动收集，
     * 玩家需点击对应物件才触发收集。下发前端时只暴露 code/name，不暴露 clueCode/feedback。
     */
    @Column(name = "scene_objects", columnDefinition = "TEXT")
    private String sceneObjects;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    protected StoryNode() {
        // JPA 需要的无参构造
    }

    public StoryNode(Long chapterId, String code, String title, String content, String type, int orderIndex) {
        this.chapterId = chapterId;
        this.code = code;
        this.title = title;
        this.content = content;
        this.type = type;
        this.orderIndex = orderIndex;
    }

    public Long getId() {
        return id;
    }

    public Long getChapterId() {
        return chapterId;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getType() {
        return type;
    }

    public Long getClueId() {
        return clueId;
    }

    public void setClueId(Long clueId) {
        this.clueId = clueId;
    }

    public String getPuzzlePassword() {
        return puzzlePassword;
    }

    public void setPuzzlePassword(String puzzlePassword) {
        this.puzzlePassword = puzzlePassword;
    }

    public Long getPuzzleSuccessNodeId() {
        return puzzleSuccessNodeId;
    }

    public void setPuzzleSuccessNodeId(Long puzzleSuccessNodeId) {
        this.puzzleSuccessNodeId = puzzleSuccessNodeId;
    }

    public Long getPuzzleFailNodeId() {
        return puzzleFailNodeId;
    }

    public void setPuzzleFailNodeId(Long puzzleFailNodeId) {
        this.puzzleFailNodeId = puzzleFailNodeId;
    }

    public String getPuzzleHint() {
        return puzzleHint;
    }

    public void setPuzzleHint(String puzzleHint) {
        this.puzzleHint = puzzleHint;
    }

    public Integer getPuzzleMaxAttempts() {
        return puzzleMaxAttempts;
    }

    public void setPuzzleMaxAttempts(Integer puzzleMaxAttempts) {
        this.puzzleMaxAttempts = puzzleMaxAttempts;
    }

    public String getPuzzleType() {
        return puzzleType;
    }

    public void setPuzzleType(String puzzleType) {
        this.puzzleType = puzzleType;
    }

    public String getSceneObjects() {
        return sceneObjects;
    }

    public void setSceneObjects(String sceneObjects) {
        this.sceneObjects = sceneObjects;
    }

    public int getOrderIndex() {
        return orderIndex;
    }
}
