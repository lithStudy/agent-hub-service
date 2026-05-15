package com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage.model;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;


/**
 * Cypher导入结果VO
 *
 * @author System
 * @since 2025-10-23
 */
@Data
public class CypherImportResultModel {
    
    /**
     * 导入是否成功
     */
    private Boolean success;
    
    /**
     * 成功执行的Cypher语句数
     */
    private Integer successCount;
    
    /**
     * 失败的Cypher语句数
     */
    private Integer failureCount;
    
    /**
     * 总共处理的Cypher语句数
     */
    private Integer totalCount;
    
    /**
     * 错误信息列表
     * 每个元素包含失败的Cypher语句和错误详情
     */
    private List<CypherError> errors;
    
    /**
     * 执行统计信息
     * 包含节点数、关系数等统计数据
     */
    private Map<String, Object> statistics;
    
    /**
     * 导入开始时间
     */
    private LocalDateTime startTime;
    
    /**
     * 导入结束时间
     */
    private LocalDateTime endTime;
    
    /**
     * 导入耗时（毫秒）
     */
    private Long duration;
    
    /**
     * 命名空间
     */
    private String namespace;
    
    /**
     * Cypher错误详情
     */
    @Data
    public static class CypherError {
        /**
         * 失败的Cypher语句
         */
        private String statement;
        
        /**
         * 错误消息
         */
        private String errorMessage;
        
        /**
         * 语句在脚本中的位置（行号）
         */
        private Integer lineNumber;
        
        /**
         * 详细的错误堆栈
         */
        private String stackTrace;
    }
}
