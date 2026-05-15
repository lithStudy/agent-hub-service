package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.List;

/**
 * 知识链路查询结果模型
 *
 * @author System
 * @since 2025-09-29
 */
@Data
public class PathResult {
    private String startNode;
    private String startNodeType;
    private String endNode;
    private String endNodeType;
    private Integer pathLength;
    /**
     * 路径权重得分（新版，替代credibilityScore和popularityScore）
     */
    private Double weightScore;
    /**
     * @deprecated 请使用weightScore，保留用于向后兼容
     */
    @Deprecated
    private Double credibilityScore;
    /**
     * @deprecated 请使用weightScore，保留用于向后兼容
     */
    @Deprecated
    private Double popularityScore;
    private List<PathNode> nodes;
    private List<String> relationships;
    private String pathText;
    private String reasonText;
    private Double combinedScore; // 综合评分，用于排序

    /**
     * 路径节点
     */
    @Data
    public static class PathNode {
        private String name;
        private String type;
        private String label;
    }


}
