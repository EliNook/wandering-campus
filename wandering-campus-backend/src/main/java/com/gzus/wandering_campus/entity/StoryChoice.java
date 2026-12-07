package com.gzus.wandering_campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 剧情选项：节点下方的可点击按钮，点击后跳到 targetNodeId 那个节点。 */
@Entity
@Table(name = "story_choice")
public class StoryChoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 属于哪个节点，对应 story_node.id。 */
    @Column(name = "node_id", nullable = false)
    private Long nodeId;

    @Column(nullable = false, length = 200)
    private String text;

    /** 选中后跳到的节点 id。 */
    @Column(name = "target_node_id", nullable = false)
    private Long targetNodeId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    /** 选中该选项对精神值的变化量（可正可负，null 视为 0）。静态配置。 */
    @Column(name = "sanity_delta")
    private Integer sanityDelta;

    /** 选中该选项对电量的变化量（可正可负，null 视为 0）。静态配置。 */
    @Column(name = "battery_delta")
    private Integer batteryDelta;

    protected StoryChoice() {
        // JPA 需要的无参构造
    }

    public StoryChoice(Long nodeId, String text, Long targetNodeId, int orderIndex) {
        this.nodeId = nodeId;
        this.text = text;
        this.targetNodeId = targetNodeId;
        this.orderIndex = orderIndex;
    }

    public Long getId() {
        return id;
    }

    public Long getNodeId() {
        return nodeId;
    }

    public String getText() {
        return text;
    }

    public Long getTargetNodeId() {
        return targetNodeId;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public Integer getSanityDelta() {
        return sanityDelta;
    }

    public void setSanityDelta(Integer sanityDelta) {
        this.sanityDelta = sanityDelta;
    }

    public Integer getBatteryDelta() {
        return batteryDelta;
    }

    public void setBatteryDelta(Integer batteryDelta) {
        this.batteryDelta = batteryDelta;
    }
}
