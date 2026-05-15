package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 联网搜索知识溯源依据参数
 *
 * @author System
 * @since 2025-11-28
 */
@Data
public class SearchProvenanceFromWebParam {
    
    /**
     * 实例类型：node-节点实例，relationship-关系实例
     */
    @NotBlank(message = "实例类型不能为空")
    private String instanceType;
    
    /**
     * 实例描述（用于搜索依据）
     */
    @NotBlank(message = "实例描述不能为空")
    private String instanceDesc;
}

