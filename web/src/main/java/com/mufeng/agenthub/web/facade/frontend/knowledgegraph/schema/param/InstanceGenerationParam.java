package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import javax.validation.constraints.Min;

/**
 * 实例生成参数
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class InstanceGenerationParam {
    
    /**
     * 类名称
     */
    @NotBlank(message = "类名称不能为空")
    private String className;
    
    /**
     * 目标生成数量
     */
    private Integer targetCount = 10;
    
    /**
     * 是否增量生成
     */
    private Boolean incremental = true;
    
    /**
     * 是否自动导入
     */
    private Boolean autoImport = false;
    
    /**
     * 数据来源ID（可选）
     */
    private String dataSourceId;
}
