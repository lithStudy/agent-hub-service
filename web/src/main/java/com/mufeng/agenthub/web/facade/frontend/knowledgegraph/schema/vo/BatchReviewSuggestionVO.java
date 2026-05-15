package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 批量审核建议VO
 *
 * @author System
 * @since 2025-11-24
 */
@Data
public class BatchReviewSuggestionVO {
    
    /**
     * 记录ID
     */
    private String recordId;
    
    /**
     * 起始实例名称
     */
    private String startName;
    
    /**
     * 目标实例名称
     */
    private String endName;
    
    /**
     * 关系属性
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
    
    /**
     * 是否已有知识溯源记录
     */
    private Boolean hasProvenance;
    
    /**
     * 知识溯源记录数量
     */
    private Integer provenanceCount;
    
    /**
     * 联网搜索找到的知识溯源结果
     */
    private List<ProvenanceSearchResultVO> provenanceResults;
    
    /**
     * 自动关联的知识溯源记录ID列表
     */
    private List<String> autoLinkedProvenanceIds;
    
    /**
     * 是否因为缺少知识溯源而被拒绝
     */
    private Boolean rejectedDueToNoProvenance;
}

