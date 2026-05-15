package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 类定义PO
 *
 * @author System
 * @since 2025-10-04
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassDefinitionPO {
    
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
     * 类名（如"年龄"、"疾病"）
     */
    private String className;
    
    /**
     * 类描述
     */
    private String description;
    
    /**
     * 是否是范围值类
     */
    private Boolean isScope;
    
    /**
     * 特殊提示词（可选）
     */
    private String specialPrompt;
    
    /**
     * 节点颜色（十六进制格式，如 #0074D9）
     */
    private String color;
    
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

