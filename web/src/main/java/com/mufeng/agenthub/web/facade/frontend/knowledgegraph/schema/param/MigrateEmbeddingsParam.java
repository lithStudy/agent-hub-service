package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 迁移embedding向量参数
 *
 * @author System
 * @since 2025-10-10
 */
@Data
@Schema(description = "迁移embedding向量参数")
public class MigrateEmbeddingsParam {
    
    @Schema(description = "要迁移的类名，如果为空则迁移所有类的节点", example = "疾病")
    private String className;
}

