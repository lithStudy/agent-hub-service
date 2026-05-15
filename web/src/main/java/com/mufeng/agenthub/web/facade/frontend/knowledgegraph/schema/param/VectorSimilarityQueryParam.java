package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 向量相似度查询参数
 *
 * @author System
 * @since 2025-10-10
 */
@Data
public class VectorSimilarityQueryParam {
    
    /**
     * 查询文本
     */
    @NotBlank(message = "查询文本不能为空")
    private String queryText;
    
    /**
     * 类名（可选，如果不指定则在所有类中查询）
     */
    private String className;
    
    /**
     * 返回的最大结果数量（默认10）
     */
    private Integer topK = 10;
    
    /**
     * 相似度阈值（默认0.8）
     */
    private Double threshold = 0.8;
}

