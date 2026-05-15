package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 保存类定义参数
 *
 * @author System
 * @since 2025-10-04
 */
@Data
public class SaveClassDefinitionParam {
    
    /**
     * 类名称
     */
    @NotBlank(message = "类名不能为空")
    private String className;
    
    /**
     * 类描述
     */
    private String description;
    
    /**
     * 特殊提示词
     */
    private String specialPrompt;
    
    /**
     * 是否为范围值类
     */
    private Boolean isScope;
    
    /**
     * 节点颜色（十六进制格式，如 #0074D9）
     */
    private String color;
    
    /**
     * 属性定义 Map<属性key, 属性显示名>
     */
    private Map<String, String> properties;
    
    /**
     * 是否更新模式（true=更新已存在的类，false=新建类）
     */
    private Boolean updateMode;
}

