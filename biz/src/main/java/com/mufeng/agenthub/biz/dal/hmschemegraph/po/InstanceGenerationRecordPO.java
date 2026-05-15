package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 实例生成记录PO
 *
 * @author System
 * @since 2025-10-08
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstanceGenerationRecordPO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
     */
    private String id;
    
    /**
     * 批次号，格式：yyyyMMddHHmmss_className
     */
    private String batchNo;
    
    /**
     * 类名
     */
    private String className;
    
    /**
     * 实例名称
     */
    private String instanceName;
    
    /**
     * 实例描述
     */
    private String description;
    
    /**
     * 其他属性（JSON格式）
     */
    private String properties;
    
    /**
     * 向量数据（JSON数组格式）
     */
    private String embedding;
    
    /**
     * 审核状态：0-待审核，1-已通过，2-已拒绝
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
     * 是否已导入：0-未导入，1-已导入
     */
    private Integer imported;
    
    /**
     * 导入时间
     */
    private LocalDateTime importTime;
    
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
    
    /**
     * 数据来源ID
     */
    private String dataSourceId;
}

