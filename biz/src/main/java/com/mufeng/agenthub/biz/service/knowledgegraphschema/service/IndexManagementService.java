package com.mufeng.agenthub.biz.service.knowledgegraphschema.service;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.VectorConfig;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.EmbeddingHelper;
import com.mufeng.agenthub.biz.service.hmschemegraph.KnowledgeGraphRepository;
import com.mufeng.agenthub.infrastructure.exception.AgentHubExceptionCode;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.starter.vectordb.VectorDbOps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 索引管理服务
 * 负责向量索引的创建、删除和维护
 * 
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Service
public class IndexManagementService {
    
    @Autowired
    private KnowledgeGraphRepository repository;
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;
    
    @Autowired
    private VectorDbOps vectorDbOps;
    
    @Autowired
    private EmbeddingHelper embeddingHelper;
    
    @Autowired
    private VectorConfig vectorConfig;
    
    /**
     * 获取带命名空间前缀的label
     */
    private String getLabelWithNamespace(String label) {
        return knowledgeGraphOps.getLabelWithNamespace(label);
    }
    
    /**
     * 确保向量索引存在
     * 
     * @param className 类名
     * @param indexName 索引名
     */
    public void ensureVectorIndexExists(String className, String indexName) {
        // 检查索引是否存在及其状态
        String checkCypher = "SHOW INDEXES YIELD name, state WHERE name = $indexName";
        List<Map<String, Object>> existing = repository.executeQuery(checkCypher,
                Map.of("indexName", indexName));

        if (existing.isEmpty()) {
            if (vectorConfig.isAutoCreateIndex()) {
                try {
                    int dimension = embeddingHelper.getVectorDimension();
                    // 创建向量索引
                    String labelWithNamespace = getLabelWithNamespace(className);
                    String createCypher = String.format(
                            "CREATE VECTOR INDEX %s IF NOT EXISTS FOR (n:`%s`) ON n.%s " +
                                    "OPTIONS {indexConfig: {`vector.dimensions`: %d, `vector.similarity_function`: '%s'}}",
                            indexName, labelWithNamespace, vectorConfig.getVectorProperty(), dimension, vectorConfig.getSimilarityFunction()
                    );
                    repository.executeQuery(createCypher);
                    log.info("已创建向量索引: {}", indexName);
                    
                    // 等待索引变为ONLINE状态
                    waitForIndexOnline(indexName);
                } catch (Exception e) {
                    log.error("创建向量索引失败: {}", indexName, e);
                    throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("创建向量索引失败：" + indexName + ", 错误: " + e.getMessage());
                }
            } else {
                throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("向量索引不存在："+indexName);
            }
        } else {
            // 索引存在，检查状态是否为ONLINE
            String state = (String) existing.get(0).get("state");
            if (!"ONLINE".equals(state)) {
                log.info("索引 {} 当前状态为 {}，等待变为ONLINE", indexName, state);
                waitForIndexOnline(indexName);
            }
        }
    }
    
    /**
     * 等待索引变为ONLINE状态
     * 
     * @param indexName 索引名
     */
    private void waitForIndexOnline(String indexName) {
        int maxRetries = 60;  // 最多等待60次
        int retryInterval = 1000;  // 每次等待1秒
        int logInterval = 5;  // 每5次输出一次日志
        
        log.info("等待索引 {} 变为ONLINE状态，最长等待{}秒...", indexName, maxRetries * retryInterval / 1000);
        
        // 首先检查所有向量索引，用于诊断
        try {
            String allIndexesCypher = "SHOW INDEXES YIELD name, state, type WHERE type = 'VECTOR'";
            List<Map<String, Object>> allIndexes = repository.executeQuery(allIndexesCypher);
            log.info("当前所有向量索引: {}", allIndexes);
        } catch (Exception e) {
            log.warn("查询所有向量索引失败: {}", e.getMessage());
        }
        
        for (int i = 0; i < maxRetries; i++) {
            try {
                Thread.sleep(retryInterval);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("等待索引就绪时被中断");
            }
            
            String checkCypher = "SHOW INDEXES YIELD name, state WHERE name = $indexName";
            List<Map<String, Object>> results = repository.executeQuery(checkCypher,
                    Map.of("indexName", indexName));
            
            if (!results.isEmpty()) {
                String state = (String) results.get(0).get("state");
                if ("ONLINE".equals(state)) {
                    log.info("索引 {} 已就绪，耗时约{}秒", indexName, i + 1);
                    return;
                } else if ("FAILED".equals(state)) {
                    throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("索引创建失败：" + indexName);
                }
                // 每隔一定次数输出一次日志
                if ((i + 1) % logInterval == 0) {
                    log.info("索引 {} 状态: {}，已等待{}秒...", indexName, state, i + 1);
                }
            } else {
                // 查询不到索引，输出诊断信息
                if ((i + 1) % logInterval == 0) {
                    log.warn("查询不到索引 {}，已等待{}秒，尝试查询所有索引...", indexName, i + 1);
                    try {
                        String allCypher = "SHOW INDEXES YIELD name, state, type";
                        List<Map<String, Object>> allIndexes = repository.executeQuery(allCypher);
                        log.info("当前数据库所有索引: {}", allIndexes);
                    } catch (Exception e) {
                        log.warn("查询所有索引失败: {}", e.getMessage());
                    }
                }
            }
        }
        
        throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("索引 " + indexName + " 在 " + (maxRetries * retryInterval / 1000) + " 秒内未就绪");
    }
    
