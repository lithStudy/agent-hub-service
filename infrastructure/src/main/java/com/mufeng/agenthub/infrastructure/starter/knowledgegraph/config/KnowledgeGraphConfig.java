package com.mufeng.agenthub.infrastructure.starter.knowledgegraph.config;

import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.impl.Neo4jKnowledgeGraphOpsImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.annotation.PreDestroy;

/**
 * 知识图谱配置
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(value = {KnowledgeGraphProperties.class})
@Import(Neo4jAutoConfiguration.class)
public class KnowledgeGraphConfig {
    
    private KnowledgeGraphOps knowledgeGraphOps;

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "agenthub.knowledgegraph", name = "type", havingValue = "neo4j", matchIfMissing = true)
    public KnowledgeGraphOps knowledgeGraphOps(Neo4jClient neo4jClient,
                                             TransactionTemplate transactionTemplate,
                                             KnowledgeGraphProperties properties) {
        Neo4jKnowledgeGraphOpsImpl ops = new Neo4jKnowledgeGraphOpsImpl(properties, neo4jClient, transactionTemplate);
        
        // 自动初始化连接
        log.info("正在初始化Neo4j知识图谱连接...");
        ops.init(properties.getUri(), properties.getUsername(), properties.getPassword());
        log.info("Neo4j知识图谱连接初始化完成: {}", properties.getUri());
        
        // 保存引用用于销毁时使用
        this.knowledgeGraphOps = ops;
        
        return ops;
    }
    
    @PreDestroy
    public void destroy() {
        if (knowledgeGraphOps != null) {
            log.info("正在关闭Neo4j知识图谱连接...");
            knowledgeGraphOps.close();
            log.info("Neo4j知识图谱连接已关闭");
        }
    }
}
