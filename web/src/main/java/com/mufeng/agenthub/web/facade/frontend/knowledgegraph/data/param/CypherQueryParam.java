package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.param;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Cypher查询参数
 *
 * @author System
 * @since 2025-01-XX
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CypherQueryParam {
    
    /**
     * Cypher查询语句
     */
    @NotBlank(message = "Cypher语句不能为空")
//    @Size(min = 1, max = 10000, message = "Cypher语句长度必须在1-10000字符之间")
    private String cypher;
    
    /**
     * 查询参数（可选）
     */
    private Map<String, Object> parameters;
}

