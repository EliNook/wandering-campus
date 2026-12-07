package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 玩家当前章节的运行时状态：精神值与电量。
 * 这是这两个数值的唯一权威写入来源（单源），前端只读 NodeResponse 里下发的值。
 * 进入章节入口节点时重置为满值（100/100）。
 */
@Entity
@Table(name = "player_state")
public class PlayerState {

    public static final int MAX = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", unique = true, nullable = false)
    private Long accountId;

    @Column(nullable = false)
    private int sanity = MAX;

    @Column(nullable = false)
    private int battery = MAX;

    /** 本局已使用的提示次数，进入章节入口时重置为 0。用于结局评级。 */
    @Column(nullable = false)
    private int hintCount = 0;

    protected PlayerState() {
        // JPA 需要的无参构造
    }

    public PlayerState(Long accountId) {
        this.accountId = accountId;
    }

    public Long getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public int getSanity() {
        return sanity;
    }

    public void setSanity(int sanity) {
        this.sanity = sanity;
    }

    public int getBattery() {
        return battery;
    }

    public void setBattery(int battery) {
        this.battery = battery;
    }

    public int getHintCount() {
        return hintCount;
    }

    public void setHintCount(int hintCount) {
        this.hintCount = hintCount;
    }
}
