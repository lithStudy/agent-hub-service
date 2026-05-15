package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

/**
 * 方案评估参数
 *
 * @author System
 * @since 2025-10-13
 */
@Data
public class SolutionEvaluationParam {
    
    /**
     * 生成记录ID
     */
    @NotNull(message = "生成记录ID不能为空")
    private String generationRecordId;
    
    /**
     * 评估提示词
     */
    @NotBlank(message = "评估提示词不能为空")
    private String evaluationPrompt;
    
    /**
     * 占位符变量（不含固定占位符）
     */
    private Map<String, String> placeholderVars;
}

