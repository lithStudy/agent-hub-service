package com.mufeng.agenthub.biz.service.knowledgegraphschema.service;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.VectorConfig;
import com.mufeng.agenthub.biz.service.hmschemegraph.KnowledgeGraphRepository;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 数据清理服务
 * 负责清理图谱中的节点、关系、向量数据等
 * 
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Service
public class DataCleanupService {
    
    @Autowired
    private KnowledgeGraphRepository repository;
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;
    
    @Autowired
    private VectorConfig vectorConfig;
    
    /**
     * 获取带命名空间前缀的label
     */
    private String getLabelWithNamespace(String label) {
        return knowledgeGraphOps.getLabelWithNamespace(label);
    }
    
    /**
     * 清理向量数据
     * 
     * @param className 类名（可选，为null则清理所有）
     * @return 清理的节点数量
     */
    public int cleanupVectorData(String className) {
        int cleanedCount = 0;
        
        if (className != null && !className.trim().isEmpty()) {
            // 清理指定类的向量数据
            String labelWithNamespace = getLabelWithNamespace(className);
            String cypher = String.format(
                "MATCH (n:`%s`) " +
                "WHERE n.%s IS NOT NULL " +
                "REMOVE n.%s " +
                "RETURN count(n) as cleanedCount",
                labelWithNamespace, vectorConfig.getVectorProperty(), vectorConfig.getVectorProperty()
            );
            
            List<Map<String, Object>> results = repository.executeQuery(cypher);
            if (!results.isEmpty()) {
                cleanedCount = ((Number) results.get(0).get("cleanedCount")).intValue();
            }
        } else {
            // 清理所有向量数据
            String cypher = String.format(
                "MATCH (n) " +
                "WHERE n.%s IS NOT NULL " +
                "REMOVE n.%s " +
                "RETURN count(n) as cleanedCount",
                vectorConfig.getVectorProperty(), vectorConfig.getVectorProperty()
            );
            
            List<Map<String, Object>> results = repository.executeQuery(cypher);
            if (!results.isEmpty()) {
                cleanedCount = ((Number) results.get(0).get("cleanedCount")).intValue();
            }
        }
        
        log.info("清理了{}个节点的向量数据", cleanedCount);
        return cleanedCount;
    }
    
    /**
     * 清理所有节点数据
     * 
     * @return 清理的节点数量
     */
    public int cleanupAllNodes() {
        String cypher = "MATCH (n) DETACH DELETE n RETURN count(n) as deletedCount";
        List<Map<String, Object>> results = repository.executeQuery(cypher);
        
        int deletedCount = 0;
        if (!results.isEmpty()) {
            deletedCount = ((Number) results.get(0).get("deletedCount")).intValue();
        }
        
        log.info("清理了{}个节点", deletedCount);
        return deletedCount;
    }
    
    /**
     * 清理所有关系数据
     * 
     * @return 清理的关系数量
     */
    public int cleanupAllRelationships() {
        String cypher = "MATCH ()-[r]->() DELETE r RETURN count(r) as deletedCount";
        List<Map<String, Object>> results = repository.executeQuery(cypher);
        
        int deletedCount = 0;
        if (!results.isEmpty()) {
            deletedCount = ((Number) results.get(0).get("deletedCount")).intValue();
        }
        
        log.info("清理了{}个关系", deletedCount);
        return deletedCount;
    }
}

