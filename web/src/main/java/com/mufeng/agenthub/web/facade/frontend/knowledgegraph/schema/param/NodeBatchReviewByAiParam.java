package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 单个节点实例AI审核参数
 * 支持两种模式：
 * 1. 有recordId：从审核记录表查询数据
 * 2. 无recordId：直接从图谱中查询数据（需要提供instanceName）
 *
 * @author System
 * @since 2025-11-25
 */
@Data
public class NodeBatchReviewByAiParam {
    
    /**
     * 记录ID（可选，如果没有则从图谱直接查询）
     */
    private String recordId;
    
    /**
     * 类名
     */
    @NotBlank(message = "类名不能为空")
    private String className;
    
    /**
     * 实例名称（从图谱查询时必填）
     */
    private String instanceName;
    
    /**
     * 额外的审核提示词（用户补充的审核标准或关注点）
     */
    private String additionalPrompt;
}

