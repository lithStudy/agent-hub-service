package com.mufeng.agenthub.biz.service.knowledgegraphschema.service;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.VectorConfig;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.EmbeddingHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.SchemaLoaderHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.service.hmschemegraph.KnowledgeGraphRepository;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.starter.vectordb.VectorDbOps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 向量搜索服务
 * 负责所有向量相似度查询相关的操作
 * 
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Service
public class VectorSearchService {
    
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
    
    @Autowired
    private SchemaLoaderHelper schemaLoaderHelper;
    
    /**
     * 获取带命名空间前缀的label
     */
    private String getLabelWithNamespace(String label) {
        return knowledgeGraphOps.getLabelWithNamespace(label);
    }
    
    /**
     * 检查指定实例名在指定类中是否有相似节点
     * 
     * @param className 类名
     * @param instanceName 实例名
     * @return 是否存在相似节点
     */
    public boolean hasSimilarInstance(String className, String instanceName) {
        // 生成查询向量
        double[] queryVector = embeddingHelper.textToVector(instanceName);
        return hasSimilarInstanceWithVector(className, instanceName, queryVector);
    }
    
    /**
     * 使用预生成的向量检查指定实例名在指定类中是否有相似节点
     * 
     * @param className 类名
     * @param instanceName 实例名
     * @param queryVector 查询向量
     * @return 是否存在相似节点
     */
    public boolean hasSimilarInstanceWithVector(String className, String instanceName, double[] queryVector) {
        if (queryVector == null || queryVector.length == 0) {
            return false;
        }
        
        // 直接在实体节点上进行向量相似度查询
        // 使用带命名空间的标签名生成索引名，确保与创建索引时一致
        String labelWithNamespace = getLabelWithNamespace(className);
        String indexName = vectorDbOps.getIndexName(labelWithNamespace);

        // 确保向量索引存在
        ensureVectorIndexExists(className, indexName);

        // 使用Neo4j向量索引查询相似实例
        List<Double> queryVectorList = Arrays.stream(queryVector).boxed().collect(Collectors.toList());

        String cypher = String.format(
                "CALL db.index.vector.queryNodes('%s', 1, $queryVector) " +
                        "YIELD node, score " +
                        "WHERE score >= $threshold " +
                        "RETURN node.name as name, score",
                indexName
        );

        List<Map<String, Object>> results = repository.executeQuery(cypher,
                Map.of("queryVector", queryVectorList, "threshold", vectorConfig.getSimilarityThreshold()));

        if (!results.isEmpty()) {
            Map<String, Object> result = results.get(0);
            Double score = (Double) result.get("score");

            log.info("发现相似实例: '{}' 向量相似度为 {}",
                    instanceName, score);
            return true;
        }
        
        return false;
    }
    
