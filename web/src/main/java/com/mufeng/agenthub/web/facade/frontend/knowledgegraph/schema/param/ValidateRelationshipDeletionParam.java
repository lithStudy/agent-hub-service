package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 校验删除关系参数
 *
 * @author System
 * @since 2025-10-05
 */
@Data
public class ValidateRelationshipDeletionParam {
    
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
}


