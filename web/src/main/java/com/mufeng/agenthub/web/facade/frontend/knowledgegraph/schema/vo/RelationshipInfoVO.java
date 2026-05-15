package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.util.List;

/**
 * 关系信息VO
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class RelationshipInfoVO {
    
    /**
     * 起始类名
     */
    private String start;
    
    /**
     * 目标类名
     */
    private String end;
    
    /**
     * 关系类型列表
     */
    private List<RelationshipTypeVO> types;
}
