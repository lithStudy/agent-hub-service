package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

/**
 * 数据来源VO
 *
 * @author System
 * @since 2025-01-XX
 */
@Data
public class DataSourceVO {
    
    /**
     * 数据来源ID
     */
    private String id;
    
    /**
     * 数据来源名称
     */
    private String sourceName;
    
    /**
     * 数据来源类型
     */
    private String sourceType;
    
    /**
     * 概览
     */
    private String overview;
    
    /**
     * 内容
     */
    private String content;
    
    /**
     * 链接
     */
    private String url;
}

