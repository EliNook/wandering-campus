package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * 图片实体，对应 images 表。
 * account_id 不加外键约束，仅作索引——数据归属隔离统一收口在 ImageRepository，
 * 避免并行任务实体间强耦合。更名只改 name，stored_name 与 upload_time 保持不变。
 */
@Entity
@Table(name = "images", indexes = @Index(name = "idx_images_account", columnList = "account_id"))
@Getter
@Setter
@NoArgsConstructor
public class Image {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属用户 id，所有查询必须以此为过滤条件。 */
    @Column(name = "account_id", nullable = false)
    private Long accountId;

    /** 显示名称，1–80 字符。 */
    @Column(nullable = false, length = 80)
    private String name;

    /** 文件字节数。 */
    @Column(nullable = false)
    private int size;

    /** MIME 类型：image/png / image/jpeg / image/webp。 */
    @Column(nullable = false, length = 20)
    private String type;

    /** 服务端生成的落盘文件名（UUID + 扩展名），用户输入不参与路径。 */
    @Column(name = "stored_name", nullable = false, length = 64, unique = true)
    private String storedName;

    /** 上传时间（ISO 8601）。 */
    @Column(name = "upload_time", nullable = false, updatable = false)
    private Instant uploadTime;

    @PrePersist
    void onCreate() {
        if (uploadTime == null) {
            uploadTime = Instant.now();
        }
    }
}
