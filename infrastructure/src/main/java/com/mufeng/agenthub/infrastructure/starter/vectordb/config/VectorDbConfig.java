package com.mufeng.agenthub.infrastructure.starter.vectordb.config;

import com.mufeng.agenthub.infrastructure.starter.vectordb.VectorDbOps;
import com.mufeng.agenthub.infrastructure.starter.vectordb.impl.Neo4jVectorDbOpsImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.neo4j.core.Neo4jClient;

import jakarta.annotation.PreDestroy;

/**
 * 向量数据库配置
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(VectorDbProperties.class)
@ConditionalOnProperty(prefix = "agenthub.vectordb", name = "enabled", havingValue = "true", matchIfMissing = true)
public class VectorDbConfig {

    private VectorDbOps vectorDbOps;

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "agenthub.vectordb", name = "type", havingValue = "neo4j", matchIfMissing = true)
    public VectorDbOps vectorDbOps(Neo4jClient neo4jClient, VectorDbProperties properties) {
        Neo4jVectorDbOpsImpl ops = new Neo4jVectorDbOpsImpl(neo4jClient);
        
        log.info("正在初始化向量数据库操作: type={}, dimension={}, similarity={}", 
            properties.getType(), properties.getDefaultDimension(), properties.getDefaultSimilarity());
        
        // 保存引用用于销毁时使用
        this.vectorDbOps = ops;
        
        return ops;
    }

    @PreDestroy
    public void destroy() {
        if (vectorDbOps != null) {
            log.info("正在关闭向量数据库连接...");
            vectorDbOps.close();
            log.info("向量数据库连接已关闭");
        }
    }
}
