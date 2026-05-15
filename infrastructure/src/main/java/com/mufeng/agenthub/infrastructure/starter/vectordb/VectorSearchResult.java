package com.mufeng.agenthub.infrastructure.starter.vectordb;

import java.util.Map;

/**
 * 向量搜索结果
 * 通用的向量搜索结果表示
 *
 * @author System
 * @since 2025-09-28
 */
public class VectorSearchResult {

    /**
     * 向量ID
     */
    private String id;

    /**
     * 相似度分数 (0-1之间，1表示完全相似)
     */
    private double score;

    /**
     * 元数据
     */
    private Map<String, Object> metadata;

    /**
     * 向量数据（可选，有些情况下不需要返回完整向量）
     */
    private double[] vector;

    public VectorSearchResult() {}

    public VectorSearchResult(String id, double score, Map<String, Object> metadata) {
        this.id = id;
        this.score = score;
        this.metadata = metadata;
    }

    public VectorSearchResult(String id, double score, Map<String, Object> metadata, double[] vector) {
        this.id = id;
        this.score = score;
        this.metadata = metadata;
        this.vector = vector;
    }

    /**
     * 从VectorData创建搜索结果
     *
     * @param vectorData 向量数据
     * @param score 相似度分数
     * @return 搜索结果
     */
    public static VectorSearchResult fromVectorData(VectorData vectorData, double score) {
        if (vectorData == null) {
            return null;
        }
        return new VectorSearchResult(vectorData.getId(), score, vectorData.getMetadata(), vectorData.getVector());
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public double[] getVector() {
        return vector;
    }

    public void setVector(double[] vector) {
        this.vector = vector;
    }

    /**
     * 获取指定元数据值
     *
     * @param key 元数据键
     * @return 元数据值
     */
    @SuppressWarnings("unchecked")
    public <T> T getMetadata(String key) {
        if (metadata == null) {
            return null;
        }
        return (T) metadata.get(key);
    }

    /**
     * 获取字符串类型的元数据值
     *
     * @param key 元数据键
     * @return 字符串值
     */
    public String getStringMetadata(String key) {
        Object value = getMetadata(key);
        return value != null ? value.toString() : null;
    }

    /**
     * 检查是否包含指定的元数据键
     *
     * @param key 元数据键
     * @return 是否包含
     */
    public boolean hasMetadata(String key) {
        return metadata != null && metadata.containsKey(key);
    }

    /**
     * 转换为VectorData
     *
     * @return VectorData对象
     */
    public VectorData toVectorData() {
        return new VectorData(id, vector, metadata);
    }

    /**
     * 获取向量维度
     *
     * @return 向量维度
     */
    public int getVectorDimension() {
        return vector != null ? vector.length : 0;
    }

    @Override
    public String toString() {
        return "VectorSearchResult{" +
                "id='" + id + '\'' +
                ", score=" + score +
                ", metadata=" + metadata +
                ", vectorDimension=" + getVectorDimension() +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        VectorSearchResult that = (VectorSearchResult) o;
        return id != null ? id.equals(that.id) : that.id == null;
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}
