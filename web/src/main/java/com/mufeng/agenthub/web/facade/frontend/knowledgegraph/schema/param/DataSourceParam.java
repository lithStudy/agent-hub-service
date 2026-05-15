package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 数据来源参数
 *
 * @author System
 * @since 2025-01-XX
 */
@Data
public class DataSourceParam {
    
    /**
     * 数据来源ID（更新时必填）
     */
    private String id;
    
    /**
     * 数据来源名称（必填）
     */
    @NotBlank(message = "数据来源名称不能为空")
    @Size(max = 200, message = "数据来源名称长度不能超过200字符")
    private String sourceName;
    
    /**
     * 数据来源类型（可选）
     */
    @Size(max = 50, message = "数据来源类型长度不能超过50字符")
    private String sourceType;
    
    /**
     * 概览（可选）
     */
    private String overview;
    
    /**
     * 内容（可选）
     */
    private String content;
    
    /**
     * 链接（可选）
     */
    @Size(max = 500, message = "链接长度不能超过500字符")
    private String url;
}

