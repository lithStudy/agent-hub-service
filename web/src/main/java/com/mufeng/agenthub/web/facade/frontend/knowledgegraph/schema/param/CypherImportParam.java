package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


/**
 * Cypher导入参数
 *
 * @author System
 * @since 2025-10-23
 */
@Data
public class CypherImportParam {
    
    /**
     * Cypher脚本内容
     * 支持多条Cypher命令，每条命令以分号(;)结尾
     */
    @NotBlank(message = "Cypher脚本内容不能为空")
    private String cypherContent;
    
    /**
     * 命名空间（可选）
     * 用于指定导入的数据所属的命名空间
     */
    private String namespace;
    
    /**
     * 是否验证脚本（可选，默认true）
     * 为true时，执行前会进行基本的Cypher语法检查
     */
    private Boolean validateScript = true;
}
