package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/**
 * 方案生成参数
 *
 * @author System
 * @since 2025-10-13
 */
@Data
public class SolutionGenerationParam {
    
    /**
     * 生成提示词
     */
    @NotBlank(message = "提示词不能为空")
    private String prompt;
    
    /**
     * 占位符变量
     */
    private Map<String, String> placeholderVars;
}

