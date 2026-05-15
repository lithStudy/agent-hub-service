package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import javax.validation.constraints.Min;
import java.util.List;

/**
 * 关系生成参数
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class RelationshipGenerationParam {
    
    /**
     * 起始类名称
     */
    @NotBlank(message = "起始类名称不能为空")
    private String startClass;
    
    /**
     * 目标类名称
     */
    @NotBlank(message = "目标类名称不能为空")
    private String endClass;

    /**
     * 是否增量生成
     */
    private Boolean incremental = true;
    
    /**
     * 是否自动导入
     */
    private Boolean autoImport = false;
    
    /**
     * 每个主体最多关联的客体数量
     * 用于控制上下文长度
     */
    @Min(value = 1, message = "每主体客体数至少为1")
    private Integer maxObjectsPerSubject = 100;
    
    /**
     * 指定要处理的主体实例列表（可选）
     * 如果不提供，则处理startClass的所有实例
     * 如果提供，则只处理列表中的主体实例
     */
    private List<String> subjectInstances;
    
    /**
     * 关系类型（可选）
     * 如果提供，则只为该关系类型生成实例
     * 如果不提供，则为所有预定义的关系类型生成实例
     */
    private String relationshipType;
    
    /**
     * 数据来源ID（可选）
     */
    private String dataSourceId;
}
