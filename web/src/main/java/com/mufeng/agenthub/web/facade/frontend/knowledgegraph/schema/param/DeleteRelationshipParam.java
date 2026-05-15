package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 删除关系参数
 *
 * @author System
 * @since 2025-01-03
 */
@Data
@Schema(description = "删除关系参数")
public class DeleteRelationshipParam {
    
    @NotBlank(message = "起始类名不能为空")
    @Schema(description = "起始类名", example = "疾病")
    private String startClass;
    
    @NotBlank(message = "目标类名不能为空")
    @Schema(description = "目标类名", example = "症状")
    private String endClass;
    
    @NotBlank(message = "关系类型不能为空")
    @Schema(description = "关系类型", example = "引起")
    private String relationshipType;
    
    @NotNull(message = "是否级联删除不能为空")
    @Schema(description = "是否级联删除相关实例关系", example = "false")
    private Boolean cascadeDelete = false;
}
