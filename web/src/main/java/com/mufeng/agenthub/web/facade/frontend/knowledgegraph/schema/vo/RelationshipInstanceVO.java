package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 关系实例对VO - 优化版本，只包含必要字段以提升性能
 *
 * @author System
 * @since 2025-10-01
 */
@Data
public class RelationshipInstanceVO {
    
    /**
     * 起始节点名称
     */
    private String startName;
    
    /**
     * 目标节点名称
     */
    private String endName;
    
    /**
     * 关系类型
     */
    private String relationshipType;
    
    /**
     * 关系属性
     */
    private Map<String, Object> properties;
    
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
     * 是否已导入：0-未导入，1-已导入
     */
    private Integer imported;
    
    /**
     * 记录ID（用于审核操作）
     */
    private String recordId;
    
    /**
     * 数据来源ID
     */
    private String dataSourceId;
    
    /**
     * 是否已关联知识来源
     */
    private Boolean hasProvenance;
    
    /**
     * 关联知识来源数量
     */
    private Integer provenanceCount;
}


