package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.impl;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionContext;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategy;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategyEnum;
import com.mufeng.agenthub.biz.service.hmschemegraph.KnowledgeGraphRepository;
import com.mufeng.agenthub.infrastructure.util.TextSimilarityUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 文本相似度匹配策略
 * 处理scope=false的实体，使用文本相似度进行匹配
 * 
 * @author System
 * @since 2025-10-14
 */
@Slf4j
@Component
@Order(300)
public class TextSimilarityStrategy implements EntityExtractionStrategy {
    
    @Autowired
    private KnowledgeGraphRepository repository;
    
    private static final double SIMILARITY_THRESHOLD = 0.6;
    private static final int MAX_SIMILAR_NODES = 3;
    
    @Override
    public EntityExtractionStrategyEnum supports() {
        return EntityExtractionStrategyEnum.TEXT_SIMILARITY;
    }
    
    @Override
    public void execute(EntityExtractionContext context) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, String> roughEntities = context.getExtractedEntities();
            
            // 筛选出非scope的实体
            Map<String, String> nonScopedEntities = roughEntities.entrySet().stream()
                .filter(entry -> !isScopedEntity(entry.getValue(), context))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            
            log.info("发现{}个非scope实体需要文本相似度匹配: {}", 
                nonScopedEntities.size(), nonScopedEntities);
            
            // 为每个实体进行相似度匹配
            for (Map.Entry<String, String> entry : nonScopedEntities.entrySet()) {
                String entityText = entry.getKey();
                String className = entry.getValue();
                if (StringUtils.isEmpty(entityText) || StringUtils.isEmpty(className)) {
                    continue;
                }
                List<SimilarityMatchResult> matches = findSimilarNodesByText(entityText, className, context);
                
                // 将匹配结果添加到extractedEntities
                for (SimilarityMatchResult match : matches) {
                    context.getExtractedEntities().put(match.getMatchedNode(), match.getClassName());
                    log.info("文本相似度匹配: '{}' -> '{}' (类型:{}, 相似度:{:.2f})", 
                        entityText, match.getMatchedNode(), match.getClassName(), match.getSimilarityScore());
                }
                
                // 如果没有匹配到，保留原始实体
                if (matches.isEmpty()) {
                    context.getExtractedEntities().put(entityText, className);
                    log.info("未找到相似节点，保留原始实体: '{}' (类型:{})", entityText, className);
                }
            }
            
            // 将匹配结果存入metadata，供混合策略使用
            context.getMetadata().put("textSimilarityResults", context.getExtractedEntities());
            
        } catch (Exception e) {
            log.error("文本相似度匹配失败", e);
        }
    }
    
    @Override
    public int getOrder() {
        return 300;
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
     * 根据文本相似度匹配类中的节点
     */
    private List<SimilarityMatchResult> findSimilarNodesByText(
            String entityText, String className, EntityExtractionContext context) {
        try {
            // 1. 查询该类下的所有节点
            List<NodeCandidate> candidates = queryNodesByClass(className);
            
            if (candidates.isEmpty()) {
                log.warn("类 '{}' 中没有节点，无法进行相似度匹配", className);
                return new ArrayList<>();
            }
            
            log.info("类 '{}' 中有{}个候选节点用于相似度匹配", className, candidates.size());
            
            // 2. 计算每个候选节点与输入文本的相似度
            List<SimilarityMatchResult> matches = new ArrayList<>();
            for (NodeCandidate candidate : candidates) {
                double similarity = TextSimilarityUtils.calculateTextSimilarity(entityText, candidate.getName());
                
                // 只保留超过阈值的匹配
                if (similarity >= SIMILARITY_THRESHOLD) {
                    SimilarityMatchResult match = new SimilarityMatchResult(
                        entityText, candidate.getName(), className, similarity
                    );
                    matches.add(match);
                }
            }
            
            // 3. 按相似度降序排序
            matches.sort((m1, m2) -> Double.compare(m2.getSimilarityScore(), m1.getSimilarityScore()));
            
            // 4. 限制返回数量
            if (matches.size() > MAX_SIMILAR_NODES) {
                matches = matches.subList(0, MAX_SIMILAR_NODES);
            }
            
            log.info("文本 '{}' 在类 '{}' 中匹配到{}个相似节点", 
                entityText, className, matches.size());
            
            return matches;
            
        } catch (Exception e) {
            log.error("文本相似度匹配失败: entityText={}, className={}", entityText, className, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * 根据类型查询该类下的所有节点
     */
    private List<NodeCandidate> queryNodesByClass(String className) {
        try {
            List<KnowledgeGraphRepository.NodeCandidate> candidates = repository.findNodeCandidatesByClass(className);
            
            return candidates.stream()
                .map(c -> new NodeCandidate(c.getName()))
                .collect(Collectors.toList());
                
        } catch (Exception e) {
            log.error("查询类 '{}' 的节点失败", className, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * 候选节点
     */
    @Data
    public static class NodeCandidate {
        private String name;
        
        public NodeCandidate(String name) {
            this.name = name;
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