    /**
     * 创建向量索引
     * 
     * @param className 类名
     * @return 是否创建成功
     */
    public boolean createVectorIndex(String className) {
        try {
            // 使用带命名空间的标签名生成索引名，确保一致性
            String labelWithNamespace = getLabelWithNamespace(className);
            String indexName = vectorDbOps.getIndexName(labelWithNamespace);
            
            // 检查索引是否已存在
            String checkCypher = "SHOW INDEXES YIELD name WHERE name = $indexName";
            List<Map<String, Object>> existing = repository.executeQuery(checkCypher,
                    Map.of("indexName", indexName));
            
            if (!existing.isEmpty()) {
                log.info("向量索引已存在: {}", indexName);
                return true;
            }
            
            // 创建新索引
            int dimension = embeddingHelper.getVectorDimension();
            String createCypher = String.format(
                    "CREATE VECTOR INDEX %s IF NOT EXISTS FOR (n:`%s`) ON n.%s " +
                            "OPTIONS {indexConfig: {`vector.dimensions`: %d, `vector.similarity_function`: '%s'}}",
                    indexName, labelWithNamespace, vectorConfig.getVectorProperty(), dimension, vectorConfig.getSimilarityFunction()
            );
            repository.executeQuery(createCypher);
            log.info("成功创建向量索引: {}", indexName);
            return true;
        } catch (Exception e) {
            log.error("创建向量索引失败: {}", className, e);
            return false;
        }
    }
    

    /**
     * 清理向量索引
     * 
     * @param className 类名（可选，为null则清理所有）
     * @return 清理的索引数量
     */
    public int cleanupVectorIndexes(String className) {
        int cleanedCount = 0;
        
        if (className != null && !className.trim().isEmpty()) {
            // 清理指定类的向量索引（使用带命名空间的标签名）
            String labelWithNamespace = getLabelWithNamespace(className);
            String indexName = vectorDbOps.getIndexName(labelWithNamespace);
            cleanedCount += dropVectorIndex(indexName);
        } else {
            // 清理所有向量索引
            List<String> allIndexes = getAllVectorIndexes();
            for (String indexName : allIndexes) {
                cleanedCount += dropVectorIndex(indexName);
            }
        }
        
        log.info("清理了{}个向量索引", cleanedCount);
        return cleanedCount;
    }
    
    /**
     * 获取所有向量索引
     * 
     * @return 向量索引名称列表
     */
    private List<String> getAllVectorIndexes() {
        String cypher = "SHOW INDEXES YIELD name, type WHERE type = 'VECTOR' RETURN name";
        List<Map<String, Object>> results = repository.executeQuery(cypher);
        
        return results.stream()
            .map(record -> (String) record.get("name"))
            .collect(Collectors.toList());
    }
    
    /**
     * 删除向量索引
     * 
     * @param indexName 索引名
     * @return 是否成功删除（1为成功，0为失败）
     */
    private int dropVectorIndex(String indexName) {
        try {
            String cypher = "DROP INDEX " + indexName + " IF EXISTS";
            repository.executeQuery(cypher);
            log.info("已删除向量索引: {}", indexName);
            return 1;
        } catch (Exception e) {
            log.warn("删除向量索引失败: {}", indexName, e);
            return 0;
        }
    }
}

