package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 章节：游戏的一章（如「旧图书馆 · 四楼」）。
 * 剧本内容全部存在数据库里，代码只负责按数据推进，避免把剧情写死在 Java 中。
 */
@Entity
@Table(name = "chapter")
public class Chapter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 章节编码，供前端路由与接口引用，如 chapter-1。 */
    @Column(nullable = false, length = 40, unique = true)
    private String code;

    @Column(nullable = false, length = 80)
    private String title;

    @Column(nullable = false, length = 200)
    private String summary;

    /** 章节目录顺序，从 1 开始。 */
    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    protected Chapter() {
        // JPA 需要的无参构造
    }

    public Chapter(String code, String title, String summary, int orderIndex) {
        this.code = code;
        this.title = title;
        this.summary = summary;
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

    public String getSummary() {
        return summary;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }
}
