package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionContext;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategy;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategyEnum;
import com.mufeng.agenthub.biz.service.hmschemegraph.KnowledgeGraphRepository;
import com.mufeng.agenthub.infrastructure.util.PromptReader;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Scoped LLM精确匹配策略
 * 仅处理scope=true的实体，使用LLM进行精确匹配
 * 
 * @author System
 * @since 2025-10-14
 */
@Slf4j
@Component
@Order(200)
public class ScopedLLMRefinementStrategy implements EntityExtractionStrategy {
    
    @Autowired
    @Qualifier("qWenMaxClient")
    private ChatClient qWenMaxClient;
    
    @Autowired
    private KnowledgeGraphRepository repository;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private static final String ENTITY_REFINEMENT_PROMPT_PATH = "hmschemegraph/实体精确匹配提示词.md";
    
    @Override
    public EntityExtractionStrategyEnum supports() {
        return EntityExtractionStrategyEnum.LLM_SCOPED_REFINEMENT;
    }
    
    @Override
    public void execute(EntityExtractionContext context) {
        try {
            Map<String, String> roughEntities =  context.getExtractedEntities();

            // 筛选出scope=true的实体
            Map<String, String> scopedEntities = roughEntities.entrySet().stream()
                .filter(entry -> isScopedEntity(entry.getValue(), context))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            
            log.info("发现{}个scope=true的实体需要精确匹配: {}", 
                scopedEntities.size(), scopedEntities);
            
            // 按类型分组
            Map<String, List<String>> entitiesByClass = new HashMap<>();
            for (Map.Entry<String, String> entry : scopedEntities.entrySet()) {
                entitiesByClass.computeIfAbsent(entry.getValue(), k -> new ArrayList<>())
                    .add(entry.getKey());
            }
            
            // 为每个类型查询候选节点
            Map<String, List<NodeCandidate>> candidatesByClass = new HashMap<>();
            for (String className : entitiesByClass.keySet()) {
                List<NodeCandidate> candidates = queryNodesByClass(className);
                if (!candidates.isEmpty()) {
                    candidatesByClass.put(className, candidates);
                    log.info("类 '{}' 查询到{}个候选节点", className, candidates.size());
                }
            }
            
            if (candidatesByClass.isEmpty()) {
                log.warn("没有查询到任何候选节点，跳过精确匹配");
                return;
            }
            
            // 构建精确匹配提示词
            String prompt = buildRefinementPrompt(context.getQueryText(), 
                candidatesByClass, scopedEntities);
            
            // 调用LLM进行精确匹配
            String response = callLLM(prompt);
            
            // 解析精确匹配结果
            Map<String, String> refined = parseRefinedEntities(response);

            //移除被重新提取过的原始实体
            for (Map.Entry<String, String> stringStringEntry : scopedEntities.entrySet()) {
                context.getExtractedEntities().remove(stringStringEntry.getKey());
            }
            // 添加到结果中
            context.getExtractedEntities().putAll(refined);
            
            log.info("精确匹配到{}个实体: {}", refined.size(), refined.keySet());
            
        } catch (Exception e) {
            log.error("精确匹配失败", e);
        }
    }
    
    @Override
    public int getOrder() {
        return 200;
    }
    
    /**
     * 判断是否为scope=true的实体
     */
    private boolean isScopedEntity(String className, EntityExtractionContext context) {
        SchemaDefinition schema = context.getSchemaLoader().getClassDefinition(className);
        return schema != null && schema.getMeta() != null
            && Boolean.TRUE.equals(schema.getMeta().getScope());
    }
    
    /**
     * 根据类型查询该类下的所有节点（包含名称和描述）
     */
    private List<NodeCandidate> queryNodesByClass(String className) {
        try {
            List<KnowledgeGraphRepository.NodeCandidateWithDesc> candidates = 
                repository.findNodeCandidatesWithDescByClass(className);
            
            return candidates.stream()
                .map(c -> new NodeCandidate(c.getName(), c.getDescription()))
                .filter(nc -> nc.getName() != null)
                .collect(Collectors.toList());
                
        } catch (Exception e) {
            log.error("查询类 '{}' 的节点失败", className, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * 构建精确匹配提示词（包含节点描述）
     */
    private String buildRefinementPrompt(String userQuery, 
                                         Map<String, List<NodeCandidate>> candidatesByClass,
                                         Map<String, String> scopedEntities) {
        String template = PromptReader.readPrompt(ENTITY_REFINEMENT_PROMPT_PATH);
        
        // 构建候选节点信息（包含名称和描述）
        StringBuilder candidatesText = new StringBuilder();
        for (Map.Entry<String, List<NodeCandidate>> entry : candidatesByClass.entrySet()) {
            candidatesText.append("### ").append(entry.getKey()).append("\n");
            candidatesText.append("候选节点:\n");
            
            for (NodeCandidate candidate : entry.getValue()) {
                candidatesText.append("- **").append(candidate.getName()).append("**");
                if (candidate.getDescription() != null && !candidate.getDescription().trim().isEmpty()) {
                    candidatesText.append(": ").append(candidate.getDescription());
                }
                candidatesText.append("\n");
            }
            candidatesText.append("\n");
        }
        
        // 构建用户提到的信息摘要
        StringBuilder mentionedInfo = new StringBuilder();
        for (Map.Entry<String, String> entry : scopedEntities.entrySet()) {
            mentionedInfo.append("- ").append(entry.getKey())
                        .append(" (类型: ").append(entry.getValue()).append(")\n");
        }
        
        return template
            .replace("{userQuery}", userQuery)
            .replace("{candidateNodes}", candidatesText.toString())
            .replace("{mentionedInfo}", mentionedInfo.toString());
    }
    
    /**
     * 调用LLM
     */
    private String callLLM(String prompt) {
        try {
            log.debug("调用LLM进行精确匹配");
            
            StringBuilder responseBuilder = new StringBuilder();
            
            qWenMaxClient.prompt()
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
                        responseBuilder.append(content);
                        log.info("ScopedLLMRefinementStrategy llm：{}",content);
                    }
                })
                .blockLast();
            
            String response = responseBuilder.toString();
            log.info("LLM精确匹配响应: {}", response);
            
            return response;
            
        } catch (Exception e) {
            log.error("调用LLM失败", e);
            throw new RuntimeException("LLM调用失败", e);
        }
    }
    
    /**
     * 解析精确匹配结果
     */
    private Map<String, String> parseRefinedEntities(String response) {
        try {
            // 提取JSON内容
            String jsonContent = extractJsonFromResponse(response);
            
            // 解析JSON
            List<Map<String, Object>> rawEntities = objectMapper.readValue(jsonContent,
                new TypeReference<List<Map<String, Object>>>() {});
            
            // 转换为Map
            Map<String, String> result = new HashMap<>();
            for (Map<String, Object> rawEntity : rawEntities) {
                String actualNodeName = (String) rawEntity.get("actualNodeName");
                String className = (String) rawEntity.get("className");
                
                if (actualNodeName != null && !actualNodeName.trim().isEmpty()) {
                    result.put(actualNodeName, className);
                    
                    String mentionedText = (String) rawEntity.get("mentionedText");
                    log.info("精确匹配: '{}' -> '{}' (类型:{})", 
                        mentionedText, actualNodeName, className);
                }
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("解析精确匹配结果失败", e);
            return new HashMap<>();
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
    
    /**
     * 候选节点（包含名称和描述）
     */
    @Data
    public static class NodeCandidate {
        private String name;
        private String description;
        
        public NodeCandidate(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }
}

