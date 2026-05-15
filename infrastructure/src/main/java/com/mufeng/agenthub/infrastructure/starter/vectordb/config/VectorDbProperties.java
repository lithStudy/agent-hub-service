package com.mufeng.agenthub.infrastructure.starter.vectordb.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 向量数据库配置属性
 *
 * @author System
 * @since 2025-09-28
 */
@ConfigurationProperties(prefix = "agenthub.vectordb")
public class VectorDbProperties {

    /**
     * 向量数据库类型：neo4j, weaviate, pinecone等
     */
    private String type = "neo4j";

    /**
     * 是否启用向量功能
     */
    private boolean enabled = true;

    /**
     * 默认向量维度
     */
    private int defaultDimension = 128;

    /**
     * 默认相似度算法 (cosine, euclidean, dot)
     */
    private String defaultSimilarity = "cosine";

    /**
     * 默认向量属性名
     */
    private String defaultVectorProperty = "embedding";

    /**
     * 默认相似度阈值
     */
    private double defaultSimilarityThreshold = 0.9;

    /**
     * 批量操作大小
     */
    private int batchSize = 100;

    /**
     * 向量索引配置
     */
    private IndexConfig index = new IndexConfig();

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getDefaultDimension() {
        return defaultDimension;
    }

    public void setDefaultDimension(int defaultDimension) {
        this.defaultDimension = defaultDimension;
    }

    public String getDefaultSimilarity() {
        return defaultSimilarity;
    }

    public void setDefaultSimilarity(String defaultSimilarity) {
        this.defaultSimilarity = defaultSimilarity;
    }

    public String getDefaultVectorProperty() {
        return defaultVectorProperty;
    }

    public void setDefaultVectorProperty(String defaultVectorProperty) {
        this.defaultVectorProperty = defaultVectorProperty;
    }

    public double getDefaultSimilarityThreshold() {
        return defaultSimilarityThreshold;
    }

    public void setDefaultSimilarityThreshold(double defaultSimilarityThreshold) {
        this.defaultSimilarityThreshold = defaultSimilarityThreshold;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public IndexConfig getIndex() {
        return index;
    }

    public void setIndex(IndexConfig index) {
        this.index = index;
    }

    /**
     * 向量索引配置
     */
    public static class IndexConfig {
        
        /**
         * 是否自动创建索引
         */
        private boolean autoCreate = true;

        /**
         * 索引名称前缀
         */
        private String namePrefix = "vector_idx_";

        /**
         * 是否在启动时验证索引
         */
        private boolean validateOnStartup = true;

        public boolean isAutoCreate() {
            return autoCreate;
        }

        public void setAutoCreate(boolean autoCreate) {
            this.autoCreate = autoCreate;
        }

        public String getNamePrefix() {
            return namePrefix;
        }

        public void setNamePrefix(String namePrefix) {
            this.namePrefix = namePrefix;
        }

        public boolean isValidateOnStartup() {
            return validateOnStartup;
        }

        public void setValidateOnStartup(boolean validateOnStartup) {
            this.validateOnStartup = validateOnStartup;
        }
    }
}
