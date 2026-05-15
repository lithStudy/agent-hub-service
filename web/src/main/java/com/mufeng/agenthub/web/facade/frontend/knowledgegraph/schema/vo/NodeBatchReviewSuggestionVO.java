package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.util.Map;

/**
 * 节点批量审核建议VO
 *
 * @author System
 * @since 2025-11-25
 */
@Data
public class NodeBatchReviewSuggestionVO {
    
    /**
     * 记录ID
     */
    private String recordId;
    
    /**
     * 实例名称
     */
    private String instanceName;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 实例属性
     */
    private Map<String, Object> properties;
    
    /**
     * AI建议的审核状态：0-待审核，1-通过，2-拒绝
     */
    private Integer suggestedStatus;
    
    /**
     * AI建议的审核意见
     */
    private String suggestedComment;
    
    /**
     * AI审核的理由（为什么通过或拒绝）
     */
    private String reviewReason;
}

