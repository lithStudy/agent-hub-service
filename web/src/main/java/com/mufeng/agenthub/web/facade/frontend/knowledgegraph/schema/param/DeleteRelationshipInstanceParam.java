package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 删除关系实例参数
 *
 * @author System
 * @since 2025-01-03
 */
@Data
@Schema(description = "删除关系实例参数")
public class DeleteRelationshipInstanceParam {
    
    @NotBlank(message = "起始类名不能为空")
    @Schema(description = "起始类名", example = "疾病")
    private String startClass;
    
    @NotBlank(message = "目标类名不能为空")
    @Schema(description = "目标类名", example = "症状")
    private String endClass;
    
    @NotBlank(message = "关系类型不能为空")
    @Schema(description = "关系类型", example = "引起")
    private String relationshipType;
    
    @NotBlank(message = "起始实例名称不能为空")
    @Schema(description = "起始实例名称", example = "糖尿病")
    private String startInstanceName;
    
    @NotBlank(message = "目标实例名称不能为空")
    @Schema(description = "目标实例名称", example = "多饮")
    private String endInstanceName;
}
