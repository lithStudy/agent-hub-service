package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


/**
 * 导入参数
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class ImportParam {
    
    /**
     * 文件名
     */
    @NotBlank(message = "文件名不能为空")
    private String fileName;
}
