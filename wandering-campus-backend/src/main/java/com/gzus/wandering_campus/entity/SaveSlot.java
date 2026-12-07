package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 存档槽：记录某个账号在某一章的某个节点上的进度。
 * 一个账号可以有多个存档（多次手动存盘），按创建时间倒序展示。
 */
@Entity
@Table(name = "save_slot")
public class SaveSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "chapter_id", nullable = false)
    private Long chapterId;

    /** 存盘时所在的剧情节点 id，对应 story_node.id。 */
    @Column(name = "node_id", nullable = false)
    private Long nodeId;

    /** 存档备注，如「亮灯的阅览室 · 手动存档」。 */
    @Column(nullable = false, length = 120)
    private String label;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SaveSlot() {
        // JPA 需要的无参构造
    }

    public SaveSlot(Long accountId, Long chapterId, Long nodeId, String label) {
        this.accountId = accountId;
        this.chapterId = chapterId;
        this.nodeId = nodeId;
        this.label = label;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Long getChapterId() {
        return chapterId;
    }

    public Long getNodeId() {
        return nodeId;
    }

    public String getLabel() {
        return label;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
