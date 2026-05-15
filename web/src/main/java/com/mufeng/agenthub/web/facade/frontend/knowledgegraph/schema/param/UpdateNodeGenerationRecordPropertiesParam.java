package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 更新节点生成记录属性参数（用于审核时修改属性）
 *
 * @author System
 * @since 2025-11-25
 */
@Data
public class UpdateNodeGenerationRecordPropertiesParam {
    
    /**
     * 记录ID
     */
    @NotBlank(message = "记录ID不能为空")
    private String recordId;
    
    /**
     * 新的属性
     */
    @NotNull(message = "属性不能为空")
    private Map<String, Object> properties;
}

