package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 清理数据参数
 *
 * @author System
 * @since 2025-09-28
 */
@Data
@Schema(description = "清理数据参数")
public class CleanupParam {
    
    @NotNull(message = "清理类型不能为空")
    @Schema(description = "清理类型：all-清理所有数据，vectors-仅清理向量数据，indexes-仅清理索引", 
            example = "all", allowableValues = {"all", "vectors", "indexes"})
    private String cleanupType;
    
    @Schema(description = "是否清理向量索引", example = "true")
    private Boolean cleanVectorIndexes = true;
    
    @Schema(description = "是否清理向量数据", example = "true")
    private Boolean cleanVectorData = true;
    
    @Schema(description = "是否清理所有节点数据", example = "false")
    private Boolean cleanAllNodes = false;
    
    @Schema(description = "是否清理所有关系数据", example = "false")
    private Boolean cleanAllRelationships = false;
    
    @Schema(description = "指定要清理的类名（可选）", example = "疾病")
    private String className;
    
    @Schema(description = "是否强制清理（忽略安全检查）", example = "false")
    private Boolean forceCleanup = false;
}
