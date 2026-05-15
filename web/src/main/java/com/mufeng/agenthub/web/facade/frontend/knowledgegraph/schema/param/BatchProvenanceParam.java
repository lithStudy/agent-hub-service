package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量知识溯源参数
 *
 * @author System
 * @since 2025-12-01
 */
@Data
public class BatchProvenanceParam {
    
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
     * 需要批量溯源的关系实例列表
     * 如果为空，则对该关系类型下所有实例进行溯源
     */
    private List<RelationshipInstanceRef> instances;
    
    /**
     * 是否跳过已有溯源的记录，默认true
     */
    private Boolean skipExisting = true;
    
    /**
     * 关系实例引用
     */
    @Data
    public static class RelationshipInstanceRef {
        /**
         * 起始实例名称
         */
        @NotBlank(message = "起始实例名称不能为空")
        private String startInstance;
        
        /**
         * 目标实例名称
         */
        @NotBlank(message = "目标实例名称不能为空")
        private String endInstance;
    }
}

