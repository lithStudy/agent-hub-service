package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

/**
 * 提取的实体模型
 *
 * @author System
 * @since 2025-09-29
 */
@Data
public class ExtractedEntity {
    
    /**
     * 实体名称
     */
    private String entityName;
    
    /**
     * 实体对应的Schema类名
     */
    private String className;
    
    /**
     * 置信度 (0.0 - 1.0)
     */
    private double confidence;
    
    /**
     * 提取原因/理由
     */
    private String reason;
    
    /**
     * 构造函数
     */
    public ExtractedEntity() {}
    
    public ExtractedEntity(String entityName, String className, double confidence) {
        this.entityName = entityName;
        this.className = className;
        this.confidence = confidence;
    }
}
