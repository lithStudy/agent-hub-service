package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.Map;

/**
 * 实例数据模型
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class InstanceData {
    
    /**
     * 实例所属的类名（作为节点的label）
     */
    private String className;
    
    /**
     * 实例名称（节点的name属性）
     */
    private String name;

    /**
     * 对实例的解释
     */
    private String description;
    
    /**
     * 其他属性
     */
    private Map<String, Object> properties;
    
    /**
     * 向量数据（用于相似度计算）
     */
    private double[] embedding;
    
    /**
     * 数据来源ID
     */
    private String dataSourceId;
    
    /**
     * 构造函数
     */
    public InstanceData() {}
    
    public InstanceData(String className, String name) {
        this.className = className;
        this.name = name;
    }
}
