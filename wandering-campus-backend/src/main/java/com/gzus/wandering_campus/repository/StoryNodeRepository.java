package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.StoryNode;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoryNodeRepository extends JpaRepository<StoryNode, Long> {

    /** 按顺序返回某章节的全部节点。 */
    List<StoryNode> findByChapterIdOrderByOrderIndexAsc(Long chapterId);

    /** 找某章节的入口节点。 */
    Optional<StoryNode> findFirstByChapterIdAndTypeOrderByOrderIndexAsc(Long chapterId, String type);

    /** 判断某章节是否已经有节点（供初始化数据使用）。 */
    boolean existsByChapterId(Long chapterId);

    /** 按节点编码查找（供播种线索绑定时定位节点）。 */
    Optional<StoryNode> findByCode(String code);
}
