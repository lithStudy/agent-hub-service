package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 删除知识溯源记录参数
 *
 * @author System
 * @since 2025-11-28
 */
@Data
public class DeleteProvenanceParam {
    
    /**
     * 溯源记录映射ID
     */
    @NotBlank(message = "映射ID不能为空")
    private String mappingId;
}

