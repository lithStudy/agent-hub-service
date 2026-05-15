package com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage;

import com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage.model.CypherImportResultModel;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;


/**
 * Cypher导入服务
 * 处理Cypher脚本的导入和执行
 *
 * @author System
 * @since 2025-10-23
 */
@Slf4j
@Service
public class CypherImportService {
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;
    
    /**
     * 导入Cypher脚本
     * 
     * @param cypherContent Cypher脚本内容
     * @param namespace 命名空间（可选）
     * @param validateScript 是否验证脚本
     * @return 导入结果
     */
    public CypherImportResultModel importCypher(String cypherContent, String namespace, Boolean validateScript) {
        long startTime = System.currentTimeMillis();
        LocalDateTime importStartTime = LocalDateTime.now();
        
        log.info("开始导入Cypher脚本，命名空间: {}, 是否验证: {}", namespace, validateScript);
        
        CypherImportResultModel result = new CypherImportResultModel();
        result.setStartTime(importStartTime);
        result.setNamespace(namespace);
        
        // 解析Cypher语句
        List<String> statements = parseCypherStatements(cypherContent);
        result.setTotalCount(statements.size());
        
        if (statements.isEmpty()) {
            log.warn("解析后未获得任何Cypher语句");
            result.setSuccess(false);
            result.setSuccessCount(0);
            result.setFailureCount(0);
            result.setErrors(Collections.singletonList(createError("无效的Cypher脚本", "脚本不包含任何有效的Cypher语句", 0)));
            return result;
        }
        
        // 验证脚本
        if (validateScript != null && validateScript) {
            List<CypherImportResultModel.CypherError> validationErrors = validateCypherStatements(statements);
            if (!validationErrors.isEmpty()) {
                log.warn("Cypher脚本验证失败，发现{}个错误", validationErrors.size());
                result.setSuccess(false);
                result.setErrors(validationErrors);
                result.setSuccessCount(0);
                result.setFailureCount(statements.size());
                return result;
            }
        }
        
        // 执行Cypher语句
        List<CypherImportResultModel.CypherError> errors = new ArrayList<>();
        int successCount = 0;
        
        for (int i = 0; i < statements.size(); i++) {
            String statement = statements.get(i).trim();
            try {
                // 执行语句
                if (statement.toUpperCase().startsWith("MATCH") && 
                    (statement.toUpperCase().contains("MERGE") || statement.toUpperCase().contains("SET"))) {
                    // MATCH ... MERGE/SET 使用写操作
                    knowledgeGraphOps.executeWrite(statement);
                } else if (statement.toUpperCase().startsWith("MERGE")) {
                    // MERGE 操作
                    knowledgeGraphOps.executeWrite(statement);
                } else if (statement.toUpperCase().startsWith("CREATE")) {
                    // CREATE 操作
                    knowledgeGraphOps.executeWrite(statement);
                } else if (statement.toUpperCase().startsWith("DELETE")) {
                    // DELETE 操作
                    knowledgeGraphOps.executeWrite(statement);
                } else if (statement.toUpperCase().startsWith("SET")) {
                    // SET 操作
                    knowledgeGraphOps.executeWrite(statement);
                } else if (statement.toUpperCase().startsWith("MATCH") && statement.toUpperCase().contains("RETURN")) {
                    // MATCH...RETURN 查询
                    knowledgeGraphOps.executeQuery(statement);
                } else {
                    // 其他操作当作查询处理
                    knowledgeGraphOps.executeQuery(statement);
                }
                
                successCount++;
                log.debug("第{}条Cypher语句执行成功", i + 1);
                
            } catch (Exception e) {
                log.error("第{}条Cypher语句执行失败: {}", i + 1, statement, e);
                errors.add(createError(statement, e.getMessage(), i + 1, e));
            }
        }
        
        // 设置结果
        result.setSuccess(errors.isEmpty());
        result.setSuccessCount(successCount);
        result.setFailureCount(errors.size());
        if (!errors.isEmpty()) {
            result.setErrors(errors);
        }
        
        // 统计信息
        result.setStatistics(collectStatistics());
        
        LocalDateTime importEndTime = LocalDateTime.now();
        result.setEndTime(importEndTime);
        long duration = System.currentTimeMillis() - startTime;
        result.setDuration(duration);
        
        log.info("Cypher导入完成，成功: {}, 失败: {}, 耗时: {}ms", 
                 successCount, errors.size(), duration);
        
        return result;
    }
    
