package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 关系定义类 - 用于表示知识图谱中的关系定义
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class SchemaRelationshipDefinition {
    
    /**
     * 起始节点类名
     */
    private String start;
    
    /**
     * 目标节点类名
     */
    private String end;
    
    /**
     * 关系定义列表
     */
    private List<RelationInfo> rel;
    
    /**
     * 关系信息
     */
    @Data
    public static class RelationInfo {
        /**
         * 关系类型
         */
        private String type;
        
        /**
         * 关系描述
         */
        private String description;
        
        /**
         * 关系属性
         */
        private Map<String, String> prop;
    }
}
