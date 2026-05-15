package com.mufeng.agenthub.infrastructure.mcp.config;

import com.mufeng.agenthub.infrastructure.mcp.McpProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(McpProperties.class)
public class McpConfiguration {
}
