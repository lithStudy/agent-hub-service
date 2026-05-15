package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 数据来源PO
 *
 * @author System
 * @since 2025-01-XX
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataSourcePO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
     */
    private String id;
    
    /**
     * 数据来源名称
     */
    private String sourceName;
    
    /**
     * 数据来源类型（如：文献、指南、专家经验等）
     */
    private String sourceType;
    
    /**
     * 概览
     */
    private String overview;
    
    /**
     * 内容
     */
    private String content;
    
    /**
     * 链接
     */
    private String url;
    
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
     * 是否删除：0-未删除，1-已删除
     */
    private Integer isDeleted;
}

