package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import javax.validation.constraints.Min;
import java.util.List;

/**
 * 实例生成参数
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class BatchInstanceGenerationParam {
    
    /**
     * 类名称
     */
    @NotEmpty(message = "类名称不能为空")
    private List<String> classNames;
    
    /**
     * 目标生成数量 为空表示模型自由发挥
     */
    private Integer targetCount;
    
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
