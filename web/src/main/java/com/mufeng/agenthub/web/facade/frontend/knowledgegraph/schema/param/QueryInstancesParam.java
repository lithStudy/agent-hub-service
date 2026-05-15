package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 查询指定类的实例参数
 *
 * @author System
 * @since 2025-10-05
 */
@Data
public class QueryInstancesParam {
    
    /**
     * 类名
     */
    @NotBlank(message = "类名不能为空")
    private String className;
}


