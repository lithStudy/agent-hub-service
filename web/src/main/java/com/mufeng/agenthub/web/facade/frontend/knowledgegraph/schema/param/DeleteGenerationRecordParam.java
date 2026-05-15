package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 删除生成记录参数
 *
 * @author System
 * @since 2025-01-03
 */
@Data
@Schema(description = "删除生成记录参数")
public class DeleteGenerationRecordParam {
    
    @NotBlank(message = "记录ID不能为空")
    @Schema(description = "生成记录ID", example = "01HQXYZ123")
    private String recordId;
    
    @NotNull(message = "记录类型不能为空")
    @Schema(description = "记录类型：node-节点实例，relationship-关系实例", example = "relationship")
    private String recordType;
    
    @Schema(description = "是否同时删除已导入图谱的数据（如果审核通过了的话）", example = "true")
    private Boolean deleteFromGraph = true;
    
    // 以下字段用于删除已导入图谱的数据，只有当deleteFromGraph=true且记录已审核通过时使用
    
    @Schema(description = "类名（节点实例需要）")
    private String className;
    
    @Schema(description = "实例名称（节点实例需要）")
    private String instanceName;
    
    @Schema(description = "起始类名（关系实例需要）")
    private String startClass;
    
    @Schema(description = "目标类名（关系实例需要）")
    private String endClass;
    
    @Schema(description = "关系类型（关系实例需要）")
    private String relationshipType;
    
    @Schema(description = "起始实例名称（关系实例需要）")
    private String startInstanceName;
    
    @Schema(description = "目标实例名称（关系实例需要）")
    private String endInstanceName;
}

