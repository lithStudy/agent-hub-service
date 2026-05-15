package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 校验删除节点参数
 *
 * @author System
 * @since 2025-10-05
 */
@Data
public class ValidateNodeDeletionParam {
    
    /**
     * 类名
     */
    @NotBlank(message = "类名不能为空")
    private String className;
}


