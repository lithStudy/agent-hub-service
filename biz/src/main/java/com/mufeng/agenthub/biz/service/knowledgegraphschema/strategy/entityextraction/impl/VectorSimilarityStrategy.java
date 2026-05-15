package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.impl;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.SchemaConstants;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.EmbeddingHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionContext;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategy;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategyEnum;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.context.NamespaceContext;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 向量相似度匹配策略
 * 处理scope=false的实体，使用向量相似度进行匹配
 * 
 * @author System
 * @since 2025-10-14
 */
@Slf4j
@Component
@Order(400)
public class VectorSimilarityStrategy implements EntityExtractionStrategy {
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;
    
    @Autowired
    private EmbeddingHelper embeddingHelper;
    
    private static final double VECTOR_SIMILARITY_THRESHOLD = 0.85;
    private static final int MAX_SIMILAR_NODES = 3;
    
    @Override
    public EntityExtractionStrategyEnum supports() {
        return EntityExtractionStrategyEnum.VECTOR_SIMILARITY;
    }
    
    @Override
    public void execute(EntityExtractionContext context) {
        try {
            Map<String, String> roughEntities = context.getExtractedEntities();
            
            // 筛选出非scope的实体
            Map<String, String> nonScopedEntities = roughEntities.entrySet().stream()
                .filter(entry -> !isScopedEntity(entry.getValue(), context))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            
            log.info("发现{}个非scope实体需要向量相似度匹配: {}", 
                nonScopedEntities.size(), nonScopedEntities);
            
            // 为每个实体进行相似度匹配
            for (Map.Entry<String, String> entry : nonScopedEntities.entrySet()) {
                String entityText = entry.getKey();
                String className = entry.getValue();
                
                List<SimilarityMatchResult> matches = findSimilarNodesByVector(entityText, className);
                
                // 将匹配结果添加到extractedEntities
                for (SimilarityMatchResult match : matches) {
                    context.getExtractedEntities().put(match.getMatchedNode(), match.getClassName());
                    log.info("向量相似度匹配: '{}' -> '{}' (类型:{}, 相似度:{:.2f})", 
                        entityText, match.getMatchedNode(), match.getClassName(), match.getSimilarityScore());
                }
                
                // 如果没有匹配到，保留原始实体
                if (matches.isEmpty()) {
                    context.getExtractedEntities().put(entityText, className);
                    log.info("未找到相似节点，保留原始实体: '{}' (类型:{})", entityText, className);
                }
            }
            
            // 将匹配结果存入metadata，供混合策略使用
            context.getMetadata().put("vectorSimilarityResults", context.getExtractedEntities());
            
        } catch (Exception e) {
            log.error("向量相似度匹配失败", e);
        }
    }
    
    @Override
    public int getOrder() {
        return 400;
    }
    
    /**
     * 判断是否为scope=true的实体
     */
    private boolean isScopedEntity(String className, EntityExtractionContext context) {
        SchemaDefinition schema = context.getSchemaLoader().getClassDefinition(className);
        return schema != null && schema.getMeta() != null
            && Boolean.TRUE.equals(schema.getMeta().getScope());
    }
    
    /**
     * 根据向量相似度匹配类中的节点（使用Neo4j向量索引进行高效查询）
     */
    private List<SimilarityMatchResult> findSimilarNodesByVector(String entityText, String className) {
        try {
            log.info("使用向量相似度匹配: entityText={}, className={}", entityText, className);
            
            // 步骤1: 生成查询文本的embedding
            double[] queryVector = embeddingHelper.generateNodeEmbedding(
                    className,
                    entityText,
                    ""
            );
            if (queryVector == null || queryVector.length == 0) {
                log.warn("无法为文本 '{}' 生成向量，返回空结果", entityText);
                return new ArrayList<>();
            }
            
            // 将double[]转换为List<Double>（Neo4j参数格式）
            List<Double> queryEmbedding = new ArrayList<>();
            for (double v : queryVector) {
                queryEmbedding.add(v);
            }
            
            log.info("生成向量维度: {}", queryEmbedding.size());
            
            // 步骤2: 使用Neo4j向量索引进行高效查询
            String vectorIndexName = NamespaceContext.getCurrentNamespace()+"_"+className.toLowerCase() + "_vector_idx";
            String cypher = String.format(
                "CALL db.index.vector.queryNodes('%s', $top_k, $query_vector) " +
                "YIELD node, score " +
                "WHERE score >= $similarity_threshold " +
                "RETURN node.%s as nodeName, score as similarity " +
                "ORDER BY score DESC",
                vectorIndexName,
                SchemaConstants.NAME_PROPERTY_KEY
            );
            
            // 步骤3: 构建查询参数
            Map<String, Object> params = new HashMap<>();
            params.put("query_vector", queryEmbedding);
            params.put("top_k", MAX_SIMILAR_NODES * 2); // 获取更多候选结果用于阈值过滤
            params.put("similarity_threshold", VECTOR_SIMILARITY_THRESHOLD);
            
            // 步骤4: 执行查询
            List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher, params);
            
            if (results.isEmpty()) {
                log.info("向量相似度匹配未找到结果: entityText={}, className={}", entityText, className);
                return new ArrayList<>();
            }
            
            // 步骤5: 解析结果
            List<SimilarityMatchResult> matches = results.stream()
                .map(r -> {
                    String nodeName = (String) r.get("nodeName");
                    Double similarity = ((Number) r.get("similarity")).doubleValue();
                    return new SimilarityMatchResult(entityText, nodeName, className, similarity);
                })
                .limit(MAX_SIMILAR_NODES) // 限制最终结果数量
                .collect(Collectors.toList());
            
            log.info("向量相似度匹配成功: 文本 '{}' 在类 '{}' 中匹配到{}个节点", 
                entityText, className, matches.size());
            
            return matches;
            
        } catch (Exception e) {
            log.error("向量相似度匹配失败: entityText={}, className={}", entityText, className, e);
            return new ArrayList<>();
        }
    }
    
    
    /**
     * 相似度匹配结果
     */
    @Data
    public static class SimilarityMatchResult {
        private String originalText;
        private String matchedNode;
        private String className;
        private Double similarityScore;
        
        public SimilarityMatchResult(String originalText, String matchedNode, 
                                     String className, Double similarityScore) {
            this.originalText = originalText;
            this.matchedNode = matchedNode;
            this.className = className;
            this.similarityScore = similarityScore;
        }
    }
}

