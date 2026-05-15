package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 删除实例参数
 *
 * @author System
 * @since 2025-01-03
 */
@Data
@Schema(description = "删除实例参数")
public class DeleteInstanceParam {
    
    @NotBlank(message = "类名不能为空")
    @Schema(description = "实例所属的类名", example = "疾病")
    private String className;
    
    @NotBlank(message = "实例名称不能为空")
    @Schema(description = "要删除的实例名称", example = "糖尿病")
    private String instanceName;
    
    @NotNull(message = "是否级联删除不能为空")
    @Schema(description = "是否级联删除相关关系实例", example = "true")
    private Boolean cascadeDelete = true;
}
