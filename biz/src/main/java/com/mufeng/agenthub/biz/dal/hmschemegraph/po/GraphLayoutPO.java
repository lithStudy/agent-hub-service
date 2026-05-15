package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 图谱布局PO - 存储图谱节点位置信息
 *
 * @author System
 * @since 2025-11-26
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphLayoutPO {
    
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
     * 布局数据（JSON格式，存储节点位置信息）
     * 格式: {"节点标签": {"x": 100, "y": 200}, ...}
     */
    private String layoutData;
    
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







