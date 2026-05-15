package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 迁移结果VO
 *
 * @author System
 * @since 2025-11-28
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrationResultVO {
    
    /**
     * 迁移是否成功
     */
    private Boolean success;
    
    /**
     * 处理的关系总数
     */
    private Integer totalCount;
    
    /**
     * 成功迁移的数量
     */
    private Integer migratedCount;
    
    /**
     * 跳过的数量（已存在weight且不强制覆盖）
     */
    private Integer skippedCount;
    
    /**
     * 失败的数量
     */
    private Integer failedCount;
    
    /**
     * 迁移消息
     */
    private String message;
}

