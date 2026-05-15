package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.Map;

/**
 * 关系数据模型
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class RelationshipData {
    
    /**
     * 起始节点类名
     */
    private String startClass;
    
    /**
     * 起始节点实例名
     */
    private String startInstance;
    
    /**
     * 目标节点类名
     */
    private String endClass;
    
    /**
     * 目标节点实例名
     */
    private String endInstance;
    
    /**
     * 关系类型
     */
    private String relationshipType;
    
    /**
     * 关系属性
     */
    private Map<String, Object> properties;
    
    /**
     * 数据来源ID
     */
    private String dataSourceId;
    
    /**
     * 构造函数
     */
    public RelationshipData() {}
    
    public RelationshipData(String startClass, String startInstance, 
                           String endClass, String endInstance,
                           String relationshipType) {
        this.startClass = startClass;
        this.startInstance = startInstance;
        this.endClass = endClass;
        this.endInstance = endInstance;
        this.relationshipType = relationshipType;
    }
}
