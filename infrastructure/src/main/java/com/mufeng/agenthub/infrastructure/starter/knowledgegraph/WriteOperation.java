package com.mufeng.agenthub.infrastructure.starter.knowledgegraph;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 写操作类
 * 用于批量写操作的参数封装
 *
 * @author System
 * @since 2025-09-28
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WriteOperation {
    
    /**
     * 操作查询语句
     */
    private String query;
    
    /**
     * 操作参数
     */
    private Map<String, Object> parameters;
    
    /**
     * 创建写操作（无参数）
     *
     * @param query 查询语句
     * @return 写操作对象
     */
    public static WriteOperation of(String query) {
        return new WriteOperation(query, Map.of());
    }
    
    /**
     * 创建写操作（带参数）
     *
     * @param query      查询语句
     * @param parameters 参数
     * @return 写操作对象
     */
    public static WriteOperation of(String query, Map<String, Object> parameters) {
        return new WriteOperation(query, parameters);
    }
}