    /**
     * 解析Cypher脚本，将其拆分为多条语句
     * 
     * @param cypherContent Cypher脚本内容
     * @return Cypher语句列表
     */
    private List<String> parseCypherStatements(String cypherContent) {
        List<String> statements = new ArrayList<>();
        
        if (cypherContent == null || cypherContent.trim().isEmpty()) {
            return statements;
        }
        
        // 使用分号作为语句分隔符，并且保留多行语句
        String[] lines = cypherContent.split("\n");
        StringBuilder currentStatement = new StringBuilder();
        
        for (String line : lines) {
            String trimmedLine = line.trim();
            
            // 跳过空行和注释
            if (trimmedLine.isEmpty() || trimmedLine.startsWith("//")) {
                continue;
            }
            
            currentStatement.append(line).append("\n");
            
            // 检查是否到达语句结尾
            if (trimmedLine.endsWith(";")) {
                String statement = currentStatement.toString().trim();
                // 移除末尾的分号
                statement = statement.substring(0, statement.length() - 1).trim();
                if (!statement.isEmpty()) {
                    statements.add(statement);
                }
                currentStatement = new StringBuilder();
            }
        }
        
        // 处理最后一条可能没有分号的语句
        String lastStatement = currentStatement.toString().trim();
        if (!lastStatement.isEmpty()) {
            statements.add(lastStatement);
        }
        
        return statements;
    }
    
    /**
     * 验证Cypher语句的有效性
     * 
     * @param statements Cypher语句列表
     * @return 验证错误列表
     */
    private List<CypherImportResultModel.CypherError> validateCypherStatements(List<String> statements) {
        List<CypherImportResultModel.CypherError> errors = new ArrayList<>();
        
        for (int i = 0; i < statements.size(); i++) {
            String statement = statements.get(i).trim();
            
            // 检查是否以有效的Cypher关键字开头
            String upperStatement = statement.toUpperCase();
            boolean valid = upperStatement.startsWith("MERGE") || 
                           upperStatement.startsWith("MATCH") ||
                           upperStatement.startsWith("CREATE") ||
                           upperStatement.startsWith("DELETE") ||
                           upperStatement.startsWith("SET") ||
                           upperStatement.startsWith("WITH") ||
                           upperStatement.startsWith("RETURN");
            
            if (!valid) {
                errors.add(createError(statement, "无效的Cypher语句，必须以有效的Cypher关键字开头（如MERGE、MATCH、CREATE等）", i + 1));
            }
            
            // 检查基本的语法
            if (!isValidCypherSyntax(statement)) {
                errors.add(createError(statement, "Cypher语句语法错误：括号或引号不匹配", i + 1));
            }
        }
        
        return errors;
    }
    
    /**
     * 检查Cypher语句的基本语法有效性
     * 
     * @param statement Cypher语句
     * @return 是否有效
     */
    private boolean isValidCypherSyntax(String statement) {
        // 检查括号匹配
        int parenthesesCount = 0;
        int bracesCount = 0;
        
        for (char c : statement.toCharArray()) {
            if (c == '(') parenthesesCount++;
            if (c == ')') parenthesesCount--;
            if (c == '{') bracesCount++;
            if (c == '}') bracesCount--;
            
            if (parenthesesCount < 0 || bracesCount < 0) {
                return false;
            }
        }
        
        return parenthesesCount == 0 && bracesCount == 0;
    }
    
    /**
     * 创建错误对象
     * 
     * @param statement 失败的Cypher语句
     * @param errorMessage 错误消息
     * @param lineNumber 行号
     * @return 错误对象
     */
    private CypherImportResultModel.CypherError createError(String statement, String errorMessage, Integer lineNumber) {
        CypherImportResultModel.CypherError error = new CypherImportResultModel.CypherError();
        error.setStatement(statement);
        error.setErrorMessage(errorMessage);
        error.setLineNumber(lineNumber);
        return error;
    }
    
    /**
     * 创建错误对象（带异常堆栈）
     * 
     * @param statement 失败的Cypher语句
     * @param errorMessage 错误消息
     * @param lineNumber 行号
     * @param exception 异常
     * @return 错误对象
     */
    private CypherImportResultModel.CypherError createError(String statement, String errorMessage, Integer lineNumber, Exception exception) {
        CypherImportResultModel.CypherError error = createError(statement, errorMessage, lineNumber);
        if (exception != null) {
            StackTraceElement[] stackTrace = exception.getStackTrace();
            if (stackTrace.length > 0) {
                error.setStackTrace(exception.getClass().getName() + ": " + exception.getMessage());
            }
        }
        return error;
    }
    
    /**
     * 收集数据库统计信息
     * 
     * @return 统计信息
     */
    private Map<String, Object> collectStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            // 获取节点数
            String nodeCountCypher = "MATCH (n) RETURN count(n) as count";
            List<Map<String, Object>> nodeResults = knowledgeGraphOps.executeQuery(nodeCountCypher);
            if (!nodeResults.isEmpty()) {
                stats.put("nodeCount", nodeResults.get(0).get("count"));
            }
            
            // 获取关系数
            String relationshipCountCypher = "MATCH ()-[r]->() RETURN count(r) as count";
            List<Map<String, Object>> relResults = knowledgeGraphOps.executeQuery(relationshipCountCypher);
            if (!relResults.isEmpty()) {
                stats.put("relationshipCount", relResults.get(0).get("count"));
            }
        } catch (Exception e) {
            log.warn("收集统计信息失败", e);
        }
        
        return stats;
    }
}
