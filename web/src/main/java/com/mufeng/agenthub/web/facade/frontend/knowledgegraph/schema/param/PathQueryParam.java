package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 知识链路查询参数
 *
 * @author System
 * @since 2025-09-29
 */
@Data
public class PathQueryParam {
    
    /**
     * 用户查询内容
     */
    @NotBlank(message = "查询内容不能为空")
    @Size(min = 2, max = 1000, message = "查询内容长度必须在2-1000字符之间")
    private String userQuery;
    
    /**
     * 最大返回路径数量（可选，默认20）
     */
    private Integer maxPaths = 20;
    
    /**
     * 最小相似度阈值（可选，默认0.7）
     */
    private Double minSimilarity = 0.7;
    
    /**
     * 是否包含详细信息（可选，默认true）
     */
    private Boolean includeDetails = true;
}
