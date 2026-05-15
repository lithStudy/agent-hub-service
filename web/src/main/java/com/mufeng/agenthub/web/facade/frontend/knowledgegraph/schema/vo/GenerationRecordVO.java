package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 生成记录VO（实例或关系）
 *
 * @author System
 * @since 2025-10-08
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerationRecordVO {
    
    /**
     * 记录ID
     */
    private String id;
    
    /**
     * 批次号
     */
    private String batchNo;
    
    /**
     * 记录类型：instance-实例，relationship-关系
     */
    private String recordType;
    
    // ===== 实例记录字段 =====
    /**
     * 类名
     */
    private String className;
    
    /**
     * 实例名称
     */
    private String instanceName;
    
    /**
     * 描述
     */
    private String description;
    
    // ===== 关系记录字段 =====
    /**
     * 起始类
     */
    private String startClass;
    
    /**
     * 起始实例
     */
    private String startInstance;
    
    /**
     * 结束类
     */
    private String endClass;
    
    /**
     * 结束实例
     */
    private String endInstance;
    
    /**
     * 关系类型
     */
    private String relationshipType;
    
    // ===== 通用字段 =====
    /**
     * 属性（JSON格式）
     */
    private Map<String, Object> properties;
    
    /**
     * 审核状态：0-待审核，1-已通过，2-已拒绝
     */
    private Integer reviewStatus;
    
    /**
     * 审核状态文本
     */
    private String reviewStatusText;
    
    /**
     * 审核意见
     */
    private String reviewComment;
    
    /**
     * 审核人
     */
    private String reviewer;
    
    /**
     * 审核时间
     */
    private LocalDateTime reviewTime;
    
    /**
     * 是否已导入
     */
    private Boolean imported;
    
    /**
     * 导入时间
     */
    private LocalDateTime importTime;
    
    /**
     * 创建时间
     */
    private LocalDateTime gmtCreated;
}

