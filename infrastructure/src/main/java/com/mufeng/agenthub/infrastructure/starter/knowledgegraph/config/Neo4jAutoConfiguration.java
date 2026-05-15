package com.mufeng.agenthub.infrastructure.starter.knowledgegraph.config;

import lombok.extern.slf4j.Slf4j;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.data.neo4j.core.Neo4jTemplate;
import org.springframework.data.neo4j.core.transaction.Neo4jTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Neo4j自动配置类
 * 负责配置Neo4j驱动和客户端
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
@Configuration
@ConditionalOnClass(Driver.class)
@ConditionalOnProperty(prefix = "agenthub.knowledgegraph", name = "type", havingValue = "neo4j", matchIfMissing = true)
@EnableConfigurationProperties(KnowledgeGraphProperties.class)
public class Neo4jAutoConfiguration {
    
    /**
     * 配置Neo4j驱动
     */
    @Bean
    @ConditionalOnMissingBean
    public Driver neo4jDriver(KnowledgeGraphProperties properties) {
        log.info("正在创建Neo4j驱动连接: {}", properties.getUri());
        
        return GraphDatabase.driver(
            properties.getUri(),
            AuthTokens.basic(properties.getUsername(), properties.getPassword())
        );
    }
    
    /**
     * 配置Neo4j客户端
     */
    @Bean
    @ConditionalOnMissingBean
    public Neo4jClient neo4jClient(Driver driver) {
        log.info("正在创建Neo4j客户端");
        return Neo4jClient.create(driver);
    }
    
    /**
     * 配置Neo4j模板
     */
    @Bean
    @ConditionalOnMissingBean
    public Neo4jTemplate neo4jTemplate(Neo4jClient neo4jClient) {
        log.info("正在创建Neo4j模板");
        return new Neo4jTemplate(neo4jClient);
    }
    
    /**
     * 配置Neo4j事务管理器
     */
    @Bean
    @ConditionalOnMissingBean
    public PlatformTransactionManager neo4jTransactionManager(Driver driver) {
        log.info("正在创建Neo4j事务管理器");
        return new Neo4jTransactionManager(driver);
    }
    
    /**
     * 配置事务模板
     */
    @Bean
    @ConditionalOnMissingBean
    public TransactionTemplate transactionTemplate(PlatformTransactionManager transactionManager) {
        log.info("正在创建事务模板");
        return new TransactionTemplate(transactionManager);
    }
}


