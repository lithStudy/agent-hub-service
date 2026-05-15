package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

/**
 * 相似实例模型
 *
 * @author System
 * @since 2025-09-29
 */
@Data
public class SimilarInstance {
    
    /**
     * 实例名称
     */
    private String instanceName;
    
    /**
     * 实例描述
     */
    private String description;
    
    /**
     * 实例所属类名
     */
    private String className;
    
    /**
     * 相似度得分 (0.0 - 1.0)
     */
    private double similarityScore;
    
    /**
     * 来源实体（用于追溯）
     */
    private ExtractedEntity sourceEntity;
    
    /**
     * 原始类名（用于追溯）
     */
    private String originalClassName;
    
    /**
     * 是否为重新提取的实例
     */
    private boolean reextracted;
    
    /**
     * 构造函数
     */
    public SimilarInstance() {}
    
    public SimilarInstance(String instanceName, String className, double similarityScore) {
        this.instanceName = instanceName;
        this.className = className;
        this.similarityScore = similarityScore;
    }
}
