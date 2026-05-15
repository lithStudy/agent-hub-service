package com.mufeng.agenthub.infrastructure.starter.knowledgegraph.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 知识图谱配置属性
 *
 * @author System
 * @since 2025-09-28
 */
@ConfigurationProperties(prefix = "agenthub.knowledgegraph")
public class KnowledgeGraphProperties {
    
    /**
     * 图谱类型：neo4j, arangodb, janusgraph等
     */
    private String type = "neo4j";
    
    /**
     * 连接URI
     */
    private String uri = "bolt://localhost:7687";
    
    /**
     * 用户名
     */
    private String username = "neo4j";
    
    /**
     * 密码
     */
    private String password = "password";
    
    /**
     * 连接池最大连接数
     */
    private int maxConnectionPoolSize = 50;
    
    /**
     * 连接超时时间（毫秒）
     */
    private int connectionTimeoutMs = 30000;
    
    /**
     * 最大事务重试次数
     */
    private int maxTransactionRetryTime = 3;
    
    public String getType() {
        return type;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public String getUri() {
        return uri;
    }
    
    public void setUri(String uri) {
        this.uri = uri;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
    
    public int getMaxConnectionPoolSize() {
        return maxConnectionPoolSize;
    }
    
    public void setMaxConnectionPoolSize(int maxConnectionPoolSize) {
        this.maxConnectionPoolSize = maxConnectionPoolSize;
    }
    
    public int getConnectionTimeoutMs() {
        return connectionTimeoutMs;
    }
    
    public void setConnectionTimeoutMs(int connectionTimeoutMs) {
        this.connectionTimeoutMs = connectionTimeoutMs;
    }
    
    public int getMaxTransactionRetryTime() {
        return maxTransactionRetryTime;
    }
    
    public void setMaxTransactionRetryTime(int maxTransactionRetryTime) {
        this.maxTransactionRetryTime = maxTransactionRetryTime;
    }
}
