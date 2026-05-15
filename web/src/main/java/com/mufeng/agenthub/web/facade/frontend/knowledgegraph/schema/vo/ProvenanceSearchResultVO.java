package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 知识溯源搜索结果VO
 *
 * @author System
 * @since 2025-11-28
 */
@Data
public class ProvenanceSearchResultVO {
    
    /**
     * 依据原文内容
     */
    private String content;
    
    /**
     * 依据摘要
     */
    private String summary;
    
    /**
     * 搜索类型：file_upload-文件上传，web_search-联网搜索
     */
    private String searchType;
    
    /**
     * 相关度评分（1-10）
     */
    private BigDecimal relevanceScore;
    
    /**
     * 来源名称
     */
    private String sourceName;
    
    /**
     * 来源URL
     */
    private String sourceUrl;
}

