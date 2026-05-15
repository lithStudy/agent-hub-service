package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * MySQL脚本导入结果VO
 *
 * @author System
 * @since 2025-01-21
 */
@Data
public class MySqlImportResultVO {
    
    /**
     * 导入是否成功
     */
    private Boolean success;
    
    /**
     * 成功执行的SQL语句数
     */
    private Integer successCount;
    
    /**
     * 失败的SQL语句数
     */
    private Integer failureCount;
    
    /**
     * 总共处理的SQL语句数
     */
    private Integer totalCount;
    
    /**
     * 错误信息列表
     * 每个元素包含失败的SQL语句和错误详情
     */
    private List<SqlError> errors;
    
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
     * SQL执行错误信息
     */
    @Data
    public static class SqlError {
        /**
         * 错误语句的索引（从1开始）
         */
        private Integer index;
        
        /**
         * 失败的SQL语句
         */
        private String sql;
        
        /**
         * 错误信息
         */
        private String errorMessage;
    }
}

