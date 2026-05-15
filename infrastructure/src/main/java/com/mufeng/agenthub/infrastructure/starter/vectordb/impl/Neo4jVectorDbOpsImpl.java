package com.mufeng.agenthub.infrastructure.starter.vectordb.impl;

import com.mufeng.agenthub.infrastructure.starter.vectordb.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Neo4j向量数据库操作实现
 * 基于Neo4j 5.x的向量索引功能
 * 将通用向量操作映射到Neo4j的节点和向量索引
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
public class Neo4jVectorDbOpsImpl implements VectorDbOps {

    private final Neo4jClient neo4jClient;
    private static final String DEFAULT_VECTOR_PROPERTY = "embedding";
    private static final String ID_PROPERTY = "vectorId";
    
    public Neo4jVectorDbOpsImpl(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    @Override
    public void createCollection(String collectionName, int dimension, String similarityMetric) {
        String indexName = getIndexName(collectionName);
        String cypher = String.format(
            "CREATE VECTOR INDEX %s IF NOT EXISTS FOR (n:`%s`) ON n.%s " +
            "OPTIONS {indexConfig: {`vector.dimensions`: %d, `vector.similarity_function`: '%s'}}",
            indexName, collectionName, DEFAULT_VECTOR_PROPERTY, dimension, similarityMetric
        );
        
        try {
            neo4jClient.query(cypher).run();
            log.info("成功创建向量集合: {}, 维度: {}, 相似度: {}", 
                collectionName, dimension, similarityMetric);
        } catch (Exception e) {
            log.error("创建向量集合失败: {}", collectionName, e);
            throw new RuntimeException("创建向量集合失败: " + collectionName, e);
        }
    }

    @Override
    public void dropCollection(String collectionName) {
        String indexName = getIndexName(collectionName);
        String cypher = String.format("DROP INDEX %s IF EXISTS", indexName);
        
        try {
            neo4jClient.query(cypher).run();
            log.info("成功删除向量集合: {}", collectionName);
        } catch (Exception e) {
            log.error("删除向量集合失败: {}", collectionName, e);
            throw new RuntimeException("删除向量集合失败: " + collectionName, e);
        }
    }

    @Override
    public boolean collectionExists(String collectionName) {
        String indexName = getIndexName(collectionName);
        String cypher = "SHOW INDEXES YIELD name WHERE name = $indexName";
        
        try {
            Collection<Map<String, Object>> result = neo4jClient.query(cypher)
                .bind(indexName).to("indexName")
                .fetch()
                .all();
            
            return !result.isEmpty();
        } catch (Exception e) {
            log.error("检查向量集合存在性失败: {}", collectionName, e);
            return false;
        }
    }

    @Override
    public String storeVector(String collectionName, String id, double[] vector, Map<String, Object> metadata) {
        Map<String, Object> params = new HashMap<>();
        if (metadata != null) {
            params.putAll(metadata);
        }
        params.put(ID_PROPERTY, id);
        params.put(DEFAULT_VECTOR_PROPERTY, Arrays.stream(vector).boxed().collect(Collectors.toList()));
        
        String cypher = String.format(
            "MERGE (n:`%s` {%s: $%s}) SET n = $props RETURN n.%s as vectorId",
            collectionName, ID_PROPERTY, ID_PROPERTY, ID_PROPERTY
        );
        
        try {
            Optional<String> vectorId = neo4jClient.query(cypher)
                .bind(id).to(ID_PROPERTY)
                .bind(params).to("props")
                .fetchAs(String.class)
                .mappedBy((typeSystem, record) -> record.get("vectorId").asString())
                .one();
            
            if (vectorId.isPresent()) {
                log.debug("成功存储向量: {} - {}", collectionName, id);
                return vectorId.get();
            } else {
                throw new RuntimeException("存储向量失败，未返回向量ID");
            }
        } catch (Exception e) {
            log.error("存储向量失败: {} - {}", collectionName, id, e);
            throw new RuntimeException("存储向量失败: " + collectionName + ":" + id, e);
        }
    }

    @Override
    public int batchStoreVectors(String collectionName, List<VectorData> vectors) {
        if (vectors == null || vectors.isEmpty()) {
            return 0;
        }
        
        List<Map<String, Object>> batchData = vectors.stream()
            .map(vectorData -> {
                Map<String, Object> params = new HashMap<>();
                if (vectorData.getMetadata() != null) {
                    params.putAll(vectorData.getMetadata());
                }
                params.put(ID_PROPERTY, vectorData.getId());
                params.put(DEFAULT_VECTOR_PROPERTY, 
                    Arrays.stream(vectorData.getVector()).boxed().collect(Collectors.toList()));
                return params;
            })
            .collect(Collectors.toList());
        
        String cypher = String.format(
            "UNWIND $batchData as data MERGE (n:`%s` {%s: data.%s}) SET n = data",
            collectionName, ID_PROPERTY, ID_PROPERTY
        );
        
        try {
            neo4jClient.query(cypher)
                .bind(batchData).to("batchData")
                .run();
            
            log.info("批量存储{}个向量到集合: {}", vectors.size(), collectionName);
            return vectors.size();
            
        } catch (Exception e) {
            log.error("批量存储向量失败: {}", collectionName, e);
            throw new RuntimeException("批量存储向量失败: " + collectionName, e);
        }
    }

    @Override
    public boolean updateVector(String collectionName, String id, double[] vector, Map<String, Object> metadata) {
        Map<String, Object> params = new HashMap<>();
        if (metadata != null) {
            params.putAll(metadata);
        }
        params.put(DEFAULT_VECTOR_PROPERTY, Arrays.stream(vector).boxed().collect(Collectors.toList()));
        
        String cypher = String.format(
            "MATCH (n:`%s`) WHERE n.%s = $id SET n += $props RETURN count(n) as updated",
            collectionName, ID_PROPERTY
        );
        
        try {
            Optional<Long> updated = neo4jClient.query(cypher)
                .bind(id).to("id")
                .bind(params).to("props")
                .fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get("updated").asLong())
                .one();
            
            return updated.isPresent() && updated.get() > 0;
        } catch (Exception e) {
            log.error("更新向量失败: {} - {}", collectionName, id, e);
            return false;
        }
    }

