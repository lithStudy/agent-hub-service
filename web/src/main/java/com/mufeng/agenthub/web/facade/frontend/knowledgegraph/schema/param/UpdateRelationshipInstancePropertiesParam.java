package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 更新关系实例属性参数
 *
 * @author System
 * @since 2025-01-27
 */
@Data
public class UpdateRelationshipInstancePropertiesParam {
    
    /**
     * 起始类名称（必填）
     */
    @NotBlank(message = "起始类名称不能为空")
    private String startClass;
    
    /**
     * 结束类名称（必填）
     */
    @NotBlank(message = "结束类名称不能为空")
    private String endClass;
    
    /**
     * 关系类型（必填）
     */
    @NotBlank(message = "关系类型不能为空")
    private String relationshipType;
    
    /**
     * 起始实例名称（必填）
     */
    @NotBlank(message = "起始实例名称不能为空")
    private String startInstanceName;
    
    /**
     * 结束实例名称（必填）
     */
    @NotBlank(message = "结束实例名称不能为空")
    private String endInstanceName;
    
    /**
     * 新的关系属性（必填）
     */
    private Map<String, String> properties;
}
