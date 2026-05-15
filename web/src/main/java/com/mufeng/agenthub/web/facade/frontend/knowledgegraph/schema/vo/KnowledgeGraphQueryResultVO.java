package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 知识图谱智能查询结果VO
 * 设计目标：简单清晰，适合作为大模型RAG提示词的一部分
 *
 * @author System
 * @since 2025-10-10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeGraphQueryResultVO {
    
    /**
     * 从查询文本中提取的实体列表
     */
    private List<String> entities;
    
    /**
     * 查询到的所有路径
     */
    private List<KnowledgePath> paths;
    
    /**
     * 聚合去重后的全局推理文本
     * 将多条路径中的重复节点/关系去重，生成精简的摘要文本
     * 用于RAG提示词，减少冗余信息，提高推理质量
     */
    private String aggregatedReasonText;
    
    
    
    /**
     * 知识路径 - 从起点实体到终点的完整路径
     * 设计原则：简单、清晰、易于理解，适合作为提示词
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KnowledgePath {
        
        /**
         * 起点节点名称（从查询中提取的实体）
         */
        private String startNode;
        
        /**
         * 起点节点类型（如：疾病、症状等）
         */
        private String startNodeType;
        
        /**
         * 终点节点名称
         */
        private String endNode;
        
        /**
         * 终点节点类型（运动方式、运动类型、运动强度、运动注意事项）
         */
        private String endNodeType;
        
        /**
         * 路径长度（节点数量）
         */
        private Integer pathLength;
        
        /**
         * 医学可信度评分（0.0-1.0）
         * 综合路径上所有关系的可信度得出(乘积)
         */
        private Double credibilityScore;
        
        /**
         * 常见度评分（0.0-1.0）
         * 综合路径上所有关系的常见度得出(乘积)
         */
        private Double popularityScore;
        
        /**
         * 路径上的所有节点（按顺序）- 用于前端展示
         */
        private List<PathNode> nodes;
        
        /**
         * 路径上的所有关系名称（按顺序）- 用于前端展示
         */
        private List<String> relationships;
        
        /**
         * 路径的文本描述 - 用于RAG提示词
         * 格式示例："糖尿病 --[适合]--> 有氧运动 --[包括]--> 快走 (可信度:0.95, 常见度:0.88)"
         */
        private String pathText;
        
        /**
         * 路径的详细推理说明 - 用于RAG提示词
         * 格式示例："糖尿病患者适合进行有氧运动，其中快走是一种常见且安全的运动方式"
         */
        private String reasonText;
    }
    
    /**
     * 路径节点 - 简化版本，仅包含必要信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PathNode {
        
        /**
         * 节点名称
         */
        private String name;
        
        /**
         * 节点类型（类名）
         */
        private String type;
        
        /**
         * 节点标签（用于前端显示，通常与name相同）
         */
        private String label;
    }
    
}

