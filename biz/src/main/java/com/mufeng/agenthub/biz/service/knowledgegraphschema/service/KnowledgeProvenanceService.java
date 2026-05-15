package com.mufeng.agenthub.biz.service.knowledgegraphschema.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.DataSourcePO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceSourceMappingPO;
import com.mufeng.agenthub.biz.service.hmschemegraph.DataSourceService;
import com.mufeng.agenthub.biz.service.hmschemegraph.InstanceSourceMappingService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 知识溯源服务
 * 提供从文件或网络搜索知识依据，并建立实例与来源的关联
 *
 * @author System
 * @since 2025-11-28
 */
@Slf4j
@Service
public class KnowledgeProvenanceService {
    
    @Autowired
    @Qualifier("qWenMaxClient")
    private ChatClient qWenMaxClient;
    
    @Autowired
    @Qualifier("qWenMaxWebSearchClient")
    private ChatClient qWenMaxWebSearchClient;
    
    @Autowired
    private DataSourceService dataSourceService;
    
    @Autowired
    private InstanceSourceMappingService instanceSourceMappingService;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 从文件内容中搜索支持实例的依据
     *
     * @param instanceType 实例类型（node/relationship）
     * @param instanceDesc 实例描述（用于搜索）
     * @param fileContent 文件内容
     * @param fileName 文件名
     * @return 搜索结果列表
     */
    public List<ProvenanceSearchResult> searchFromFile(String instanceType, String instanceDesc, 
            String fileContent, String fileName) {
        log.info("从文件中搜索依据 - 实例类型: {}, 实例描述: {}, 文件名: {}", instanceType, instanceDesc, fileName);
        
        String prompt = buildFileSearchPrompt(instanceDesc, fileContent);
        
        try {
            StringBuilder responseBuilder = new StringBuilder();
            
            qWenMaxClient.prompt()
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
                        responseBuilder.append(content);
                    }
                })
                .blockLast();
            
            String response = responseBuilder.toString();
            log.info("文件搜索LLM响应: {}", response);
            
            List<ProvenanceSearchResult> results = parseSearchResults(response, fileName, 
                    InstanceSourceMappingPO.SEARCH_FILE_UPLOAD);
            
            log.info("从文件中找到 {} 条相关依据", results.size());
            return results;
            
        } catch (Exception e) {
            log.error("从文件搜索依据失败", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * 联网搜索支持实例的依据
     *
     * @param instanceType 实例类型（node/relationship）
     * @param instanceDesc 实例描述（用于搜索）
     * @return 搜索结果列表
     */
    public List<ProvenanceSearchResult> searchFromWeb(String instanceType, String instanceDesc) {
        log.info("联网搜索依据 - 实例类型: {}, 实例描述: {}", instanceType, instanceDesc);
        
        String prompt = buildWebSearchPrompt(instanceDesc);
        
        try {
            StringBuilder responseBuilder = new StringBuilder();
            
            // 使用启用了联网搜索的客户端
            qWenMaxWebSearchClient.prompt()
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
                        responseBuilder.append(content);
                    }
                })
                .blockLast();
            
            String response = responseBuilder.toString();
            log.info("联网搜索LLM响应: {}", response);
            
            List<ProvenanceSearchResult> results = parseSearchResults(response, null, 
                    InstanceSourceMappingPO.SEARCH_WEB_SEARCH);
            
            log.info("联网搜索找到 {} 条相关依据", results.size());
            return results;
            
        } catch (Exception e) {
            log.error("联网搜索依据失败", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * 保存知识溯源记录
     *
     * @param instanceType 实例类型
     * @param instanceId 实例标识
     * @param searchResult 搜索结果
     * @return 保存的映射ID
     */
    @Transactional(rollbackFor = Exception.class)
    public String saveProvenance(String instanceType, String instanceId, ProvenanceSearchResult searchResult) {
        log.info("保存知识溯源记录 - 实例类型: {}, 实例ID: {}", instanceType, instanceId);
        
        // 1. 创建或获取数据来源
        String sourceId = createOrGetDataSource(searchResult);
        
        // 2. 创建实例-来源关联
        InstanceSourceMappingPO mapping = InstanceSourceMappingPO.builder()
                .instanceType(instanceType)
                .instanceId(instanceId)
                .sourceId(sourceId)
                .evidenceSummary(searchResult.getSummary())
                .evidenceContent(searchResult.getContent())
                .searchType(searchResult.getSearchType())
                .relevanceScore(searchResult.getRelevanceScore())
                .build();
        
        String mappingId = instanceSourceMappingService.createOrUpdate(mapping);
        
        log.info("知识溯源记录保存成功 - 映射ID: {}, 来源ID: {}", mappingId, sourceId);
        return mappingId;
    }
    
    /**
     * 保存节点实例的知识溯源记录
     */
    @Transactional(rollbackFor = Exception.class)
    public String saveNodeProvenance(String className, String instanceName, ProvenanceSearchResult searchResult) {
        String instanceId = InstanceSourceMappingPO.buildNodeInstanceId(className, instanceName);
        return saveProvenance(InstanceSourceMappingPO.TYPE_NODE, instanceId, searchResult);
    }
    
    /**
     * 保存关系实例的知识溯源记录
     */
    @Transactional(rollbackFor = Exception.class)
    public String saveRelationshipProvenance(String startClass, String endClass, String relationshipType,
            String startInstance, String endInstance, ProvenanceSearchResult searchResult) {
        String instanceId = InstanceSourceMappingPO.buildRelationshipInstanceId(
                startClass, endClass, relationshipType, startInstance, endInstance);
        return saveProvenance(InstanceSourceMappingPO.TYPE_RELATIONSHIP, instanceId, searchResult);
    }
    
    /**
     * 查询节点实例的所有溯源记录
     */
    public List<ProvenanceRecord> getNodeProvenanceRecords(String className, String instanceName) {
        List<InstanceSourceMappingPO> mappings = instanceSourceMappingService.getByNodeInstance(className, instanceName);
        return convertToRecords(mappings);
    }
    
    /**
     * 查询关系实例的所有溯源记录
     */
    public List<ProvenanceRecord> getRelationshipProvenanceRecords(String startClass, String endClass,
            String relationshipType, String startInstance, String endInstance) {
        List<InstanceSourceMappingPO> mappings = instanceSourceMappingService.getByRelationshipInstance(
                startClass, endClass, relationshipType, startInstance, endInstance);
        return convertToRecords(mappings);
    }
    
    /**
     * 删除溯源记录
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteProvenance(String mappingId) {
        return instanceSourceMappingService.deleteById(mappingId) > 0;
    }
    
    /**
     * 检查关系实例是否有关联的知识溯源记录
     *
     * @param startClass 起始类名
     * @param endClass 目标类名
     * @param relationshipType 关系类型
     * @param startInstance 起始实例名
     * @param endInstance 目标实例名
     * @return true-有关联的知识溯源记录，false-没有
     */
    public boolean hasRelationshipProvenance(String startClass, String endClass,
            String relationshipType, String startInstance, String endInstance) {
        List<InstanceSourceMappingPO> mappings = instanceSourceMappingService.getByRelationshipInstance(
                startClass, endClass, relationshipType, startInstance, endInstance);
        return mappings != null && !mappings.isEmpty();
    }
    
    /**
     * 获取关系实例的知识溯源记录数量
     *
     * @param startClass 起始类名
     * @param endClass 目标类名
     * @param relationshipType 关系类型
     * @param startInstance 起始实例名
     * @param endInstance 目标实例名
     * @return 关联的知识溯源记录数量
     */
    public int getRelationshipProvenanceCount(String startClass, String endClass,
            String relationshipType, String startInstance, String endInstance) {
        List<InstanceSourceMappingPO> mappings = instanceSourceMappingService.getByRelationshipInstance(
                startClass, endClass, relationshipType, startInstance, endInstance);
        return mappings != null ? mappings.size() : 0;
    }
    
    // ============ 私有方法 ============
    
    private String buildFileSearchPrompt(String instanceDesc, String fileContent) {
        return """
            你是一个知识溯源专家。请根据以下资料内容，查找能够支持"%s"这一知识的依据。
            
            【资料内容】
            %s
            
            【任务要求】
            1. 仔细阅读资料，找出能够支持上述知识的相关内容
            2. 如果找到多条相关依据，请分别列出
            3. 如果资料中没有相关内容，返回空数组
            
            【输出格式】
            请以JSON数组格式返回，每条依据包含以下字段：
            ```json
            [
                {
                    "content": "依据原文片段（直接引用资料中的原文）",
                    "summary": "依据摘要（50字以内，概括这条依据如何支持该知识）",
                    "relevanceScore": 8.5
                }
            ]
            ```
            
            注意：
            - content必须是资料中的原文，不能自己编造
            - summary是你对这条依据的分析总结
            - relevanceScore是1-10的相关度评分，越高表示依据越充分
            - 如果没有找到相关依据，返回空数组 []
            """.formatted(instanceDesc, fileContent);
    }
    
    private String buildWebSearchPrompt(String instanceDesc) {
        return """
            你是一个知识溯源专家，需要帮助查找能够支持以下知识的权威依据：
            
            【需要查证的知识】
            %s
            
            【任务要求】
            1. 请在网上搜索权威来源（如医学指南、学术论文、权威机构网站等）
            2. 找出能够支持或验证上述知识的依据
            3. 优先选择可信度高的来源
            
            【输出格式】
            请以JSON数组格式返回，每条依据包含以下字段：
            ```json
            [
                {
                    "content": "依据内容（从搜索结果中提取的关键信息）",
                    "summary": "依据摘要（50字以内）",
                    "relevanceScore": 8.5,
                    "sourceName": "来源名称（如：《中国高血压防治指南》）",
                    "sourceUrl": "来源链接（如果有）"
                }
            ]
            ```
            
            注意：
            - 只返回确实能支持该知识的依据
            - sourceName和sourceUrl用于标记依据的来源
            - 如果没有找到相关依据，返回空数组 []
            """.formatted(instanceDesc);
    }
    
    private List<ProvenanceSearchResult> parseSearchResults(String response, String fileName, String searchType) {
        List<ProvenanceSearchResult> results = new ArrayList<>();
        
        try {
            // 提取JSON内容
            String jsonContent = extractJsonFromResponse(response);
            if (jsonContent == null || jsonContent.isEmpty()) {
                return results;
            }
            
            List<Map<String, Object>> rawResults = objectMapper.readValue(jsonContent, 
                    new TypeReference<List<Map<String, Object>>>() {});
            
            for (Map<String, Object> raw : rawResults) {
                ProvenanceSearchResult result = new ProvenanceSearchResult();
                result.setContent((String) raw.get("content"));
                result.setSummary((String) raw.get("summary"));
                result.setSearchType(searchType);
                
                // 解析相关度评分
                Object scoreObj = raw.get("relevanceScore");
                if (scoreObj != null) {
                    if (scoreObj instanceof Number) {
                        result.setRelevanceScore(BigDecimal.valueOf(((Number) scoreObj).doubleValue()));
                    } else {
                        result.setRelevanceScore(new BigDecimal(scoreObj.toString()));
                    }
                }
                
                // 网络搜索特有字段
                if (InstanceSourceMappingPO.SEARCH_WEB_SEARCH.equals(searchType)) {
                    result.setSourceName((String) raw.get("sourceName"));
                    result.setSourceUrl((String) raw.get("sourceUrl"));
                } else {
                    // 文件上传使用文件名作为来源名称
                    result.setSourceName(fileName);
                }
                
                results.add(result);
            }
        } catch (Exception e) {
            log.error("解析搜索结果失败: {}", response, e);
        }
        
        return results;
    }
    
    private String extractJsonFromResponse(String response) {
        if (response == null || response.isEmpty()) {
            return null;
        }
        
        // 尝试提取JSON数组
        int startIndex = response.indexOf('[');
        int endIndex = response.lastIndexOf(']');
        
        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            return response.substring(startIndex, endIndex + 1);
        }
        
        return null;
    }
    
    private String createOrGetDataSource(ProvenanceSearchResult searchResult) {
        // 查找是否已有相同来源
        String sourceName = searchResult.getSourceName();
        if (sourceName != null && !sourceName.isEmpty()) {
            List<DataSourcePO> existing = dataSourceService.getByNameLike(sourceName);
            if (!existing.isEmpty()) {
                // 检查是否完全匹配
                for (DataSourcePO po : existing) {
                    if (sourceName.equals(po.getSourceName())) {
                        return po.getId();
                    }
                }
            }
        }
        
        // 创建新的数据来源
        DataSourcePO newSource = DataSourcePO.builder()
                .sourceName(sourceName != null ? sourceName : "未知来源")
                .sourceType(InstanceSourceMappingPO.SEARCH_WEB_SEARCH.equals(searchResult.getSearchType()) 
                        ? "网络搜索" : "文件上传")
                .overview(searchResult.getSummary())
                .content(searchResult.getContent())
                .url(searchResult.getSourceUrl())
                .build();
        
        dataSourceService.create(newSource);
        return newSource.getId();
    }
    
    private List<ProvenanceRecord> convertToRecords(List<InstanceSourceMappingPO> mappings) {
        List<ProvenanceRecord> records = new ArrayList<>();
        
        for (InstanceSourceMappingPO mapping : mappings) {
            ProvenanceRecord record = new ProvenanceRecord();
            record.setMappingId(mapping.getId());
            record.setEvidenceSummary(mapping.getEvidenceSummary());
            record.setEvidenceContent(mapping.getEvidenceContent());
            record.setSearchType(mapping.getSearchType());
            record.setRelevanceScore(mapping.getRelevanceScore());
            record.setGmtCreated(mapping.getGmtCreated());
            
            // 获取数据来源信息
            DataSourcePO source = dataSourceService.getById(mapping.getSourceId());
            if (source != null) {
                record.setSourceId(source.getId());
                record.setSourceName(source.getSourceName());
                record.setSourceType(source.getSourceType());
                record.setSourceUrl(source.getUrl());
            }
            
            records.add(record);
        }
        
        return records;
    }
    
    // ============ 内部数据类 ============
    
    /**
     * 知识溯源搜索结果
     */
    @Data
    public static class ProvenanceSearchResult {
        /** 依据原文内容 */
        private String content;
        /** 依据摘要 */
        private String summary;
        /** 搜索类型 */
        private String searchType;
        /** 相关度评分 */
        private BigDecimal relevanceScore;
        /** 来源名称 */
        private String sourceName;
        /** 来源URL */
        private String sourceUrl;
    }
    
    /**
     * 知识溯源记录（包含来源信息）
     */
    @Data
    public static class ProvenanceRecord {
        /** 映射ID */
        private String mappingId;
        /** 依据摘要 */
        private String evidenceSummary;
        /** 依据原文内容 */
        private String evidenceContent;
        /** 搜索类型 */
        private String searchType;
        /** 相关度评分 */
        private BigDecimal relevanceScore;
        /** 创建时间 */
        private java.time.LocalDateTime gmtCreated;
        /** 来源ID */
        private String sourceId;
        /** 来源名称 */
        private String sourceName;
        /** 来源类型 */
        private String sourceType;
        /** 来源URL */
        private String sourceUrl;
    }
}

