package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 实例信息VO - 优化版本，只包含必要字段以提升性能
 *
 * @author System
 * @since 2025-10-01
 */
@Data
public class InstanceVO {
    
    /**
     * 实例名称
     */
    private String name;
    
    /**
     * 实例描述
     */
    private String description;
    
    /**
     * 类名
     */
    private String className;
    
    /**
     * 数据来源ID
     */
    private String dataSourceId;
    
    /**
     * 审核状态：0-待审核，1-已通过，2-已拒绝，null-已导入（无需审核）
     */
    private Integer reviewStatus;
    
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
     * 记录ID（用于审核操作）
     */
    private String recordId;
}


