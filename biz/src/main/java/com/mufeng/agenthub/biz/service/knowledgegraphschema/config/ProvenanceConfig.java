package com.mufeng.agenthub.biz.service.knowledgegraphschema.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

/**
 * 知识溯源配置
 *
 * @author System
 * @since 2025-11-28
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "agenthub.provenance")
public class ProvenanceConfig {
    
    /**
     * AI审核时自动联网搜索知识溯源开关
     */
    private boolean autoWebSearchEnabled = true;
    
    /**
     * 知识溯源相关度阈值（1-10），低于此阈值的关联不会被采纳
     */
    private BigDecimal relevanceThreshold = new BigDecimal("6.0");
    
    /**
     * 自动关联的最大知识来源数量
     */
    private int maxAutoLinks = 2;
    
    /**
     * 未找到知识溯源时是否自动拒绝审核
     */
    private boolean rejectWithoutProvenance = true;
}

