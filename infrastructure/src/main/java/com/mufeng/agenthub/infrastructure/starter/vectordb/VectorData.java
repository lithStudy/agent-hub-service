package com.mufeng.agenthub.infrastructure.starter.vectordb;

import java.util.HashMap;
import java.util.Map;

/**
 * 向量数据模型
 * 通用的向量数据表示，不依赖特定数据库概念
 *
 * @author System
 * @since 2025-09-28
 */
public class VectorData {

    /**
     * 向量ID（唯一标识）
     */
    private String id;

    /**
     * 向量数据
     */
    private double[] vector;

    /**
     * 元数据
     */
    private Map<String, Object> metadata;

    public VectorData() {
        this.metadata = new HashMap<>();
    }

    public VectorData(String id, double[] vector) {
        this.id = id;
        this.vector = vector;
        this.metadata = new HashMap<>();
    }

    public VectorData(String id, double[] vector, Map<String, Object> metadata) {
        this.id = id;
        this.vector = vector;
        this.metadata = metadata != null ? metadata : new HashMap<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double[] getVector() {
        return vector;
    }

    public void setVector(double[] vector) {
        this.vector = vector;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata != null ? metadata : new HashMap<>();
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
     * 设置元数据值
     *
     * @param key 元数据键
     * @param value 元数据值
     */
    public void setMetadata(String key, Object value) {
        if (metadata == null) {
            metadata = new HashMap<>();
        }
        metadata.put(key, value);
    }

    /**
     * 添加多个元数据
     *
     * @param additionalMetadata 要添加的元数据
     */
    public void addMetadata(Map<String, Object> additionalMetadata) {
        if (additionalMetadata != null) {
            if (metadata == null) {
                metadata = new HashMap<>();
            }
            metadata.putAll(additionalMetadata);
        }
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
     * 获取向量维度
     *
     * @return 向量维度
     */
    public int getDimension() {
        return vector != null ? vector.length : 0;
    }

    @Override
    public String toString() {
        return "VectorData{" +
                "id='" + id + '\'' +
                ", vectorDimension=" + getDimension() +
                ", metadata=" + metadata +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        VectorData that = (VectorData) o;
        return id != null ? id.equals(that.id) : that.id == null;
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}