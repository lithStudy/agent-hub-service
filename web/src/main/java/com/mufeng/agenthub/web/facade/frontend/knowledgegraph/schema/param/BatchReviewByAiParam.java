package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 单个关系实例AI审核参数
 * 支持两种模式：
 * 1. 有recordId：从审核记录表查询数据
 * 2. 无recordId：直接从图谱中查询数据（需要提供startName和endName）
 *
 * @author System
 * @since 2025-11-24
 */
@Data
public class BatchReviewByAiParam {
    
    /**
     * 记录ID（可选，如果没有则从图谱直接查询）
     */
    private String recordId;
    
    /**
     * 起始类名
     */
    @NotBlank(message = "起始类名不能为空")
    private String startClass;
    
    /**
     * 目标类名
     */
    @NotBlank(message = "目标类名不能为空")
    private String endClass;
    
    /**
     * 关系类型
     */
    @NotBlank(message = "关系类型不能为空")
    private String relationshipType;
    
    /**
     * 起始节点名称（从图谱查询时必填）
     */
    private String startName;
    
    /**
     * 目标节点名称（从图谱查询时必填）
     */
    private String endName;
    
    /**
     * 额外的审核提示词（用户补充的审核标准或关注点）
     */
    private String additionalPrompt;
}

