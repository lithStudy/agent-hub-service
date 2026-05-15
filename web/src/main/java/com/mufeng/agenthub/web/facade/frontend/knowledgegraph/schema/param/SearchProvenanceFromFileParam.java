package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 从文件搜索知识溯源依据参数
 *
 * @author System
 * @since 2025-11-28
 */
@Data
public class SearchProvenanceFromFileParam {
    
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
    
    /**
     * 文件内容
     */
    @NotBlank(message = "文件内容不能为空")
    private String fileContent;
    
    /**
     * 文件名
     */
    private String fileName;
}

