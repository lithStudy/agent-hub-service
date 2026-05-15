package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 命名空间PO
 *
 * @author System
 * @since 2025-10-20
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NamespacePO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
     */
    private String id;
    
    /**
     * 命名空间名称（唯一）
     */
    private String namespaceName;
    
    /**
     * 命名空间描述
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
    
    /**
     * 是否已删除：0未删除，1已删除
     */
    private Integer isDeleted;
}
