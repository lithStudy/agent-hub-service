package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 知识溯源记录VO
 *
 * @author System
 * @since 2025-11-28
 */
@Data
public class ProvenanceRecordVO {
    
    /**
     * 映射ID
     */
    private String mappingId;
    
    /**
     * 依据摘要
     */
    private String evidenceSummary;
    
    /**
     * 依据原文内容
     */
    private String evidenceContent;
    
    /**
     * 搜索类型：file_upload-文件上传，web_search-联网搜索
     */
    private String searchType;
    
    /**
     * 相关度评分（1-10）
     */
    private BigDecimal relevanceScore;
    
    /**
     * 创建时间
     */
    private LocalDateTime gmtCreated;
    
    /**
     * 来源ID
     */
    private String sourceId;
    
    /**
     * 来源名称
     */
    private String sourceName;
    
    /**
     * 来源类型
     */
    private String sourceType;
    
    /**
     * 来源URL
     */
    private String sourceUrl;
}

