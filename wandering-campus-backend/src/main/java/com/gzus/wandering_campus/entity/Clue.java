package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 线索定义：游戏世界里可以被玩家发现的线索。
 * 剧本里某个节点（story_node.clue_id）发现线索时，会给当前账号写一条 account_clue 收集记录。
 */
@Entity
@Table(name = "clue")
public class Clue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 线索编码，播种与互相引用用，如 clue-lamp。 */
    @Column(nullable = false, length = 60, unique = true)
    private String code;

    @Column(nullable = false, length = 80)
    private String title;

    /** 线索详情，可能较长，用 TEXT 存。 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    /** 所属章节 id，对应 chapter.id。 */
    @Column(name = "chapter_id", nullable = false)
    private Long chapterId;

    /** 同一章内线索的展示顺序。 */
    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    protected Clue() {
        // JPA 需要的无参构造
    }

    public Clue(String code, String title, String description, Long chapterId, int orderIndex) {
        this.code = code;
        this.title = title;
        this.description = description;
        this.chapterId = chapterId;
        this.orderIndex = orderIndex;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Long getChapterId() {
        return chapterId;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }
}
