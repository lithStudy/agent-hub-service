package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 方案评估记录PO
 *
 * @author System
 * @since 2025-10-13
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolutionEvaluationRecordPO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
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
     * 占位符变量（JSON格式，不含固定占位符）
     */
    private String placeholderVars;
    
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
    
    /**
     * 删除时间
     */
    private LocalDateTime gmtDeleted;
    
    /**
     * 是否删除：0-未删除，1-已删除
     */
    private Integer isDeleted;
}

