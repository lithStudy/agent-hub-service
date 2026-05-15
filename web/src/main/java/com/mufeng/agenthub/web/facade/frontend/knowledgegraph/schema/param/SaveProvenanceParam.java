package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 保存知识溯源记录参数
 *
 * @author System
 * @since 2025-11-28
 */
@Data
public class SaveProvenanceParam {
    
    /**
     * 实例类型：node-节点实例，relationship-关系实例
     */
    @NotBlank(message = "实例类型不能为空")
    private String instanceType;
    
    // ====== 节点实例标识（当instanceType为node时使用）======
    
    /**
     * 类名（节点实例必填）
     */
    private String className;
    
    /**
     * 实例名称（节点实例必填）
     */
    private String instanceName;
    
    // ====== 关系实例标识（当instanceType为relationship时使用）======
    
    /**
     * 起始类名（关系实例必填）
     */
    private String startClass;
    
    /**
     * 目标类名（关系实例必填）
     */
    private String endClass;
    
    /**
     * 关系类型（关系实例必填）
     */
    private String relationshipType;
    
    /**
     * 起始实例名称（关系实例必填）
     */
    private String startInstance;
    
    /**
     * 目标实例名称（关系实例必填）
     */
    private String endInstance;
    
    // ====== 溯源信息 ======
    
    /**
     * 依据原文内容
     */
    @NotBlank(message = "依据内容不能为空")
    private String content;
    
    /**
     * 依据摘要
     */
    private String summary;
    
    /**
     * 搜索类型：file_upload-文件上传，web_search-联网搜索
     */
    @NotBlank(message = "搜索类型不能为空")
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

