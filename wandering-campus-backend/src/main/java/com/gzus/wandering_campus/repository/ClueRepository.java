package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.Clue;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClueRepository extends JpaRepository<Clue, Long> {

    /** 按顺序返回某一章的全部线索定义。 */
    List<Clue> findByChapterIdOrderByOrderIndexAsc(Long chapterId);

    /** 全部线索，按章节内顺序排列。 */
    List<Clue> findAllByOrderByOrderIndexAsc();

    Optional<Clue> findByCode(String code);
}