    /**
     * 向量相似度查询
     * 
     * @param queryText 查询文本
     * @param className 类名（可选）
     * @param topK 返回的最大结果数量
     * @param threshold 相似度阈值
     * @return 相似节点列表
     */
    public List<Map<String, Object>> querySimilarNodes(String queryText, String className, 
                                                       int topK, double threshold) {
        log.info("向量相似度查询 - 文本: {}, 类名: {}, topK: {}, 阈值: {}", 
            queryText, className, topK, threshold);
        
        try {
            // 1. 将查询文本转换为向量
            double[] queryVector = embeddingHelper.textToVector(queryText);
            if (queryVector == null || queryVector.length == 0) {
                log.warn("查询文本向量化失败");
                return new ArrayList<>();
            }
            
            // 2. 获取所有存在的向量索引
            List<String> existingIndexes = getExistingVectorIndexes();
            log.info("检测到{}个向量索引", existingIndexes.size());
            
            // 3. 根据索引情况选择查询方式
            if (existingIndexes.isEmpty()) {
                // 如果没有任何向量索引，使用手动计算方式
                log.warn("未找到任何向量索引，使用手动计算相似度（可能较慢）");
                return querySimilarNodesManual(queryVector, className, topK, threshold);
            }
            
            // 4. 构建查询语句（只查询有索引的类）
            StringBuilder cypherBuilder = new StringBuilder();
            Map<String, Object> params = new HashMap<>();
            
            // 转换向量为List<Double>
            List<Double> queryVectorList = Arrays.stream(queryVector)
                .boxed()
                .collect(Collectors.toList());
            params.put("queryVector", queryVectorList);
            params.put("threshold", threshold);
            
            boolean hasValidClass = false;
            
            // 如果指定了类名，只在该类中查询
            if (className != null && !className.trim().isEmpty()) {
                // 验证类是否存在
                if (!schemaLoaderHelper.classExists(className)) {
                    throw new IllegalArgumentException("类 " + className + " 不存在于Schema定义中");
                }
                
                // 使用带命名空间的标签名生成索引名
                String labelWithNamespace = getLabelWithNamespace(className);
                String indexName = vectorDbOps.getIndexName(labelWithNamespace);
                if (existingIndexes.contains(indexName)) {
                    cypherBuilder.append("CALL db.index.vector.queryNodes('")
                        .append(indexName)
                        .append("', ")
                        .append(topK)
                        .append(", $queryVector) ")
                        .append("YIELD node, score ")
                        .append("WHERE score >= $threshold ")
                        .append("RETURN node.name as name, ")
                        .append("node.description as description, ")
                        .append("'").append(className).append("' as className, ")
                        .append("score ")
                        .append("ORDER BY score DESC");
                    hasValidClass = true;
                } else {
                    log.warn("类 {} 没有向量索引，使用手动计算方式", className);
                    return querySimilarNodesManual(queryVector, className, topK, threshold);
                }
            } else {
                // 在所有有索引的类中查询
                Map<String, SchemaDefinition> allClassesMap = schemaLoaderHelper.getAllClassDefinitions();
                
                if (allClassesMap.isEmpty()) {
                    log.warn("没有找到任何类定义");
                    return new ArrayList<>();
                }
                
                // 只对有索引的类构建查询
                boolean first = true;
                for (SchemaDefinition classDef : allClassesMap.values()) {
                    // 使用带命名空间的标签名生成索引名
                    String labelWithNamespace = getLabelWithNamespace(classDef.getClassName());
                    String indexName = vectorDbOps.getIndexName(labelWithNamespace);
                    
                    // 检查索引是否存在
                    if (!existingIndexes.contains(indexName)) {
                        log.debug("跳过没有索引的类: {}", classDef.getClassName());
                        continue;
                    }
                    
                    if (!first) {
                        cypherBuilder.append(" UNION ALL ");
                    }
                    
                    cypherBuilder.append("CALL db.index.vector.queryNodes('")
                        .append(indexName)
                        .append("', ")
                        .append(topK)
                        .append(", $queryVector) ")
                        .append("YIELD node, score ")
                        .append("WHERE score >= $threshold ")
                        .append("RETURN node.name as name, ")
                        .append("node.description as description, ")
                        .append("'").append(classDef.getClassName()).append("' as className, ")
                        .append("score");
                    
                    first = false;
                    hasValidClass = true;
                }
                
                if (hasValidClass) {
                    // 添加排序和限制
                    cypherBuilder.append(" ORDER BY score DESC LIMIT ").append(topK);
                }
            }
            
            if (!hasValidClass) {
                log.warn("没有找到任何有效的向量索引");
                return new ArrayList<>();
            }
            
            String cypher = cypherBuilder.toString();
            log.debug("执行Cypher查询: {}", cypher);
            
            // 5. 执行查询
            List<Map<String, Object>> results = repository.executeQuery(cypher, params);
            
            log.info("查询完成，找到{}个相似节点", results.size());
            return results;
            
        } catch (Exception e) {
            log.error("向量相似度查询失败", e);
            throw new RuntimeException("向量相似度查询失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 获取所有存在的向量索引名称
     * 
     * @return 向量索引名称列表
     */
    public List<String> getExistingVectorIndexes() {
        try {
            String cypher = "SHOW INDEXES YIELD name, type WHERE type = 'VECTOR' RETURN name";
            List<Map<String, Object>> results = repository.executeQuery(cypher);
            
            return results.stream()
                .map(record -> (String) record.get("name"))
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取向量索引列表失败，返回空列表", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * 手动计算向量相似度（不依赖索引，但速度较慢）
     * 
     * @param queryVector 查询向量
     * @param className 类名（可选）
     * @param topK 返回的最大结果数量
     * @param threshold 相似度阈值
     * @return 相似节点列表
     */
    private List<Map<String, Object>> querySimilarNodesManual(double[] queryVector, String className, 
                                                              int topK, double threshold) {
        log.info("使用手动计算方式查询相似节点");
        
        try {
            // 构建查询语句：获取所有有向量的节点
            StringBuilder cypherBuilder = new StringBuilder();
            
            if (className != null && !className.trim().isEmpty()) {
                String labelWithNamespace = getLabelWithNamespace(className);
                cypherBuilder.append("MATCH (n:`").append(labelWithNamespace).append("`) ");
            } else {
                cypherBuilder.append("MATCH (n) ");
            }
            
            cypherBuilder.append("WHERE n.embedding IS NOT NULL ")
                .append("RETURN n.name as name, ")
                .append("n.description as description, ")
                .append("labels(n)[0] as className, ")
                .append("n.embedding as embedding");
            
            String cypher = cypherBuilder.toString();
            log.debug("执行手动查询: {}", cypher);
            
            List<Map<String, Object>> allNodes = repository.executeQuery(cypher);
            log.info("找到{}个有向量的节点", allNodes.size());
            
            // 计算相似度并排序
            List<Map<String, Object>> results = new ArrayList<>();
            
            for (Map<String, Object> node : allNodes) {
                Object embeddingObj = node.get("embedding");
                if (embeddingObj == null) {
                    continue;
                }
                
                // 转换向量（可能是List<Double>或数组）
                double[] nodeVector = convertToDoubleArray(embeddingObj);
                if (nodeVector == null || nodeVector.length == 0) {
                    continue;
                }
                
                // 计算余弦相似度
                double similarity = calculateCosineSimilarity(queryVector, nodeVector);
                
                if (similarity >= threshold) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("name", node.get("name"));
                    result.put("description", node.get("description"));
                    result.put("className", node.get("className"));
                    result.put("score", similarity);
                    results.add(result);
                }
            }
            
            // 按相似度降序排序并限制数量
            results.sort((a, b) -> Double.compare((Double) b.get("score"), (Double) a.get("score")));
            
            if (results.size() > topK) {
                results = results.subList(0, topK);
            }
            
            log.info("手动计算完成，找到{}个相似节点", results.size());
            return results;
            
        } catch (Exception e) {
            log.error("手动计算相似度失败", e);
            throw new RuntimeException("手动计算相似度失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 将对象转换为double数组
     */
    private double[] convertToDoubleArray(Object obj) {
        if (obj == null) {
            return new double[0];
        }
        
        if (obj instanceof List) {
            @SuppressWarnings("unchecked")
            List<?> list = (List<?>) obj;
            double[] result = new double[list.size()];
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                if (item instanceof Number) {
                    result[i] = ((Number) item).doubleValue();
                }
            }
            return result;
        } else if (obj instanceof double[]) {
            return (double[]) obj;
        } else if (obj instanceof float[]) {
            float[] floatArray = (float[]) obj;
            double[] result = new double[floatArray.length];
            for (int i = 0; i < floatArray.length; i++) {
                result[i] = floatArray[i];
            }
            return result;
        }
        
        return new double[0];
    }
    
    /**
     * 计算余弦相似度
     */
    private double calculateCosineSimilarity(double[] vector1, double[] vector2) {
        if (vector1.length != vector2.length) {
            log.warn("向量维度不匹配: {} vs {}", vector1.length, vector2.length);
            return 0.0;
        }
        
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        
        for (int i = 0; i < vector1.length; i++) {
            dotProduct += vector1[i] * vector2[i];
            norm1 += vector1[i] * vector1[i];
            norm2 += vector2[i] * vector2[i];
        }
        
        if (norm1 == 0.0 || norm2 == 0.0) {
            return 0.0;
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
    
    /**
     * 确保向量索引存在
     * 
     * @param className 类名
     * @param indexName 索引名
     */
    private void ensureVectorIndexExists(String className, String indexName) {
        // 检查索引是否存在及其状态
        String checkCypher = "SHOW INDEXES YIELD name, state WHERE name = $indexName";
        List<Map<String, Object>> existing = repository.executeQuery(checkCypher,
                Map.of("indexName", indexName));

        if (existing.isEmpty()) {
            if (vectorConfig.isAutoCreateIndex()) {
                try {
                    int dimension = embeddingHelper.getVectorDimension();
                    // 创建向量索引（索引名用反引号包裹以支持中文字符）
                    String labelWithNamespace = getLabelWithNamespace(className);
                    String createCypher = String.format(
                            "CREATE VECTOR INDEX `%s` IF NOT EXISTS FOR (n:`%s`) ON n.%s " +
                                    "OPTIONS {indexConfig: {`vector.dimensions`: %d, `vector.similarity_function`: '%s'}}",
                            indexName, labelWithNamespace, vectorConfig.getVectorProperty(), dimension, vectorConfig.getSimilarityFunction()
                    );
                    repository.executeQuery(createCypher);
                    log.info("已创建向量索引: {}", indexName);
                    
                    // 等待索引变为ONLINE状态
                    waitForIndexOnline(indexName);
                } catch (Exception e) {
                    log.error("创建向量索引失败: {}", indexName, e);
                    throw new RuntimeException("创建向量索引失败：" + indexName + ", 错误: " + e.getMessage());
                }
            } else {
                throw new RuntimeException("向量索引不存在："+indexName);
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
                throw new RuntimeException("等待索引就绪时被中断", e);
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
                    throw new RuntimeException("索引创建失败：" + indexName);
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
        
        throw new RuntimeException("索引 " + indexName + " 在 " + (maxRetries * retryInterval / 1000) + " 秒内未就绪");
    }
}

