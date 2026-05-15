package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.impl;

import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionContext;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategy;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategyEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * JSON直接提取策略
 * 用户通过queryText直接提供JSON结构的类和实体，此策略将其转换为extractedEntities结构
 * 
 * @author System
 * @since 2025-10-14
 */
@Slf4j
@Component
@Order(50)
public class JsonDirectExtractionStrategy implements EntityExtractionStrategy {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public EntityExtractionStrategyEnum supports() {
        return EntityExtractionStrategyEnum.JSON_DIRECT_EXTRACTION;
    }
    
    @Override
    public void execute(EntityExtractionContext context) {
        try {
            log.info("开始执行JSON直接提取策略，查询文本: {}", context.getQueryText());
            
            // 解析用户提供的JSON结构
            Map<String, String> extractedEntities = parseJsonEntities(context.getQueryText(), context);
            
            if (!extractedEntities.isEmpty()) {
                context.setExtractedEntities(extractedEntities);
                log.info("JSON直接提取到{}个实体: {}", extractedEntities.size(), extractedEntities.keySet());
            } else {
                log.warn("JSON直接提取未找到有效实体");
            }
            
        } catch (Exception e) {
            log.error("JSON直接提取失败", e);
        }

    }
    
    @Override
    public int getOrder() {
        return 50;
    }
    
    /**
     * 解析用户提供的JSON结构
     * 期望格式：[{"类名": "实体名1、实体名2"}]
     */
    private Map<String, String> parseJsonEntities(String queryText, EntityExtractionContext context) {
        try {
            // 尝试从查询文本中提取JSON
            String jsonContent = extractJsonFromQuery(queryText);
            
            if (jsonContent == null || jsonContent.trim().isEmpty()) {
                log.warn("查询文本中未找到有效的JSON内容");
                return new HashMap<>();
            }
            Map<String,String> rawEntities = JSON.parseObject(jsonContent, Map.class);
            // 转换为Map并验证类是否存在
            Map<String, String> result = new HashMap<>();
            for (Map.Entry<String, String> entityTemp : rawEntities.entrySet()) {
                if (context.getSchemaLoader().classExists(entityTemp.getKey())) {
                    String[] split = entityTemp.getValue().split(",");
                    if (split.length <= 1) {
                        split = entityTemp.getValue().split("、");
                    }
                    if (split.length <= 1) {
                        split = entityTemp.getValue().split("，");
                    }
                    for (String s : split) {
                        result.put(s, entityTemp.getKey());
                    }
                }
            }
            return result;
            
        } catch (Exception e) {
            log.error("解析JSON实体失败", e);
            return new HashMap<>();
        }
    }
    
    /**
     * 从查询文本中提取JSON内容
     * 支持多种格式：
     * 1. 纯JSON数组
     * 2. 包含在```json标记中的JSON
     * 3. 包含在```标记中的JSON
     */
    private String extractJsonFromQuery(String queryText) {
        if (queryText == null || queryText.trim().isEmpty()) {
            return null;
        }
        
        String text = queryText.trim();
        
        // 尝试查找```json标记
        int jsonStart = text.indexOf("```json");
        if (jsonStart != -1) {
            int jsonEnd = text.indexOf("```", jsonStart + 7);
            if (jsonEnd > jsonStart) {
                return text.substring(jsonStart + 7, jsonEnd).trim();
            }
        }
        
        // 尝试查找```标记
        int codeStart = text.indexOf("```");
        if (codeStart != -1) {
            int codeEnd = text.indexOf("```", codeStart + 3);
            if (codeEnd > codeStart) {
                String content = text.substring(codeStart + 3, codeEnd).trim();
                // 检查是否是JSON格式
                if (content.startsWith("[") || content.startsWith("{")) {
                    return content;
                }
            }
        }
        
        // 检查是否直接是JSON格式
        if (text.startsWith("[") || text.startsWith("{")) {
            return text;
        }
        
        // 尝试查找JSON数组模式
        int arrayStart = text.indexOf("[");
        int arrayEnd = text.lastIndexOf("]");
        if (arrayStart != -1 && arrayEnd > arrayStart) {
            return text.substring(arrayStart, arrayEnd + 1);
        }
        
        return null;
    }
}
