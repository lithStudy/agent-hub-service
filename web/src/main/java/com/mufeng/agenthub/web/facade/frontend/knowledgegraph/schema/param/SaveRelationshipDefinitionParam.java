package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 保存关系定义参数
 *
 * @author System
 * @since 2025-10-04
 */
@Data
public class SaveRelationshipDefinitionParam {
    
    /**
     * 起始类名
     */
    @NotBlank(message = "起始类名不能为空")
    private String startClass;
    
    /**
     * 目标类名
     */
    @NotBlank(message = "目标类名不能为空")
    private String endClass;
    
    /**
     * 关系类型
     */
    @NotBlank(message = "关系类型不能为空")
    private String relationshipType;
    
    /**
     * 关系描述
     */
    private String description;
    
    /**
     * 属性定义 Map<属性key, 属性显示名>
     */
    private Map<String, String> properties;
    
    /**
     * 是否更新模式（true=更新已存在的关系，false=新建关系）
     */
    private Boolean updateMode;
}

