package com.mufeng.agenthub.infrastructure.starter.vectordb;

import java.util.List;
import java.util.Map;

/**
 * 向量数据库操作接口
 * 提供通用的向量存储、查询和相似度搜索功能
 * 
 * 这是一个通用抽象层，不依赖于特定数据库的概念（如Neo4j的节点）
 *
 * @author System
 * @since 2025-09-28
 */
public interface VectorDbOps {

    /**
     * 创建向量集合/索引
     *
     * @param collectionName 集合名称
     * @param dimension 向量维度
     * @param similarityMetric 相似度算法 (cosine, euclidean, dot)
     */
    void createCollection(String collectionName, int dimension, String similarityMetric);

    /**
     * 删除向量集合/索引
     *
     * @param collectionName 集合名称
     */
    void dropCollection(String collectionName);

    /**
     * 检查向量集合是否存在
     *
     * @param collectionName 集合名称
     * @return 是否存在
     */
    boolean collectionExists(String collectionName);

    /**
     * 存储向量数据
     *
     * @param collectionName 集合名称
     * @param id 向量ID（唯一标识）
     * @param vector 向量数据
     * @param metadata 元数据
     * @return 存储成功的向量ID
     */
    String storeVector(String collectionName, String id, double[] vector, Map<String, Object> metadata);

    /**
     * 批量存储向量数据
     *
     * @param collectionName 集合名称
     * @param vectors 向量数据列表
     * @return 成功存储的向量数量
     */
    int batchStoreVectors(String collectionName, List<VectorData> vectors);

    /**
     * 更新向量数据
     *
     * @param collectionName 集合名称
     * @param id 向量ID
     * @param vector 新的向量数据
     * @param metadata 新的元数据
     * @return 是否更新成功
     */
    boolean updateVector(String collectionName, String id, double[] vector, Map<String, Object> metadata);

    /**
     * 获取向量数据
     *
     * @param collectionName 集合名称
     * @param id 向量ID
     * @return 向量数据，如果不存在返回null
     */
    VectorData getVector(String collectionName, String id);

    /**
     * 删除向量数据
     *
     * @param collectionName 集合名称
     * @param id 向量ID
     * @return 是否删除成功
     */
    boolean deleteVector(String collectionName, String id);

    /**
     * 向量相似度搜索
     *
     * @param collectionName 集合名称
     * @param queryVector 查询向量
     * @param topK 返回最相似的K个结果
     * @param threshold 相似度阈值 (可选，null表示不限制)
     * @return 搜索结果列表
     */
    List<VectorSearchResult> similaritySearch(String collectionName, double[] queryVector, int topK, Double threshold);

    /**
     * 向量相似度搜索（默认返回前10个结果）
     *
     * @param collectionName 集合名称
     * @param queryVector 查询向量
     * @return 搜索结果列表
     */
    List<VectorSearchResult> similaritySearch(String collectionName, double[] queryVector);

    /**
     * 查找最相似的单个向量
     *
     * @param collectionName 集合名称
     * @param queryVector 查询向量
     * @param threshold 相似度阈值
     * @return 最相似的结果，如果没有满足阈值的则返回null
     */
    VectorSearchResult findMostSimilar(String collectionName, double[] queryVector, double threshold);

    /**
     * 检查是否存在相似向量
     *
     * @param collectionName 集合名称
     * @param queryVector 查询向量
     * @param threshold 相似度阈值
     * @return 是否存在相似向量
     */
    boolean existsSimilarVector(String collectionName, double[] queryVector, double threshold);

    /**
     * 根据元数据条件搜索向量
     *
     * @param collectionName 集合名称
     * @param metadataFilter 元数据过滤条件
     * @param limit 返回结果数量限制
     * @return 匹配的向量数据列表
     */
    List<VectorData> searchByMetadata(String collectionName, Map<String, Object> metadataFilter, int limit);

    /**
     * 获取集合中的向量数量
     *
     * @param collectionName 集合名称
     * @return 向量数量
     */
    long getVectorCount(String collectionName);

    /**
     * 初始化连接
     *
     * @param connectionConfig 连接配置
     */
    void init(Map<String, Object> connectionConfig);

    /**
     * 关闭连接
     */
    void close();

    /**
     * 获取索引名
     * @param collectionName
     * @return
     */
    String getIndexName(String collectionName);
}
