package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 知识路径模型
 *
 * @author System
 * @since 2025-09-29
 */
@Data
public class KnowledgePath {
    
    /**
     * 起始实例
     */
    private SimilarInstance startInstance;
    
    /**
     * 目标类名
     */
    private String targetClass;
    
    /**
     * 终点实例名称
     */
    private String endInstanceName;
    
    /**
     * 路径长度（关系数量）
     */
    private int pathLength;
    
    /**
     * 路径中的关系详情
     */
    private List<Map<String, Object>> relationshipDetails;
    
    /**
     * 路径中的节点详情
     */
    private List<Map<String, Object>> nodeDetails;
    
    /**
     * 路径得分（使用权重计算）
     */
    private double pathScore;
    
    /**
     * 格式化的路径字符串
     */
    private String pathString;
    
    /**
     * 路径reason拼接字符串
     */
    private String pathReasonString;
    
    /**
     * 构造函数
     */
    public KnowledgePath() {}
    
    public KnowledgePath(SimilarInstance startInstance, String targetClass) {
        this.startInstance = startInstance;
        this.targetClass = targetClass;
    }
}
