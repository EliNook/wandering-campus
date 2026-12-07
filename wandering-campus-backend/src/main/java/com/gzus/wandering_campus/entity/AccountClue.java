package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * 玩家线索收集记录：哪个账号收集了哪条线索。
 * 同一账号对同一条线索只能收集一次（唯一约束保证幂等）。
 */
@Entity
@Table(name = "account_clue", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"account_id", "clue_id"})
})
public class AccountClue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "clue_id", nullable = false)
    private Long clueId;

    @Column(name = "collected_at", nullable = false, updatable = false)
    private Instant collectedAt;

    protected AccountClue() {
        // JPA 需要的无参构造
    }

    public AccountClue(Long accountId, Long clueId) {
        this.accountId = accountId;
        this.clueId = clueId;
    }

    @PrePersist
    void onCreate() {
        if (collectedAt == null) {
            collectedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Long getClueId() {
        return clueId;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }
}
