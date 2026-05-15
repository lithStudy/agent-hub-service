package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 删除节点参数
 *
 * @author System
 * @since 2025-01-03
 */
@Data
@Schema(description = "删除节点参数")
public class DeleteNodeParam {
    
    @NotBlank(message = "类名不能为空")
    @Schema(description = "要删除的类名", example = "疾病")
    private String className;
    
    @NotNull(message = "是否级联删除不能为空")
    @Schema(description = "是否级联删除相关实例和关系", example = "false")
    private Boolean cascadeDelete = false;
}
