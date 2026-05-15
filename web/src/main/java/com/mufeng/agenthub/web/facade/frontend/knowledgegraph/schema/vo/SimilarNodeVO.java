package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 相似节点VO
 *
 * @author System
 * @since 2025-10-10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimilarNodeVO {
    
    /**
     * 节点名称
     */
    private String name;
    
    /**
     * 节点描述
     */
    private String description;
    
    /**
     * 类名
     */
    private String className;
    
    /**
     * 相似度分数（0-1之间）
     */
    private Double score;
}

