package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 手动添加实例参数
 *
 * @author System
 * @since 2025-10-09
 */
@Data
public class ManualAddInstanceParam {
    
    /**
     * 类名称（必填）
     */
    @NotBlank(message = "类名称不能为空")
    private String className;
    
    /**
     * 实例名称（必填）
     */
    @NotBlank(message = "实例名称不能为空")
    private String name;
    
    /**
     * 实例属性（可选，不填写的属性将由模型生成）
     */
    private Map<String, String> properties;
    
    /**
     * 是否自动导入到Neo4j
     * @deprecated 该参数已废弃，手动添加的实例现在会先保存到待审核记录表，需要审核通过后才会导入到Neo4j
     */
    @Deprecated
    private Boolean autoImport = true;
    
    /**
     * 数据来源ID（可选）
     */
    private String dataSourceId;
}

