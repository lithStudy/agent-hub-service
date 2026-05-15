package com.mufeng.agenthub.biz.service.hmschemegraph;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * MySQL脚本导入服务
 * 用于执行SQL INSERT语句进行数据初始化
 *
 * @author System
 * @since 2025-01-21
 */
@Slf4j
@Service
public class MySqlScriptImportService {

    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * SQL语句结果
     */
    public static class SqlExecutionResult {
        private Boolean success;
        private Integer successCount;
        private Integer failureCount;
        private Integer totalCount;
        private List<SqlError> errors;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Long duration;

        public Boolean getSuccess() {
            return success;
        }

        public void setSuccess(Boolean success) {
            this.success = success;
        }

        public Integer getSuccessCount() {
            return successCount;
        }

        public void setSuccessCount(Integer successCount) {
            this.successCount = successCount;
        }

        public Integer getFailureCount() {
            return failureCount;
        }

        public void setFailureCount(Integer failureCount) {
            this.failureCount = failureCount;
        }

        public Integer getTotalCount() {
            return totalCount;
        }

        public void setTotalCount(Integer totalCount) {
            this.totalCount = totalCount;
        }

        public List<SqlError> getErrors() {
            return errors;
        }

        public void setErrors(List<SqlError> errors) {
            this.errors = errors;
        }

        public LocalDateTime getStartTime() {
            return startTime;
        }

        public void setStartTime(LocalDateTime startTime) {
            this.startTime = startTime;
        }

        public LocalDateTime getEndTime() {
            return endTime;
        }

        public void setEndTime(LocalDateTime endTime) {
            this.endTime = endTime;
        }

        public Long getDuration() {
            return duration;
        }

        public void setDuration(Long duration) {
            this.duration = duration;
        }
    }

    /**
     * SQL执行错误信息
     */
    public static class SqlError {
        private Integer index;
        private String sql;
        private String errorMessage;

        public SqlError(Integer index, String sql, String errorMessage) {
            this.index = index;
            this.sql = sql;
            this.errorMessage = errorMessage;
        }

        public Integer getIndex() {
            return index;
        }

        public void setIndex(Integer index) {
            this.index = index;
        }

        public String getSql() {
            return sql;
        }

        public void setSql(String sql) {
            this.sql = sql;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }
    }

    /**
     * 导入MySQL脚本
     *
     * @param sqlContent SQL脚本内容
     * @return 执行结果
     */
    @Transactional(rollbackFor = Exception.class)
    public SqlExecutionResult importSqlScript(String sqlContent) {
        log.info("开始导入MySQL脚本");
        LocalDateTime startTime = LocalDateTime.now();

        SqlExecutionResult result = new SqlExecutionResult();
        result.setStartTime(startTime);
        result.setErrors(new ArrayList<>());

        if (sqlContent == null || sqlContent.trim().isEmpty()) {
            result.setSuccess(false);
            result.setSuccessCount(0);
            result.setFailureCount(0);
            result.setTotalCount(0);
            result.setEndTime(LocalDateTime.now());
            result.setDuration(0L);
            return result;
        }

        // 分割SQL语句（按分号分割，但需要考虑字符串中的分号）
        List<String> sqlStatements = splitSqlStatements(sqlContent);
        result.setTotalCount(sqlStatements.size());

        int successCount = 0;
        int failureCount = 0;

        for (int i = 0; i < sqlStatements.size(); i++) {
            String sql = sqlStatements.get(i).trim();
            if (sql.isEmpty()) {
                continue;
            }

            // 只处理INSERT语句
            if (!isInsertStatement(sql)) {
                log.warn("跳过非INSERT语句（第{}条）: {}", i + 1, sql.substring(0, Math.min(50, sql.length())));
                continue;
            }

            try {
                int affectedRows = jdbcTemplate.update(sql);
                successCount++;
                log.debug("成功执行第{}条SQL语句，影响行数: {}", i + 1, affectedRows);
            } catch (Exception e) {
                failureCount++;
                String errorMessage = e.getMessage();
                log.error("执行第{}条SQL语句失败: {}", i + 1, errorMessage, e);
                result.getErrors().add(new SqlError(i + 1, sql, errorMessage));
            }
        }

        LocalDateTime endTime = LocalDateTime.now();
        result.setEndTime(endTime);
        result.setDuration(java.time.Duration.between(startTime, endTime).toMillis());
        result.setSuccessCount(successCount);
        result.setFailureCount(failureCount);
        result.setSuccess(failureCount == 0);

        log.info("MySQL脚本导入完成，成功: {}, 失败: {}, 总计: {}, 耗时: {}ms",
                successCount, failureCount, result.getTotalCount(), result.getDuration());

        return result;
    }

    /**
     * 分割SQL语句
     * 按分号分割，但需要考虑字符串中的分号
     */
    private List<String> splitSqlStatements(String sqlContent) {
        List<String> statements = new ArrayList<>();
        StringBuilder currentStatement = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inBacktick = false;

        for (int i = 0; i < sqlContent.length(); i++) {
            char c = sqlContent.charAt(i);
            char prevChar = i > 0 ? sqlContent.charAt(i - 1) : '\0';

            // 处理转义字符
            if (prevChar == '\\') {
                currentStatement.append(c);
                continue;
            }

            // 处理引号
            if (c == '\'' && !inDoubleQuote && !inBacktick) {
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote && !inBacktick) {
                inDoubleQuote = !inDoubleQuote;
            } else if (c == '`' && !inSingleQuote && !inDoubleQuote) {
                inBacktick = !inBacktick;
            }

            currentStatement.append(c);

            // 如果不在引号内且遇到分号，则分割语句
            if (c == ';' && !inSingleQuote && !inDoubleQuote && !inBacktick) {
                String statement = currentStatement.toString().trim();
                if (!statement.isEmpty()) {
                    statements.add(statement);
                }
                currentStatement = new StringBuilder();
            }
        }

        // 处理最后一条语句（可能没有分号结尾）
        String lastStatement = currentStatement.toString().trim();
        if (!lastStatement.isEmpty()) {
            statements.add(lastStatement);
        }

        return statements;
    }

    /**
     * 判断是否为INSERT语句
     */
    private boolean isInsertStatement(String sql) {
        String trimmed = sql.trim().toUpperCase();
        return trimmed.startsWith("INSERT");
    }
}

