package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Builder;
import lombok.Data;

/**
 * 命名空间迁移摘要
 *
 * @author System
 * @since 2025-10-20
 */
@Data
@Builder
public class MigrationSummary {
    
    /**
     * 迁移的标签总数
     */
    private int totalLabels;
    
    /**
     * 更新的节点总数
     */
    private int totalNodesUpdated;
    
    /**
     * 迁移耗时（毫秒）
     */
    private long durationMs;
    
    /**
     * 结果消息
     */
    private String message;
}

