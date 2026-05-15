package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 关系定义PO
 *
 * @author System
 * @since 2025-10-04
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipDefinitionPO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
     */
    private String id;
    
    /**
     * 命名空间ID
     */
    private String namespaceId;
    
    /**
     * 起始类ID
     */
    private String startClassId;
    
    /**
     * 结束类ID
     */
    private String endClassId;
    
    /**
     * 关系标签（如"表征风险"、"并发症"）
     */
    private String relationshipLabel;
    
    /**
     * 关系描述
     */
    private String description;
    
    /**
     * 创建时间
     */
    private LocalDateTime gmtCreated;
    
    /**
     * 修改时间
     */
    private LocalDateTime gmtModified;
    
    /**
     * 逻辑删除时间
     */
    private LocalDateTime gmtDeleted;
}

