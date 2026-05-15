package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 类属性定义PO
 *
 * @author System
 * @since 2025-10-04
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassPropertyDefinitionPO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
     */
    private String id;
    
    /**
     * 所属类ID
     */
    private String classId;
    
    /**
     * 属性键（如"precautions"）
     */
    private String propertyKey;
    
    /**
     * 属性显示名称（如"注意事项"）
     */
    private String propertyDisplay;
    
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

