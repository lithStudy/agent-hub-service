package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 方案生成VO
 *
 * @author System
 * @since 2025-10-13
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolutionGenerationVO {
    
    /**
     * 主键ID
     */
    private String id;
    
    /**
     * 生成提示词
     */
    private String prompt;
    
    /**
     * 占位符变量
     */
    private Map<String, String> placeholderVars;
    
    /**
     * 生成结果
     */
    private String generationResult;
    
    /**
     * 使用的模型名称
     */
    private String modelName;
    
    /**
     * 生成耗时（毫秒）
     */
    private Long generationTime;
    
    /**
     * 状态：0-生成中，1-成功，2-失败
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
    
    /**
     * 最高评估分数
     */
    private Double maxScore;
    
    /**
     * 平均评估分数
     */
    private Double avgScore;
    
    /**
     * 评估次数
     */
    private Integer evaluationCount;
}

