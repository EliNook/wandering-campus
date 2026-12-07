package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.StoryChoice;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoryChoiceRepository extends JpaRepository<StoryChoice, Long> {

    /** 按顺序返回某节点的全部选项。 */
    List<StoryChoice> findByNodeIdOrderByOrderIndexAsc(Long nodeId);

    /** 找出源节点属于给定集合的选项（重灌剧本时清理用）。 */
    List<StoryChoice> findByNodeIdIn(Collection<Long> nodeIds);

    /** 找出目标节点属于给定集合的选项（重灌剧本时清理用）。 */
    List<StoryChoice> findByTargetNodeIdIn(Collection<Long> nodeIds);
}
