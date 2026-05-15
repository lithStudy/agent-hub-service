package com.mufeng.agenthub.biz.service.knowledgegraphschema.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 健康管理方案向量配置
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
@Configuration
@ConfigurationProperties(prefix = "agenthub.hmscheme.vector")
public class VectorConfig {

    /**
     * 向量维度 - text-embedding-v4模型默认1024维
     */
    private int dimension = 1024;

    /**
     * 相似度算法 (cosine, euclidean, dot)
     */
    private String similarityFunction = "cosine";

    /**
     * 相似度阈值
     */
    private double similarityThreshold = 0.95;

    /**
     * 向量属性名
     */
    private String vectorProperty = "embedding";

    /**
     * 是否自动创建向量索引
     */
    private boolean autoCreateIndex = true;

    public int getDimension() {
        return dimension;
    }

    public void setDimension(int dimension) {
        this.dimension = dimension;
    }

    public String getSimilarityFunction() {
        return similarityFunction;
    }

    public void setSimilarityFunction(String similarityFunction) {
        this.similarityFunction = similarityFunction;
    }

    public double getSimilarityThreshold() {
        return similarityThreshold;
    }

    public void setSimilarityThreshold(double similarityThreshold) {
        this.similarityThreshold = similarityThreshold;
    }

    public String getVectorProperty() {
        return vectorProperty;
    }

    public void setVectorProperty(String vectorProperty) {
        this.vectorProperty = vectorProperty;
    }

    public boolean isAutoCreateIndex() {
        return autoCreateIndex;
    }

    public void setAutoCreateIndex(boolean autoCreateIndex) {
        this.autoCreateIndex = autoCreateIndex;
    }

}
