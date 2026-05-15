package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 获取图谱布局参数
 *
 * @author System
 * @since 2025-11-26
 */
@Data
@Schema(description = "获取图谱布局参数")
public class GetGraphLayoutParam {
    
    @NotBlank(message = "命名空间名称不能为空")
    @Schema(description = "命名空间名称", required = true, example = "default")
    private String namespaceName;
}








