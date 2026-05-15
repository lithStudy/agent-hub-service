package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 迁移关系权重参数
 *
 * @author System
 * @since 2025-11-28
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrateWeightParam {
    
    /**
     * 命名空间名称（必填）
     */
    private String namespaceName;
    
    /**
     * 是否强制覆盖已存在的weight（默认false，不覆盖）
     */
    @Builder.Default
    private Boolean forceOverwrite = false;
    
    /**
     * 指定要迁移的关系类型（可选，为空则迁移所有）
     */
    private String relationshipType;
    
    /**
     * 指定起始类（可选）
     */
    private String startClass;
    
    /**
     * 指定目标类（可选）
     */
    private String endClass;
}

