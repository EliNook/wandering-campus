package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.Image;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 图片仓库：数据归属隔离的唯一入口。
 * 所有方法都要求传入 accountId，按 id 查询必须同时匹配用户，
 * 分页查询按上传时间倒序、时间相同按 id 倒序（规范要求）。
 */
public interface ImageRepository extends JpaRepository<Image, Long> {

    /** 按 id + 用户精确查询；查不到（不存在或不属于该用户）返回空。 */
    Optional<Image> findByIdAndAccountId(Long id, Long accountId);

    /** 当前用户的图片分页列表，上传时间倒序、id 倒序。 */
    Page<Image> findByAccountIdOrderByUploadTimeDescIdDesc(Long accountId, Pageable pageable);
}
