package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionContext;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategy;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategyEnum;
import com.mufeng.agenthub.infrastructure.util.PromptReader;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * LLM粗提取策略
 * 使用LLM从查询文本中粗略提取实体及其类型
 * 
 * @author System
 * @since 2025-10-14
 */
@Slf4j
@Component
@Order(100)
public class LLMRoughExtractionStrategy implements EntityExtractionStrategy {
    
    @Autowired
    @Qualifier("qWenMaxClient")
    private ChatClient qWenMaxClient;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private static final String ENTITY_EXTRACTION_PROMPT_PATH = "hmschemegraph/实体提取提示词.md";
    
    @Override
    public EntityExtractionStrategyEnum supports() {
        return EntityExtractionStrategyEnum.LLM_ROUGH;
    }
    
    @Override
    public void execute(EntityExtractionContext context) {
        try {
            // 调用LLM粗提取，直接返回Map<String, String>
            Map<String, String> roughEntities = extractRoughEntities(context);
            context.setExtractedEntities(roughEntities);
            log.info("LLM粗提取到{}个实体: {}", roughEntities.size(), roughEntities.keySet());
        } catch (Exception e) {
            log.error("LLM粗提取失败", e);
        }
    }
    
    @Override
    public int getOrder() {
        return 100;
    }
    
    /**
     * 执行LLM粗提取
     */
    private Map<String, String> extractRoughEntities(EntityExtractionContext context) {
        try {
            // 1. 构建提示词
            String prompt = buildPrompt(context);
            
            // 2. 调用LLM
            String response = callLLM(prompt);
            
            // 3. 解析JSON响应（格式：[{entityName, className}]）
            String jsonContent = extractJsonFromResponse(response);
            List<Map<String, Object>> rawEntities = objectMapper.readValue(jsonContent,
                new TypeReference<List<Map<String, Object>>>() {});
            
            // 4. 转换为Map并验证类是否存在
            Map<String, String> result = new HashMap<>();
            for (Map<String, Object> raw : rawEntities) {
                String entityName = (String) raw.get("entityName");
                String className = (String) raw.get("className");
                
                if (context.getSchemaLoader().classExists(className)) {
                    result.put(entityName, className);
                } else {
                    log.warn("提取的类 '{}' 不存在于schema中，跳过实体 '{}'", className, entityName);
                }
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("粗提取解析失败", e);
            return new HashMap<>();
        }
    }
    
    /**
     * 构建实体提取提示词
     */
    private String buildPrompt(EntityExtractionContext context) {
        String template = PromptReader.readPrompt(ENTITY_EXTRACTION_PROMPT_PATH);
        
        // 获取所有类定义
        Map<String, SchemaDefinition> allClasses = context.getSchemaLoader().getAllClassDefinitions();
        
        // 如果指定了起点节点类型，则只显示这些类型的类定义
        if (context.getStartNodeTypes() != null && !context.getStartNodeTypes().isEmpty()) {
            allClasses = filterClassesByStartNodeTypes(allClasses, context.getStartNodeTypes());
            log.info("根据起点节点类型限制，只显示{}个类定义: {}", allClasses.size(), context.getStartNodeTypes());
        }
        
        // 构建类定义字符串，标注scope信息
        StringBuilder classDefinitions = new StringBuilder();
        for (Map.Entry<String, SchemaDefinition> entry : allClasses.entrySet()) {
            String className = entry.getKey();
            SchemaDefinition definition = entry.getValue();
            
            classDefinitions.append("### ").append(className);
            
            // 标注类型
            if (definition.getMeta() != null && Boolean.TRUE.equals(definition.getMeta().getScope())) {
                classDefinitions.append(" [值类型]");
            } else {
                classDefinitions.append(" [实体类型]");
            }
            
            classDefinitions.append("\n");
            classDefinitions.append("描述: ").append(definition.getMeta().getDescription()).append("\n\n");
        }
        
        // 替换模板变量
        return template
            .replace("{userQuery}", context.getQueryText())
            .replace("{classDefinitions}", classDefinitions.toString());
    }
    
    /**
     * 根据起点节点类型过滤类定义
     */
    private Map<String, SchemaDefinition> filterClassesByStartNodeTypes(
            Map<String, SchemaDefinition> allClasses, 
            List<String> startNodeTypes) {
        
        Map<String, SchemaDefinition> filteredClasses = new HashMap<>();
        for (String nodeType : startNodeTypes) {
            if (allClasses.containsKey(nodeType)) {
                filteredClasses.put(nodeType, allClasses.get(nodeType));
            } else {
                log.warn("起点节点类型 '{}' 不存在于schema中", nodeType);
            }
        }
        return filteredClasses;
    }
    
    /**
     * 调用LLM
     */
    private String callLLM(String prompt) {
        try {
            log.debug("调用LLM进行粗提取");
            
            StringBuilder responseBuilder = new StringBuilder();
            
            qWenMaxClient.prompt().advisors(new SimpleLoggerAdvisor())
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
//                        log.info("llmRoughExtractionStrategy llm out:{}",content);
                        responseBuilder.append(content);
                    }
                })
                .blockLast();
            
            String response = responseBuilder.toString();
//            log.info("LLM粗提取响应: {}", response);
            
            return response;
            
        } catch (Exception e) {
            log.error("调用LLM失败", e);
            throw new RuntimeException("LLM调用失败", e);
        }
    }
    
    /**
     * 从响应中提取JSON内容
     */
    private String extractJsonFromResponse(String response) {
        // 查找```json标记
        int startIndex = response.indexOf("```json");
        int endIndex = response.lastIndexOf("```");
        
        if (startIndex != -1 && endIndex > startIndex) {
            return response.substring(startIndex + 7, endIndex).trim();
        }
        
        // 尝试直接解析
        response = response.trim();
        if (response.startsWith("[") || response.startsWith("{")) {
            return response;
        }
        
        throw new RuntimeException("无法从响应中提取JSON内容");
    }
}

