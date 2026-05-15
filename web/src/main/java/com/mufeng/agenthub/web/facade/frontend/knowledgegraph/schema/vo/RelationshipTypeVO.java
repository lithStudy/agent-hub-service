package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.util.Map;

/**
 * 关系类型VO
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class RelationshipTypeVO {
    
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
    private Map<String, String> properties;
}
