package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 更新节点实例属性参数
 *
 * @author System
 * @since 2025-11-25
 */
@Data
public class UpdateNodeInstancePropertiesParam {
    
    /**
     * 类名
     */
    @NotBlank(message = "类名不能为空")
    private String className;
    
    /**
     * 实例名称
     */
    @NotBlank(message = "实例名称不能为空")
    private String instanceName;
    
    /**
     * 新的属性
     */
    @NotNull(message = "属性不能为空")
    private Map<String, Object> properties;
}