    @Override
    public VectorData getVector(String collectionName, String id) {
        String cypher = String.format(
            "MATCH (n:`%s`) WHERE n.%s = $id RETURN properties(n) as props",
            collectionName, ID_PROPERTY
        );
        
        try {
            Optional<Map<String, Object>> result = neo4jClient.query(cypher)
                .bind(id).to("id")
                .fetch()
                .one();
            
            if (result.isPresent()) {
                Map<String, Object> props = result.get();
                @SuppressWarnings("unchecked")
                Map<String, Object> allProps = (Map<String, Object>) props.get("props");
                
                // 提取向量数据
                double[] vector = extractVectorFromProperties(allProps, DEFAULT_VECTOR_PROPERTY);
                
                // 提取元数据（排除向量属性和ID属性）
                Map<String, Object> metadata = new HashMap<>(allProps);
                metadata.remove(DEFAULT_VECTOR_PROPERTY);
                metadata.remove(ID_PROPERTY);
                
                return new VectorData(id, vector, metadata);
            }
            
            return null;
        } catch (Exception e) {
            log.error("获取向量失败: {} - {}", collectionName, id, e);
            return null;
        }
    }

    @Override
    public boolean deleteVector(String collectionName, String id) {
        String cypher = String.format(
            "MATCH (n:`%s`) WHERE n.%s = $id DELETE n RETURN count(n) as deleted",
            collectionName, ID_PROPERTY
        );
        
        try {
            Optional<Long> deleted = neo4jClient.query(cypher)
                .bind(id).to("id")
                .fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get("deleted").asLong())
                .one();
            
            return deleted.isPresent() && deleted.get() > 0;
        } catch (Exception e) {
            log.error("删除向量失败: {} - {}", collectionName, id, e);
            return false;
        }
    }

    @Override
    public List<VectorSearchResult> similaritySearch(String collectionName, double[] queryVector, int topK, Double threshold) {
        String indexName = getIndexName(collectionName);
        List<Double> vectorList = Arrays.stream(queryVector).boxed().collect(Collectors.toList());
        
        String cypher = String.format(
            "CALL db.index.vector.queryNodes('%s', %d, $queryVector) " +
            "YIELD node, score " +
            "%s" +
            "RETURN node.%s as id, score, properties(node) as props",
            indexName, topK,
            threshold != null ? "WHERE score >= $threshold " : "",
            ID_PROPERTY
        );
        
        try {
            var queryBuilder = neo4jClient.query(cypher)
                .bind(vectorList).to("queryVector");
            
            if (threshold != null) {
                queryBuilder = queryBuilder.bind(threshold).to("threshold");
            }
            
            Collection<Map<String, Object>> results = queryBuilder
                .fetch()
                .all();
            
            return results.stream()
                .map(this::mapToVectorSearchResult)
                .collect(Collectors.toList());
                
        } catch (Exception e) {
            log.error("向量相似度搜索失败: {}", collectionName, e);
            throw new RuntimeException("向量相似度搜索失败: " + collectionName, e);
        }
    }

    @Override
    public List<VectorSearchResult> similaritySearch(String collectionName, double[] queryVector) {
        return similaritySearch(collectionName, queryVector, 10, null);
    }

    @Override
    public VectorSearchResult findMostSimilar(String collectionName, double[] queryVector, double threshold) {
        List<VectorSearchResult> results = similaritySearch(collectionName, queryVector, 1, threshold);
        return results.isEmpty() ? null : results.get(0);
    }

    @Override
    public boolean existsSimilarVector(String collectionName, double[] queryVector, double threshold) {
        VectorSearchResult result = findMostSimilar(collectionName, queryVector, threshold);
        return result != null;
    }

    @Override
    public List<VectorData> searchByMetadata(String collectionName, Map<String, Object> metadataFilter, int limit) {
        if (metadataFilter == null || metadataFilter.isEmpty()) {
            return Collections.emptyList();
        }
        
        StringBuilder whereClause = new StringBuilder();
        Map<String, Object> params = new HashMap<>();
        
        int paramIndex = 0;
        for (Map.Entry<String, Object> entry : metadataFilter.entrySet()) {
            if (whereClause.length() > 0) {
                whereClause.append(" AND ");
            }
            String paramName = "param" + paramIndex++;
            whereClause.append("n.").append(entry.getKey()).append(" = $").append(paramName);
            params.put(paramName, entry.getValue());
        }
        
        String cypher = String.format(
            "MATCH (n:`%s`) WHERE %s RETURN properties(n) as props LIMIT %d",
            collectionName, whereClause.toString(), limit
        );
        
        try {
            Collection<Map<String, Object>> results = neo4jClient.query(cypher)
                .bindAll(params)
                .fetch()
                .all();
            
            return results.stream()
                .map(data -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> props = (Map<String, Object>) data.get("props");
                    
                    String id = (String) props.get(ID_PROPERTY);
                    double[] vector = extractVectorFromProperties(props, DEFAULT_VECTOR_PROPERTY);
                    
                    Map<String, Object> metadata = new HashMap<>(props);
                    metadata.remove(DEFAULT_VECTOR_PROPERTY);
                    metadata.remove(ID_PROPERTY);
                    
                    return new VectorData(id, vector, metadata);
                })
                .collect(Collectors.toList());
                
        } catch (Exception e) {
            log.error("根据元数据搜索向量失败: {}", collectionName, e);
            return Collections.emptyList();
        }
    }

    @Override
    public long getVectorCount(String collectionName) {
        String cypher = String.format("MATCH (n:`%s`) RETURN count(n) as count", collectionName);
        
        try {
            Optional<Long> count = neo4jClient.query(cypher)
                .fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get("count").asLong())
                .one();
            
            return count.orElse(0L);
        } catch (Exception e) {
            log.error("获取向量数量失败: {}", collectionName, e);
            return 0L;
        }
    }

    @Override
    public void init(Map<String, Object> connectionConfig) {
        // Neo4j客户端通过Spring配置初始化，这里不需要额外操作
        log.info("Neo4j向量数据库操作已初始化");
    }

    @Override
    public void close() {
        // Neo4j客户端由Spring管理生命周期，这里不需要手动关闭
        log.info("Neo4j向量数据库操作已关闭");
    }

    /**
     * 生成索引名称
     */
    @Override
    public String getIndexName(String collectionName) {
        return collectionName + "_vector_idx";
    }

    /**
     * 将查询结果映射为VectorSearchResult
     */
    private VectorSearchResult mapToVectorSearchResult(Map<String, Object> data) {
        String id = (String) data.get("id");
        Double score = (Double) data.get("score");
        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) data.get("props");
        
        // 提取元数据（排除向量属性和ID属性）
        Map<String, Object> metadata = new HashMap<>(props);
        metadata.remove(DEFAULT_VECTOR_PROPERTY);
        metadata.remove(ID_PROPERTY);
        
        return new VectorSearchResult(id, score != null ? score : 0.0, metadata);
    }

    /**
     * 从属性中提取向量数据
     */
    private double[] extractVectorFromProperties(Map<String, Object> properties, String vectorProperty) {
        Object vectorObj = properties.get(vectorProperty);
        if (vectorObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Number> vectorList = (List<Number>) vectorObj;
            return vectorList.stream()
                .mapToDouble(Number::doubleValue)
                .toArray();
        }
        return new double[0];
    }
}