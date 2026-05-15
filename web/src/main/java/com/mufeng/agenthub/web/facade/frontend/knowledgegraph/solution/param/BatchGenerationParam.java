package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param;

import lombok.Data;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

/**
 * 批量生成和评估参数
 *
 * @author System
 * @since 2025-10-13
 */
@Data
public class BatchGenerationParam {
    
    /**
     * 生成提示词
     */
    @NotBlank(message = "生成提示词不能为空")
    private String prompt;
    
    /**
     * 占位符变量
     */
    private Map<String, String> placeholderVars;
    
    /**
     * 评估提示词
     */
    @NotBlank(message = "评估提示词不能为空")
    private String evaluationPrompt;
    
    /**
     * 评估占位符变量
     */
    private Map<String, String> evaluationPlaceholderVars;
    
    /**
     * 生成和评估的轮次
     */
    @NotNull(message = "轮次不能为空")
    @Min(value = 1, message = "轮次至少为1")
    private Integer rounds;
    
    /**
     * 批量标识
     */
    private String batchIdentifier;
}

