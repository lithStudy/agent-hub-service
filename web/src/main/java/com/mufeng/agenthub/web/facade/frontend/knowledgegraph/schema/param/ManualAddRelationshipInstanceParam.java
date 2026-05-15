package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 手动添加关系实例参数
 *
 * @author System
 * @since 2025-10-11
 */
@Data
public class ManualAddRelationshipInstanceParam {
    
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
     * 关系属性（可选，不填写的属性将由模型生成）
     */
    private Map<String, String> properties;
    
    /**
     * 是否自动导入到Neo4j
     * @deprecated 该参数已废弃，手动添加的关系实例现在会先保存到待审核记录表，需要审核通过后才会导入到Neo4j
     */
    @Deprecated
    private Boolean autoImport = true;
    
    /**
     * 数据来源ID（可选）
     */
    private String dataSourceId;
}

