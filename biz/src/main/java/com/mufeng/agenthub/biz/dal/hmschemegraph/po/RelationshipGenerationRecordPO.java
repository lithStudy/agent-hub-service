package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 关系生成记录PO
 *
 * @author System
 * @since 2025-10-08
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipGenerationRecordPO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
     */
    private String id;
    
    /**
     * 批次号，格式：yyyyMMddHHmmss_startClass_endClass
     */
    private String batchNo;
    
    /**
     * 起始节点类名
     */
    private String startClass;
    
    /**
     * 起始节点实例名
     */
    private String startInstance;
    
    /**
     * 目标节点类名
     */
    private String endClass;
    
    /**
     * 目标节点实例名
     */
    private String endInstance;
    
    /**
     * 关系类型
     */
    private String relationshipType;
    
    /**
     * 关系属性（JSON格式）
     */
    private String properties;
    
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

