package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.Chapter;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChapterRepository extends JpaRepository<Chapter, Long> {

    /** 按章节顺序返回全部章节。 */
    List<Chapter> findAllByOrderByOrderIndexAsc();

    /** 按编码查找章节（供初始化数据使用）。 */
    java.util.Optional<Chapter> findByCode(String code);
}
