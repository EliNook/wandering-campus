package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * 用户账号实体，对应 accounts 表。
 * 密码仅保存 BCrypt 摘要（password_hash），绝不明文存储。
 */
@Entity
@Table(name = "accounts", uniqueConstraints = {
        @UniqueConstraint(columnNames = "username"),
        @UniqueConstraint(columnNames = "email")
})
@Getter
@Setter
@NoArgsConstructor
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 用户名，2–32 字符且不含空格；邮箱注册时由邮箱前缀派生。 */
    @Column(nullable = false, length = 64)
    private String username;

    /** 邮箱，唯一；纯用户名注册时为空。 */
    @Column(length = 255)
    private String email;

    /** BCrypt 密码摘要。 */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** 创建时间（ISO 8601）。 */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
