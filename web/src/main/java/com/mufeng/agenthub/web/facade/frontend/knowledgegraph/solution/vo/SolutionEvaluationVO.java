package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 方案评估VO
 *
 * @author System
 * @since 2025-10-13
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolutionEvaluationVO {
    
    /**
     * 主键ID
     */
    private String id;
    
    /**
     * 关联的生成记录ID
     */
    private String generationRecordId;
    
    /**
     * 评估提示词
     */
    private String evaluationPrompt;
    
    /**
     * 占位符变量
     */
    private Map<String, String> placeholderVars;
    
    /**
     * 评估结果
     */
    private String evaluationResult;
    
    /**
     * 方案评分总分
     */
    private BigDecimal score;
    
    /**
     * 使用的模型名称
     */
    private String modelName;
    
    /**
     * 评估耗时（毫秒）
     */
    private Long evaluationTime;
    
    /**
     * 状态：0-评估中，1-成功，2-失败
     */
    private Integer status;
    
    /**
     * 错误信息
     */
    private String errorMessage;
    
    /**
     * 批量标识
     */
    private String batchIdentifier;
    
    /**
     * 创建时间
     */
    private LocalDateTime gmtCreated;
    
    /**
     * 修改时间
     */
    private LocalDateTime gmtModified;
}

