package com.mufeng.agenthub.biz.service.knowledgegraphschema.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.EmbeddingHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.InstanceData;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.RelationshipData;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.GenerationResult;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaRelationshipDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.SchemaLoaderHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.SchemaConstants;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.GenerationRecordHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.Neo4jHelper;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.util.PromptReader;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识图谱增强服务 - 将原有的Graph节点逻辑转换为普通的业务方法
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
@Service
public class KgEnhancementService {
    
    @Autowired
    @Qualifier("qWenMaxClient")
    private ChatClient qWenMaxClient;
    
    @Autowired
    private SchemaLoaderHelper schemaLoaderHelper;
    
    @Autowired
    private Neo4jHelper neo4JHelper;

    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;

    @Autowired
    private GenerationRecordHelper generationRecordHelper;
    
    @Autowired
    private EmbeddingHelper embeddingHelper;
    
    @Autowired
    private VectorSearchService vectorSearchService;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private static final String INSTANCE_PROMPT_TEMPLATE_PATH = "hmschemegraph/实例生成提示词.md";
    private static final String SINGLE_SUBJECT_RELATIONSHIP_PROMPT_TEMPLATE_PATH = "hmschemegraph/单主体关系生成提示词.md";
    private static final String MANUAL_ADD_INSTANCE_PROMPT_TEMPLATE_PATH = "hmschemegraph/手动添加实例提示词.md";
    private static final String MANUAL_ADD_RELATIONSHIP_INSTANCE_PROMPT_TEMPLATE_PATH = "hmschemegraph/手动添加关系实例提示词.md";
    private static final String BATCH_REVIEW_RELATIONSHIP_PROMPT_TEMPLATE_PATH = "hmschemegraph/批量审核关系实例提示词.md";
    private static final String BATCH_REVIEW_NODE_PROMPT_TEMPLATE_PATH = "hmschemegraph/批量审核节点实例提示词.md";
    
    /**
     * 生成实例
     *
     * @param className 类名
     * @param targetCount 目标数量
     * @param incremental 是否增量模式
     * @param autoImport 是否自动导入
     * @param dataSourceId 数据来源ID（可选）
     * @return 生成结果
     */
    public GenerationResult generateInstances(String className, Integer targetCount,
                                            boolean incremental, boolean autoImport, String dataSourceId) {
        long startTime = System.currentTimeMillis();
        GenerationResult result = new GenerationResult();
        
        try {
            log.info("开始生成实例 - 类: {}, 目标数量: {}, 增量模式: {}, 自动导入: {}", 
                className, targetCount, incremental, autoImport);
            
            // 验证类是否存在
            if (!schemaLoaderHelper.classExists(className)) {
                throw new IllegalArgumentException("类 " + className + " 不存在于Schema定义中");
            }
            
            SchemaDefinition classDefinition = schemaLoaderHelper.getClassDefinition(className);
            
            // 获取已存在的实例
            List<String> existingInstances = incremental ? 
                neo4JHelper.getExistingInstances(className) : new ArrayList<>();
            
            // 构建提示词
            String prompt = buildInstancePrompt(classDefinition, existingInstances, targetCount);
            
            // 调用LLM生成实例
            List<Map<String, String>> generatedData = callLLMForInstances(prompt);
            
            // 转换为InstanceData对象
            List<InstanceData> instances = convertToInstances(generatedData, className);
            
            // 设置数据来源ID
            if (dataSourceId != null) {
                for (InstanceData instance : instances) {
                    instance.setDataSourceId(dataSourceId);
                }
            }
            
            // 保存到数据库
            String batchNo = generationRecordHelper.saveInstances(instances, className);
            
            // 设置结果
            result.setInstances(instances);
            result.setOutputFileName(batchNo);  // 批次号
            result.getStatistics().setGeneratedCount(instances.size());
            result.getStatistics().setSkippedCount(existingInstances.size());
            result.getStatistics().setProcessingTime(System.currentTimeMillis() - startTime);
            result.setSuccess(true);
            
            // 如果需要自动导入
            if (autoImport && result.isSuccess()) {
                String importResult = importInstances(batchNo);
                log.info("自动导入结果: {}", importResult);
            }
            
        } catch (Exception e) {
            log.error("实例生成过程出错", e);
            result.setSuccess(false);
            result.setErrorMessage(e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 批量生成关系 - 改进版本
     * 将大批量关系生成拆解为多个小批次，避免上下文过长
     *
     * @param startClass   主体类名称
     * @param endClass     客体类名称
     * @param incremental  是否增量生成（避免重复）
     * @param autoImport   是否自动导入
     * @param maxObjectsPerSubject 每个主体最多关联的客体数量（默认10）
     * @param subjectInstances 指定要处理的主体实例列表（可选，为null则处理所有）
     * @param relationshipType 关系类型（可选，为null则为所有关系类型生成）
     * @param dataSourceId 数据来源ID（可选）
     * @return 生成结果
     */
    public GenerationResult generateRelationshipsBatch(String startClass, String endClass, 
                                                      boolean incremental,
                                                      boolean autoImport, 
                                                      int maxObjectsPerSubject,
                                                      List<String> subjectInstances,
                                                      String relationshipType,
                                                      String dataSourceId) {
        long startTime = System.currentTimeMillis();
        GenerationResult result = new GenerationResult();
        List<RelationshipData> allRelationships = new ArrayList<>();
        
        try {
            log.info("开始批量生成关系 - 主体类: {}, 客体类: {}, 关系类型: {}, 每主体最大客体数: {}, 指定主体数: {}",
                startClass, endClass, relationshipType != null ? relationshipType : "全部",
                maxObjectsPerSubject, subjectInstances != null ? subjectInstances.size() : "全部");
            
            // 验证类是否存在
            if (!schemaLoaderHelper.classExists(startClass)) {
                throw new IllegalArgumentException("主体类 " + startClass + " 不存在于Schema定义中");
            }
            if (!schemaLoaderHelper.classExists(endClass)) {
                throw new IllegalArgumentException("客体类 " + endClass + " 不存在于Schema定义中");
            }
            
            // 验证关系是否预定义
            SchemaRelationshipDefinition relationshipDef = schemaLoaderHelper.getRelationship(startClass, endClass);
            if (relationshipDef == null) {
                throw new IllegalArgumentException(
                    String.format("类 %s 和 %s 之间没有预定义的关系", startClass, endClass));
            }
            
            // 如果指定了关系类型，验证该关系类型是否存在并过滤
            if (relationshipType != null && !relationshipType.trim().isEmpty()) {
                boolean relationshipTypeExists = relationshipDef.getRel().stream()
                    .anyMatch(rel -> relationshipType.equals(rel.getType()));
                
                if (!relationshipTypeExists) {
                    throw new IllegalArgumentException(
                        String.format("类 %s 和 %s 之间没有预定义的关系类型 %s", 
                        startClass, endClass, relationshipType));
                }
                
                // 过滤关系定义，只保留指定的关系类型
                List<SchemaRelationshipDefinition.RelationInfo> filteredRels = relationshipDef.getRel().stream()
                    .filter(rel -> relationshipType.equals(rel.getType()))
                    .collect(Collectors.toList());
                relationshipDef.setRel(filteredRels);
                
                log.info("已过滤关系类型，只为 {} 生成实例", relationshipType);
            }
            
            // 获取或验证主体实例
            List<String> startInstances;
            if (subjectInstances != null && !subjectInstances.isEmpty()) {
                // 使用指定的主体列表
                log.info("使用指定的主体实例列表，数量: {}", subjectInstances.size());
                
                // 验证所有指定的主体确实属于startClass
                List<String> existingStartInstances = neo4JHelper.getExistingInstances(startClass);
                Set<String> existingSet = new HashSet<>(existingStartInstances);
                
                List<String> invalidInstances = new ArrayList<>();
                for (String instance : subjectInstances) {
                    if (!existingSet.contains(instance)) {
                        invalidInstances.add(instance);
                    }
                }
                
                if (!invalidInstances.isEmpty()) {
                    throw new IllegalArgumentException(
                        String.format("以下主体实例不属于类 %s: %s", 
                        startClass, String.join(", ", invalidInstances)));
                }
                
                startInstances = subjectInstances;
            } else {
                // 获取所有可用实例
                startInstances = neo4JHelper.getExistingInstances(startClass);
                log.info("使用所有可用的主体实例，数量: {}", startInstances.size());
            }
            
            // 获取客体实例
            List<String> endInstances = neo4JHelper.getExistingInstances(endClass);
            
            if (startInstances.isEmpty() || endInstances.isEmpty()) {
                throw new IllegalArgumentException("主体类或客体类没有可用的实例");
            }
            
            log.info("准备处理 - 主体: {} 个, 客体: {} 个", startInstances.size(), endInstances.size());
            
            // 获取已存在的关系（用于去重）
            List<RelationshipData> existingRelationships = incremental ?
                neo4JHelper.getExistingRelationships(startClass, endClass) : new ArrayList<>();
            
            // 构建已存在关系的快速查找集合
            Set<String> existingRelSet = new HashSet<>();
            for (RelationshipData rel : existingRelationships) {
                existingRelSet.add(rel.getStartInstance() + "->" + rel.getEndInstance());
            }
            
            // 批量处理主体实例
            int generatedCount = 0;
            int processedSubjects = 0;
            
            for (int i = 0; i < startInstances.size() ; i ++) {
                // 获取当前批次的主体实例
                String startInstance = startInstances.get(i);

                // 生成单个主体的关系
                List<RelationshipData> subjectRelationships = generateRelationshipsForSingleSubject(
                    startInstance, startClass, endClass, endInstances, 
                    relationshipDef, existingRelSet,maxObjectsPerSubject);

                allRelationships.addAll(subjectRelationships);
                generatedCount += subjectRelationships.size();
                processedSubjects++;

                // 更新已存在关系集合
                for (RelationshipData rel : subjectRelationships) {
                    existingRelSet.add(rel.getStartInstance() + "->" + rel.getEndInstance());
                }

                log.info("主体 '{}' 生成了 {} 个关系", startInstance, subjectRelationships.size());
            }
            
            // 设置数据来源ID
            if (dataSourceId != null) {
                for (RelationshipData relationship : allRelationships) {
                    relationship.setDataSourceId(dataSourceId);
                }
            }
            
            // 保存到数据库
            String batchNo = generationRecordHelper.saveRelationships(allRelationships, startClass, endClass);
            
            // 设置结果
            result.setRelationships(allRelationships);
            result.setOutputFileName(batchNo);  // 批次号
            result.getStatistics().setGeneratedCount(allRelationships.size());
            result.getStatistics().setSkippedCount(existingRelationships.size());
            result.getStatistics().setProcessingTime(System.currentTimeMillis() - startTime);
            result.setSuccess(true);
            
            log.info("批量关系生成完成 - 处理主体数: {}, 生成关系数: {}, 耗时: {}ms",
                processedSubjects, allRelationships.size(), 
                System.currentTimeMillis() - startTime);
            
            // 如果需要自动导入
            if (autoImport && result.isSuccess()) {
                String importResult = importRelationships(batchNo);
                log.info("自动导入结果: {}", importResult);
            }
            
        } catch (Exception e) {
            log.error("批量关系生成过程出错", e);
            result.setSuccess(false);
            result.setErrorMessage(e.getMessage());
        }
        
        return result;
    }

    /**
     * 为单个主体实例生成与多个客体的关系
     * 
     * @param subjectInstance 主体实例名称
     * @param startClass 主体类
     * @param endClass 客体类
     * @param endInstances 所有可用的客体实例
     * @param relationshipDef 关系定义
     * @param existingRelSet 已存在关系集合（用于去重）
     * @param maxObjectsPerSubject 每主体最大客体数
     * @return 生成的关系列表
     */
    private List<RelationshipData> generateRelationshipsForSingleSubject(
            String subjectInstance, String startClass, String endClass,
            List<String> endInstances, SchemaRelationshipDefinition relationshipDef,
            Set<String> existingRelSet,int maxObjectsPerSubject) {
        
        List<RelationshipData> relationships = new ArrayList<>();
        
        try {
            // 过滤出未与该主体建立关系的客体
            List<String> availableObjects = new ArrayList<>();
            for (String object : endInstances) {
                String relKey = subjectInstance + "->" + object;
                if (!existingRelSet.contains(relKey)) {
                    availableObjects.add(object);
                }
            }
            
            if (availableObjects.isEmpty()) {
                log.info("主体 '{}' 已与所有客体建立关系，跳过", subjectInstance);
                return relationships;
            }
            
            // 限制客体数量，避免上下文过长
            List<List<String>> objectChunks = new ArrayList<>();
            for (int i = 0; i < availableObjects.size(); i += maxObjectsPerSubject) {
                int end = Math.min(i + maxObjectsPerSubject, availableObjects.size());
                objectChunks.add(availableObjects.subList(i, end));
            }
            //分片处理
            for (List<String> objectChunk : objectChunks) {
                log.info("为主体实例 {} 处理客体分片，包含 {} 个客体", subjectInstance, objectChunk.size());
                
                // 构建提示词（单主体版本）
                String prompt = buildSingleSubjectRelationshipPrompt(subjectInstance, relationshipDef, objectChunk);

                // 调用LLM生成关系
                List<Map<String, Object>> generatedData = callLLMForRelationships(prompt);

                if (generatedData.isEmpty()) {
                    log.info("主体实例 {} 与当前客体分片不存在合理关系", subjectInstance);
                    continue;
                }

                // 转换为RelationshipData对象
                for (Map<String, Object> data : generatedData) {
                    RelationshipData rel = new RelationshipData();
                    rel.setStartClass(startClass);
                    rel.setEndClass(endClass);
                    rel.setStartInstance((String) data.get("startInstance"));
                    rel.setEndInstance((String) data.get("endInstance"));
                    rel.setRelationshipType((String) data.get("relationshipType"));

                    @SuppressWarnings("unchecked")
                    Map<String, Object> properties = (Map<String, Object>) data.get("properties");
                    if (properties != null) {
                        rel.setProperties(properties);
                    }

                    // 验证关系的有效性
                    if (subjectInstance.equals(rel.getStartInstance()) &&
                            availableObjects.contains(rel.getEndInstance())) {
                        relationships.add(rel);
                        log.info("成功建立关系: {} -> {} ({})", 
                            rel.getStartInstance(), rel.getEndInstance(), rel.getRelationshipType());
                    } else {
                        log.warn("关系验证失败，跳过: {} -> {}", 
                            rel.getStartInstance(), rel.getEndInstance());
                    }
                }
            }

            


            
        } catch (Exception e) {
            log.error("为主体 '{}' 生成关系失败: {}", subjectInstance, e.getMessage());
        }
        
        return relationships;
    }
    
    /**
     * 构建单主体关系生成提示词
     * 
     * @param subjectInstance 主体实例
     * @param definition 关系定义
     * @param availableObjects 可用的客体实例列表
     * @return 提示词
     */
    private String buildSingleSubjectRelationshipPrompt(String subjectInstance,
                                                       SchemaRelationshipDefinition definition,
                                                       List<String> availableObjects) {
        String template = PromptReader.readPrompt(SINGLE_SUBJECT_RELATIONSHIP_PROMPT_TEMPLATE_PATH);
        
        // 获取类描述
        String startClassDesc = schemaLoaderHelper.getClassDefinition(definition.getStart())
            .getMeta().getDescription();
        String endClassDesc = schemaLoaderHelper.getClassDefinition(definition.getEnd())
            .getMeta().getDescription();
        
        // 准备关系类型
        String relationshipTypes = definition.getRel().stream()
            .map(rel -> rel.getType() + " - " + rel.getDescription())
            .collect(Collectors.joining("\n"));
        
        // 准备关系属性
        String relationshipProps = definition.getRel().isEmpty() ? "无" :
            definition.getRel().get(0).getProp().entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("\n"));
        
        // 准备可选择的客体实例列表
        String availableObjectsStr = availableObjects.stream()
            .map(obj -> "- " + obj)
            .collect(Collectors.joining("\n"));
        
        // 替换模板变量
        Map<String, String> variables = new HashMap<>();
        variables.put("startClass", definition.getStart());
        variables.put("startClassDescription", startClassDesc);
        variables.put("endClass", definition.getEnd());
        variables.put("endClassDescription", endClassDesc);
        variables.put("relationshipTypes", relationshipTypes);
        variables.put("relationshipProperties", relationshipProps);
        variables.put("subjectInstance", subjectInstance);
        variables.put("availableObjects", availableObjectsStr);
        
        String prompt = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        
        return prompt;
    }
    
    /**
     * 导入实例
     *
     * @param batchNo 批次号
     * @return 导入结果描述
     */
    public String importInstances(String batchNo) {
        long startTime = System.currentTimeMillis();
        
        try {
            log.info("开始导入实例，批次号: {}", batchNo);
            
            // 从数据库加载
            List<InstanceData> instances = generationRecordHelper.loadInstances(batchNo);
            
            if (instances.isEmpty()) {
                return "批次中没有实例数据";
            }
            
            // 导入到Neo4j
            int imported = neo4JHelper.importInstances(instances);
            
            long processingTime = System.currentTimeMillis() - startTime;
            
            return String.format(
                "实例导入完成\n" +
                "- 批次号: %s\n" +
                "- 总数: %d\n" +
                "- 成功导入: %d\n" +
                "- 跳过: %d\n" +
                "- 处理时间: %dms",
                batchNo,
                instances.size(),
                imported,
                instances.size() - imported,
                processingTime
            );
            
        } catch (Exception e) {
            log.error("实例导入过程出错", e);
            throw new RuntimeException("实例导入失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 获取范围值类信息
     *
     * @return 范围值类信息
     */
    public Map<String, String> getRangeValueClassesInfo() {
        try {
            Map<String, String> rangeValueClasses = schemaLoaderHelper.getRangeValueClassesWithDescription();
            log.info("当前系统中共有{}个范围值类：{}", rangeValueClasses.size(), 
                String.join(", ", rangeValueClasses.keySet()));
            return rangeValueClasses;
        } catch (Exception e) {
            log.error("获取范围值类信息失败", e);
            return new HashMap<>();
        }
    }
    
    /**
     * 导入关系
     *
     * @param batchNo 批次号
     * @return 导入结果描述
     */
    public String importRelationships(String batchNo) {
        long startTime = System.currentTimeMillis();
        
        try {
            log.info("开始导入关系，批次号: {}", batchNo);
            
            // 从数据库加载
            List<RelationshipData> relationships = generationRecordHelper.loadRelationships(batchNo);
            
            if (relationships.isEmpty()) {
                return "批次中没有关系数据";
            }
            
            // 导入到Neo4j
            int imported = neo4JHelper.importRelationships(relationships);
            
            long processingTime = System.currentTimeMillis() - startTime;
            
            return String.format(
                "关系导入完成\n" +
                "- 批次号: %s\n" +
                "- 总数: %d\n" +
                "- 成功导入: %d\n" +
                "- 跳过: %d\n" +
                "- 处理时间: %dms",
                batchNo,
                relationships.size(),
                imported,
                relationships.size() - imported,
                processingTime
            );
            
        } catch (Exception e) {
            log.error("关系导入过程出错", e);
            throw new RuntimeException("关系导入失败: " + e.getMessage(), e);
        }
    }
    
    // ==================== 私有辅助方法 ====================
    
    /**
     * 构建实例生成提示词
     */
    private String buildInstancePrompt(SchemaDefinition definition, 
                                     List<String> existingInstances, 
                                     Integer targetCount) {
        String template = PromptReader.readPrompt(INSTANCE_PROMPT_TEMPLATE_PATH);
        
        // 准备属性定义字符串
        String propDefinition = definition.getProp() != null ? 
            definition.getProp().entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("\n")) : "无";
        
        // 准备已存在实例字符串
        String existingInstancesStr = existingInstances.isEmpty() ? 
            "无已存在的实例" :
            "已存在的实例：\n" + String.join("\n", existingInstances);
        
        // 获取邻居节点和关系信息
        String neighborContext = buildNeighborContext(definition.getClassName());
        
        // 动态生成格式要求和示例
        String formatRequirements = buildFormatRequirements(definition);
        String formatExample = buildFormatExample(definition);
        
        // 替换模板变量
        Map<String, String> variables = new HashMap<>();
        variables.put("className", definition.getClassName());
        variables.put("classDescription", definition.getMeta().getDescription());
        variables.put("propDefinition", propDefinition);
        variables.put("existingInstances", existingInstancesStr);
        variables.put("neighborContext", neighborContext);
        variables.put("targetCount", targetCount==null||targetCount==0?"无要求，在完全符合类定义的范围内尽量多生成":String.valueOf(targetCount));
        variables.put("formatRequirements", formatRequirements);
        variables.put("formatExample", formatExample);
        // 构建特殊说明，包括scope相关的范围值要求
        String specialInstructions = buildSpecialInstructions(definition);
        variables.put("specialInstructions", specialInstructions);
        
        String prompt = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        
        return prompt;
    }
    
    /**
     * 构建特殊说明，包括scope相关的范围值要求
     */
    private String buildSpecialInstructions(SchemaDefinition definition) {
        StringBuilder instructions = new StringBuilder();
        
        // 添加用户定义的特殊提示词
        if (definition.getMeta().getSpecialPrompt() != null && 
            !definition.getMeta().getSpecialPrompt().trim().isEmpty()) {
            instructions.append(definition.getMeta().getSpecialPrompt()).append("\n\n");
        }
        
        // 检查是否为范围值类，添加相应的说明
        if (Boolean.TRUE.equals(definition.getMeta().getScope())) {
            instructions.append("**范围值类特别要求**：\n");
            instructions.append("- 该类标记为范围值类（scope=true），生成的实例必须在描述中明确体现具体的数值范围\n");
            instructions.append("- 实例描述应包含准确的医学标准范围，如：\n");
            instructions.append("  - 正常范围：具体数值-具体数值 + 单位\n");
            instructions.append("  - 异常等级：明确的分级标准和对应数值范围\n");
            instructions.append("  - 临床意义：结合医学诊断标准的范围界限\n");
            instructions.append("- 示例格式：\"正常血压90-140mmHg/60-90mmHg\"、\"轻度肥胖BMI 28.0-29.9\"、\"糖尿病前期空腹血糖6.1-7.0mmol/L\"\n");
            instructions.append("- 确保每个实例的范围不重叠，覆盖该指标的主要临床分级\n");
        }
        
        return instructions.toString();
    }
    
    /**
     * 构建邻居节点和关系上下文信息
     */
    private String buildNeighborContext(String className) {
        Map<String, Object> neighborInfo = schemaLoaderHelper.getNeighborInfo(className);
        StringBuilder context = new StringBuilder();
        
        @SuppressWarnings("unchecked")
        Map<String, Object> outgoing = (Map<String, Object>) neighborInfo.get("outgoing");
        @SuppressWarnings("unchecked")
        Map<String, Object> incoming = (Map<String, Object>) neighborInfo.get("incoming");
        
        if (outgoing.isEmpty() && incoming.isEmpty()) {
            return "该类在知识图谱中没有定义与其他类的关系。";
        }
        
        context.append("## 关系上下文\n");
        context.append("该类在知识图谱中的关系定义如下：\n\n");
        
        // 处理出边关系
        if (!outgoing.isEmpty()) {
            context.append("### 出边关系（该类指向其他类）：\n");
            for (Map.Entry<String, Object> entry : outgoing.entrySet()) {
                String targetClass = entry.getKey();
                @SuppressWarnings("unchecked")
                Map<String, Object> relInfo = (Map<String, Object>) entry.getValue();
                String targetDescription = (String) relInfo.get("targetDescription");
                @SuppressWarnings("unchecked")
                List<SchemaRelationshipDefinition.RelationInfo> relationships =
                    (List<SchemaRelationshipDefinition.RelationInfo>) relInfo.get("relationships");
                
                context.append(String.format("- **%s** (%s)：\n", targetClass, targetDescription));
                for (SchemaRelationshipDefinition.RelationInfo rel : relationships) {
                    context.append(String.format("  - %s：%s\n", rel.getType(), rel.getDescription()));
                }
            }
            context.append("\n");
        }
        
        // 处理入边关系
        if (!incoming.isEmpty()) {
            context.append("### 入边关系（其他类指向该类）：\n");
            for (Map.Entry<String, Object> entry : incoming.entrySet()) {
                String sourceClass = entry.getKey();
                @SuppressWarnings("unchecked")
                Map<String, Object> relInfo = (Map<String, Object>) entry.getValue();
                String sourceDescription = (String) relInfo.get("sourceDescription");
                @SuppressWarnings("unchecked")
                List<SchemaRelationshipDefinition.RelationInfo> relationships =
                    (List<SchemaRelationshipDefinition.RelationInfo>) relInfo.get("relationships");
                
                context.append(String.format("- **%s** (%s)：\n", sourceClass, sourceDescription));
                for (SchemaRelationshipDefinition.RelationInfo rel : relationships) {
                    context.append(String.format("  - %s：%s\n", rel.getType(), rel.getDescription()));
                }
            }
            context.append("\n");
        }
        
        context.append("**注意**：生成的实例应该考虑这些关系上下文，确保实例在医学知识图谱中具有合理的关联性和一致性。");
        
        return context.toString();
    }

    /**
     * 构建格式要求
     */
    private String buildFormatRequirements(SchemaDefinition definition) {
        if (definition.getProp() == null || definition.getProp().isEmpty()) {
            return "- 返回JSON数组格式\n- 每个实例包含" + SchemaConstants.NAME_PROPERTY_KEY + "（" + SchemaConstants.NAME_PROPERTY_DISPLAY + "）和" + SchemaConstants.DESCRIPTION_PROPERTY_KEY + "（" + SchemaConstants.DESCRIPTION_PROPERTY_DISPLAY + "）\n- 描述要简洁明了，突出医学特征";
        }
        
        StringBuilder requirements = new StringBuilder();
        requirements.append("- 返回JSON数组格式\n");
        requirements.append("- 每个实例必须包含以下属性：\n");
        
        for (Map.Entry<String, String> prop : definition.getProp().entrySet()) {
            requirements.append("  - ").append(prop.getKey()).append("（").append(prop.getValue()).append("）\n");
        }
        
        requirements.append("- 所有属性值都要符合医学专业表达习惯");
        
        return requirements.toString();
    }
    
    /**
     * 构建格式示例
     */
    private String buildFormatExample(SchemaDefinition definition) {
        if (definition.getProp() == null || definition.getProp().isEmpty()) {
            return "```json\n[\n  {\n    \"name\": \"实例名称1\",\n    \"description\": \"实例的医学描述\"\n  },\n  {\n    \"name\": \"实例名称2\", \n    \"description\": \"实例的医学描述\"\n  }\n]\n```";
        }
        
        StringBuilder example = new StringBuilder();
        example.append("```json\n[\n  {\n");
        
        // 构建第一个示例对象
        boolean first = true;
        for (Map.Entry<String, String> prop : definition.getProp().entrySet()) {
            if (!first) {
                example.append(",\n");
            }
            example.append("    \"").append(prop.getKey()).append("\": \"示例值1\"");
            first = false;
        }
        
        example.append("\n  },\n  {\n");
        
        // 构建第二个示例对象
        first = true;
        for (Map.Entry<String, String> prop : definition.getProp().entrySet()) {
            if (!first) {
                example.append(",\n");
            }
            example.append("    \"").append(prop.getKey()).append("\": \"示例值2\"");
            first = false;
        }
        
        example.append("\n  }\n]\n```");
        
        return example.toString();
    }
    
    /**
     * 调用LLM生成实例
     */
    private List<Map<String, String>> callLLMForInstances(String prompt) {
        try {
            log.info("开始调用LLM生成实例...");
            log.info("发送给LLM的提示词: {}", prompt);
            
            StringBuilder responseBuilder = new StringBuilder();
            
            // 使用流式响应来实时打印LLM输出
            qWenMaxClient.prompt()
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
                        responseBuilder.append(content);
                        // 实时打印LLM输出
                        log.info("LLM输出: {}", content);
                    }
                })
                .blockLast(); // 等待流式响应完成
            
            String response = responseBuilder.toString();
            log.info("LLM响应完成， {} ", response);
            
            // 提取JSON内容
            String jsonContent = extractJsonFromResponse(response);
            log.debug("提取的JSON内容: {}", jsonContent);
            
            // 解析JSON - 使用Object类型来处理混合数据类型
            List<Map<String, Object>> rawResult = objectMapper.readValue(jsonContent, 
                new TypeReference<List<Map<String, Object>>>() {});
            
            // 将Object值转换为String，处理数组等复杂类型
            List<Map<String, String>> result = new ArrayList<>();
            for (Map<String, Object> rawMap : rawResult) {
                Map<String, String> stringMap = new HashMap<>();
                for (Map.Entry<String, Object> entry : rawMap.entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    
                    // 处理不同类型的值
                    if (value == null) {
                        stringMap.put(key, null);
                    } else if (value instanceof String) {
                        stringMap.put(key, (String) value);
                    } else if (value instanceof List) {
                        // 将数组转换为JSON字符串
                        try {
                            stringMap.put(key, objectMapper.writeValueAsString(value));
                        } catch (Exception e) {
                            log.warn("无法将数组转换为JSON字符串: {}", value, e);
                            stringMap.put(key, value.toString());
                        }
                    } else {
                        // 其他类型转换为字符串
                        stringMap.put(key, value.toString());
                    }
                }
                result.add(stringMap);
            }
            
            log.info("成功解析LLM响应，生成实例数量: {}", result.size());
            return result;
                
        } catch (Exception e) {
            log.error("调用LLM或解析响应失败", e);
            throw new RuntimeException("生成实例失败", e);
        }
    }
    
    /**
     * 调用LLM生成关系
     */
    private List<Map<String, Object>> callLLMForRelationships(String prompt) {
        try {
            log.info("开始调用LLM生成关系...");
            log.debug("发送给LLM的提示词: {}", prompt);
            
            StringBuilder responseBuilder = new StringBuilder();
            
            // 使用流式响应来实时打印LLM输出
            qWenMaxClient.prompt()
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
                        responseBuilder.append(content);
                        // 实时打印LLM输出
                        log.info("LLM输出: {}", content);
                    }
                })
                .blockLast(); // 等待流式响应完成
            
            String response = responseBuilder.toString();
            log.info("LLM响应完成，提示词：{}，结果：{} ",prompt, response);
            
            // 检查是否为"不需要建立关系"的响应
            if (response.contains("【不需要建立关系】")) {
                log.info("LLM判断不需要建立关系，返回空列表");
                return new ArrayList<>();
            }
            
            try {
                // 提取JSON内容
                String jsonContent = extractJsonFromResponse(response);
                log.debug("提取的JSON内容: {}", jsonContent);
                
                // 解析JSON
                List<Map<String, Object>> result = objectMapper.readValue(jsonContent,
                    new TypeReference<List<Map<String, Object>>>() {});
                
                log.info("成功解析LLM响应，生成关系数量: {}", result.size());
                return result;
                
            } catch (Exception parseException) {
                log.warn("解析LLM响应失败，可能是非标准格式的回答。响应内容: {}", response);
                log.warn("解析异常: ", parseException);
                
                // 如果解析失败，检查响应是否包含其他形式的"无关系"表达
                String normalizedResponse = response.toLowerCase().trim();
                if (normalizedResponse.contains("不需要") || normalizedResponse.contains("无关系") || 
                    normalizedResponse.contains("没有关系") || normalizedResponse.contains("不存在关系")) {
                    log.info("检测到其他形式的无关系表达，返回空列表");
                    return new ArrayList<>();
                }
                
                // 如果不是无关系表达，则抛出异常
                throw parseException;
            }
                
        } catch (Exception e) {
            log.error("调用LLM或解析响应失败", e);
            throw new RuntimeException("生成关系失败", e);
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
     * 转换为InstanceData对象（包含向量生成和相似度去重）
     */
    private List<InstanceData> convertToInstances(List<Map<String, String>> generatedData, 
                                                String className) {
        List<InstanceData> instances = new ArrayList<>();
        List<String> processedNames = new ArrayList<>();
        
        for (Map<String, String> data : generatedData) {
            // 获取实例名称
            String instanceName = data.get(SchemaConstants.NAME_PROPERTY_KEY);
            if (instanceName == null || instanceName.trim().isEmpty()) {
                throw new IllegalArgumentException(SchemaConstants.NAME_PROPERTY_KEY + "属性不能为空");
            }
            
            // 检查当前批次中是否有相同名称的实例
            if (processedNames.contains(instanceName)) {
                log.info("跳过重复实例: '{}' 在当前批次中已存在", instanceName);
                continue;
            }
            
            // 获取描述
            String description = data.get(SchemaConstants.DESCRIPTION_PROPERTY_KEY);
            
            // 生成向量用于相似度检查（使用类名+节点名+描述）
            double[] embedding = embeddingHelper.generateNodeEmbedding(className, instanceName, description);
            
            // 使用生成的向量检查Neo4j中是否存在相似的节点
            if (neo4JHelper.hasSimilarInstanceWithVector(className, instanceName, embedding)) {
                log.info("跳过相似实例: '{}' 与Neo4j中已存在的实例相似", instanceName);
                continue;
            }
            
            InstanceData instance = new InstanceData(className, instanceName);
            
            // 设置描述
            if (description != null && !description.trim().isEmpty()) {
                instance.setDescription(description);
            }
            
            // 设置向量数据
            instance.setEmbedding(embedding);
            
            // 设置所有其他属性
            Map<String, Object> properties = new HashMap<>();
            for (Map.Entry<String, String> entry : data.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                if (value != null && !value.trim().isEmpty() && 
                    !SchemaConstants.NAME_PROPERTY_KEY.equals(key) && 
                    !SchemaConstants.DESCRIPTION_PROPERTY_KEY.equals(key)) {
                    properties.put(key, value);
                }
            }
            instance.setProperties(properties);
            
            instances.add(instance);
            processedNames.add(instanceName);
        }
        
        log.info("生成{}个实例，去重后保留{}个", generatedData.size(), instances.size());
        return instances;
    }
    
    
    /**
     * 转换为RelationshipData对象
     */
    private List<RelationshipData> convertToRelationships(List<Map<String, Object>> generatedData,
                                                        String startClass,
                                                        String endClass) {
        List<RelationshipData> relationships = new ArrayList<>();
        
        for (Map<String, Object> data : generatedData) {
            RelationshipData relationship = new RelationshipData(
                startClass,
                (String) data.get("startInstance"),
                endClass,
                (String) data.get("endInstance"),
                (String) data.get("relationshipType")
            );
            
            // 设置属性
            if (data.containsKey("properties")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> properties = (Map<String, Object>) data.get("properties");
                relationship.setProperties(properties);
            }
            
            relationships.add(relationship);
        }
        
        return relationships;
    }
    
    /**
     * 格式化实例列表
     */
    private String formatInstanceList(List<String> instances, int maxCount) {
        if (instances.isEmpty()) {
            return "无可用实例";
        }
        
        List<String> displayList = instances.size() > maxCount ?
            instances.subList(0, maxCount) : instances;
        
        String result = displayList.stream()
            .map(name -> "- " + name)
            .collect(Collectors.joining("\n"));
        
        if (instances.size() > maxCount) {
            result += String.format("\n... 还有%d个实例", instances.size() - maxCount);
        }
        
        return result;
    }
    
    /**
     * 格式化已存在的关系
     */
    private String formatExistingRelationships(List<RelationshipData> relationships, int maxCount) {
        if (relationships.isEmpty()) {
            return "无已存在的关系";
        }
        
        List<RelationshipData> displayList = relationships.size() > maxCount ?
            relationships.subList(0, maxCount) : relationships;
        
        String result = displayList.stream()
            .map(rel -> String.format("- %s -[%s]-> %s",
                rel.getStartInstance(),
                rel.getRelationshipType(),
                rel.getEndInstance()))
            .collect(Collectors.joining("\n"));
        
        if (relationships.size() > maxCount) {
            result += String.format("\n... 还有%d个关系", relationships.size() - maxCount);
        }
        
        return result;
    }
    
    /**
     * 手动添加单个实例
     * 必须提供name，其他属性不填时通过模型生成
     *
     * @param className 类名
     * @param name 实例名称（必填）
     * @param properties 已提供的属性（可选）
     * @return 完整的实例数据
     */
    public Map<String, String> manualAddInstance(String className, String name, Map<String, String> properties) {
        try {
            log.info("开始手动添加实例 - 类: {}, 名称: {}, 已提供属性: {}", className, name, properties);
            
            // 获取类定义
            SchemaDefinition classDefinition = schemaLoaderHelper.getClassDefinition(className);
            
            // 初始化属性Map
            Map<String, String> instanceData = new HashMap<>();
            instanceData.put("name", name);
            
            // 如果用户提供了属性，先添加这些属性
            if (properties != null && !properties.isEmpty()) {
                instanceData.putAll(properties);
            }
            
            // 获取类定义中的所有属性
            Map<String, String> propDefinitions = classDefinition.getProp();
            if (propDefinitions != null) {
                // 找出缺失的属性
                List<String> missingProps = new ArrayList<>();
                for (String propKey : propDefinitions.keySet()) {
                    if (!instanceData.containsKey(propKey)) {
                        missingProps.add(propKey);
                    }
                }
                
                // 如果有缺失的属性，调用LLM生成
                if (!missingProps.isEmpty()) {
                    log.info("以下属性未提供，将通过模型生成: {}", missingProps);
                    
                    // 构建提示词
                    String prompt = buildManualAddInstancePrompt(classDefinition, name, instanceData, missingProps);
                    
                    // 调用LLM生成缺失属性
                    Map<String, String> generatedProps = callLLMForSingleInstance(prompt, missingProps);
                    
                    // 合并生成的属性
                    instanceData.putAll(generatedProps);
                }
            }
            
            log.info("实例数据已完成: {}", instanceData);
            return instanceData;
            
        } catch (Exception e) {
            log.error("手动添加实例失败", e);
            throw new RuntimeException("手动添加实例失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 手动添加单个关系实例
     * @param startClass 起始类名
     * @param endClass 结束类名
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名称
     * @param endInstanceName 结束实例名称
     * @param properties 关系属性（可选）
     * @return 完整的关系数据
     */
    public Map<String, String> manualAddRelationshipInstance(String startClass, String endClass, 
                                                             String relationshipType,
                                                             String startInstanceName, 
                                                             String endInstanceName,
                                                             Map<String, String> properties) {
        try {
            log.info("开始手动添加关系实例 - 关系: {} -[{}]-> {}, 实例对: {} -[{}]-> {}, 已提供属性: {}", 
                startClass, relationshipType, endClass, startInstanceName, relationshipType, endInstanceName, properties);
            
            // 获取关系定义
            SchemaRelationshipDefinition relationshipDef = schemaLoaderHelper.getRelationship(startClass, endClass);
            if (relationshipDef == null) {
                throw new IllegalArgumentException("关系定义不存在: " + startClass + " -> " + endClass);
            }
            
            // 从关系定义中找到指定类型的关系
            SchemaRelationshipDefinition.RelationInfo relationInfo = null;
            if (relationshipDef.getRel() != null) {
                relationInfo = relationshipDef.getRel().stream()
                    .filter(r -> r.getType().equals(relationshipType))
                    .findFirst()
                    .orElse(null);
            }
            
            if (relationInfo == null) {
                throw new IllegalArgumentException("关系类型不存在: " + relationshipType);
            }
            
            // 初始化属性Map
            Map<String, String> relationshipData = new HashMap<>();
            
            // 如果用户提供了属性，先添加这些属性
            if (properties != null && !properties.isEmpty()) {
                relationshipData.putAll(properties);
            }
            
            // 获取关系定义中的所有属性
            Map<String, String> propDefinitions = relationInfo.getProp();
            
            // 如果关系定义没有属性，使用默认属性定义（description和weight）
            Map<String, String> effectivePropDefinitions = new HashMap<>();
            if (propDefinitions != null && !propDefinitions.isEmpty()) {
                effectivePropDefinitions.putAll(propDefinitions);
            } else {
                // 添加默认属性：description和weight
                effectivePropDefinitions.put("description", "关系描述，说明两个实例之间的具体关系");
                effectivePropDefinitions.put("weight", "关系权重，表示关系的可靠性和重要程度（0.0-1.0）");
                log.info("关系定义没有属性，将使用默认属性（description, weight）");
            }
            
            // 找出缺失的属性
            List<String> missingProps = new ArrayList<>();
            for (String propKey : effectivePropDefinitions.keySet()) {
                if (!relationshipData.containsKey(propKey)) {
                    missingProps.add(propKey);
                }
            }
            
            // 如果有缺失的属性，调用LLM生成
            if (!missingProps.isEmpty()) {
                log.info("以下关系属性未提供，将通过模型生成: {}", missingProps);
                
                // 为了传递给提示词构建方法，需要临时设置prop
                Map<String, String> originalProp = relationInfo.getProp();
                relationInfo.setProp(effectivePropDefinitions);
                
                // 构建提示词
                String prompt = buildManualAddRelationshipInstancePrompt(
                    startClass, endClass, relationshipType,
                    startInstanceName, endInstanceName,
                    relationInfo, relationshipData, missingProps
                );
                
                // 恢复原始prop
                relationInfo.setProp(originalProp);
                
                // 调用LLM生成缺失属性
                Map<String, String> generatedProps = callLLMForSingleInstance(prompt, missingProps);
                
                // 合并生成的属性
                relationshipData.putAll(generatedProps);
            }
            
            log.info("关系实例数据已完成: {}", relationshipData);
            return relationshipData;
            
        } catch (Exception e) {
            log.error("手动添加关系实例失败", e);
            throw new RuntimeException("手动添加关系实例失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 构建手动添加实例的提示词
     */
    private String buildManualAddInstancePrompt(SchemaDefinition definition, String name, 
                                               Map<String, String> providedProps, 
                                               List<String> missingProps) {
        String template = PromptReader.readPrompt(MANUAL_ADD_INSTANCE_PROMPT_TEMPLATE_PATH);
        
        // 准备已提供的属性部分（如果有）
        String providedPropertiesSection = "";
        if (!providedProps.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("## 已提供的属性\n");
            for (Map.Entry<String, String> entry : providedProps.entrySet()) {
                sb.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
            }
            providedPropertiesSection = sb.toString();
        }
        
        // 准备需要生成的属性列表
        StringBuilder missingPropsListBuilder = new StringBuilder();
        for (String propKey : missingProps) {
            String propDesc = definition.getProp().get(propKey);
            missingPropsListBuilder.append("- ").append(propKey).append(": ").append(propDesc).append("\n");
        }
        
        // 准备示例属性JSON
        StringBuilder examplePropsBuilder = new StringBuilder();
        boolean first = true;
        for (String propKey : missingProps) {
            if (!first) examplePropsBuilder.append(",\n");
            examplePropsBuilder.append("  \"").append(propKey).append("\": \"根据实例生成的值\"");
            first = false;
        }
        
        // 添加邻居上下文
        String neighborContext = buildNeighborContext(definition.getClassName());
        
        // 替换模板变量
        Map<String, String> variables = new HashMap<>();
        variables.put("className", definition.getClassName());
        variables.put("classDescription", definition.getMeta().getDescription());
        variables.put("instanceName", name);
        variables.put("providedPropertiesSection", providedPropertiesSection);
        variables.put("missingPropertiesList", missingPropsListBuilder.toString());
        variables.put("missingPropertiesNames", String.join(", ", missingProps));
        variables.put("exampleProperties", examplePropsBuilder.toString());
        variables.put("neighborContext", neighborContext);
        
        String prompt = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        
        return prompt;
    }
    
    /**
     * 构建手动添加关系实例的提示词
     */
    private String buildManualAddRelationshipInstancePrompt(String startClass, String endClass,
                                                           String relationshipType,
                                                           String startInstanceName, 
                                                           String endInstanceName,
                                                           SchemaRelationshipDefinition.RelationInfo relationInfo,
                                                           Map<String, String> providedProps,
                                                           List<String> missingProps) {
        String template = PromptReader.readPrompt(MANUAL_ADD_RELATIONSHIP_INSTANCE_PROMPT_TEMPLATE_PATH);
        
        // 准备已提供的属性部分（如果有）
        String providedPropertiesSection = "";
        if (!providedProps.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("## 已提供的属性\n");
            for (Map.Entry<String, String> entry : providedProps.entrySet()) {
                sb.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
            }
            providedPropertiesSection = sb.toString();
        }
        
        // 准备需要生成的属性列表
        Map<String, String> propDefinitions = relationInfo.getProp();
        StringBuilder missingPropsListBuilder = new StringBuilder();
        for (String propKey : missingProps) {
            String propDesc = propDefinitions != null ? propDefinitions.get(propKey) : propKey;
            missingPropsListBuilder.append("- ").append(propKey).append(": ").append(propDesc).append("\n");
        }
        
        // 准备示例属性JSON
        StringBuilder examplePropsBuilder = new StringBuilder();
        boolean first = true;
        for (String propKey : missingProps) {
            if (!first) examplePropsBuilder.append(",\n");
            examplePropsBuilder.append("  \"").append(propKey).append("\": \"根据关系实例生成的值\"");
            first = false;
        }
        
        // 替换模板变量
        Map<String, String> variables = new HashMap<>();
        variables.put("startClass", startClass);
        variables.put("endClass", endClass);
        variables.put("relationshipType", relationshipType);
        variables.put("relationshipDescription", relationInfo.getDescription());
        variables.put("startInstanceName", startInstanceName);
        variables.put("endInstanceName", endInstanceName);
        variables.put("providedPropertiesSection", providedPropertiesSection);
        variables.put("missingPropertiesList", missingPropsListBuilder.toString());
        variables.put("missingPropertiesNames", String.join(", ", missingProps));
        variables.put("exampleProperties", examplePropsBuilder.toString());
        
        String prompt = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        
        return prompt;
    }

    
    /**
     * 调用LLM为单个实例生成缺失属性
     */
    private Map<String, String> callLLMForSingleInstance(String prompt, List<String> expectedProps) {
        try {
            log.info("开始调用LLM生成缺失属性...");
            log.debug("发送给LLM的提示词: {}", prompt);
            
            StringBuilder responseBuilder = new StringBuilder();
            
            // 使用流式响应
            qWenMaxClient.prompt()
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
                        responseBuilder.append(content);
                        log.debug("LLM输出: {}", content);
                    }
                })
                .blockLast();
            
            String response = responseBuilder.toString();
            log.info("LLM响应完成: {}", response);
            
            // 提取JSON内容
            String jsonContent = extractJsonFromResponse(response);
            log.debug("提取的JSON内容: {}", jsonContent);
            
            // 解析JSON
            Map<String, Object> rawResult = objectMapper.readValue(jsonContent, 
                new TypeReference<Map<String, Object>>() {});
            
            // 转换为String Map
            Map<String, String> result = new HashMap<>();
            for (Map.Entry<String, Object> entry : rawResult.entrySet()) {
                Object value = entry.getValue();
                if (value != null) {
                    result.put(entry.getKey(), value.toString());
                }
            }
            
            log.info("成功生成缺失属性: {}", result);
            return result;
            
        } catch (Exception e) {
            log.error("调用LLM生成属性失败", e);
            throw new RuntimeException("生成属性失败", e);
        }
    }
    
    /**
     * 向量相似度查询
     * 
     * @param queryText 查询文本
     * @param className 类名（可选）
     * @param topK 返回的最大结果数量
     * @param threshold 相似度阈值
     * @return 相似节点列表
     */
    public List<Map<String, Object>> querySimilarNodes(String queryText, String className, 
                                                       int topK, double threshold) {
        log.info("向量相似度查询 - 文本: {}, 类名: {}, topK: {}, 阈值: {}", 
            queryText, className, topK, threshold);
        
        // 委托给VectorSearchService处理
        return vectorSearchService.querySimilarNodes(queryText, className, topK, threshold);
    }
    
    /**
     * 批量AI审核关系实例
     * 
     * @param startClass 起始类
     * @param endClass 目标类
     * @param relationshipType 关系类型
     * @param pendingRecords 待审核记录列表
     * @param additionalPrompt 额外的审核提示词
     * @return 审核建议列表
     */
    public List<Map<String, Object>> batchReviewRelationshipInstances(
            String startClass, 
            String endClass,
            String relationshipType,
            List<Map<String, Object>> pendingRecords,
            String additionalPrompt) {
        
        log.info("开始批量AI审核关系实例 - 关系: {} -[{}]-> {}, 待审核数量: {}", 
            startClass, relationshipType, endClass, pendingRecords.size());
        
        if (pendingRecords.isEmpty()) {
            return new ArrayList<>();
        }
        
        try {
            // 构建审核提示词
            String prompt = buildBatchReviewPrompt(
                startClass, endClass, relationshipType, pendingRecords, additionalPrompt);
            log.info("批量审核提示词: {}", prompt);
            
            // 调用LLM进行审核
            List<Map<String, Object>> reviewResults = callLLMForBatchReview(prompt);
            
            log.info("批量AI审核完成，共审核{}条记录", reviewResults.size());
            return reviewResults;
            
        } catch (Exception e) {
            log.error("批量AI审核失败", e);
            throw new RuntimeException("批量AI审核失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 构建批量审核提示词
     */
    private String buildBatchReviewPrompt(
            String startClass, 
            String endClass,
            String relationshipType,
            List<Map<String, Object>> pendingRecords,
            String additionalPrompt) throws Exception {
        
        // 加载提示词模板
        String template = PromptReader.readPrompt(BATCH_REVIEW_RELATIONSHIP_PROMPT_TEMPLATE_PATH);
        
        // 获取Schema定义
        SchemaDefinition startClassDef = schemaLoaderHelper.getClassDefinition(startClass);
        SchemaDefinition endClassDef = schemaLoaderHelper.getClassDefinition(endClass);
        
        // 获取关系定义
        SchemaRelationshipDefinition relationshipDef = schemaLoaderHelper
            .getRelationship(startClass, endClass);
        
        String relationshipDescription = "";
        String relationshipPropertiesStr = "无";
        
        if (relationshipDef != null && relationshipDef.getRel() != null) {
            // 遍历关系列表找到匹配的关系类型
            for (SchemaRelationshipDefinition.RelationInfo relInfo : relationshipDef.getRel()) {
                if (relInfo.getType().equals(relationshipType)) {
                    relationshipDescription = relInfo.getDescription() != null ? relInfo.getDescription() : "";
                    Map<String, String> properties = relInfo.getProp();
                    if (properties != null && !properties.isEmpty()) {
                        relationshipPropertiesStr = properties.entrySet().stream()
                            .map(e -> e.getKey() + ": " + e.getValue())
                            .collect(Collectors.joining("\n- ", "- ", ""));
                    }
                    break;
                }
            }
        }
        
        // 构建待审核记录列表的文本表示
        StringBuilder pendingRecordsBuilder = new StringBuilder();
        for (int i = 0; i < pendingRecords.size(); i++) {
            Map<String, Object> record = pendingRecords.get(i);
            pendingRecordsBuilder.append(String.format("%d. 记录ID: %s\n", i + 1, record.get("recordId")));
            pendingRecordsBuilder.append(String.format("   起始实例: %s\n", record.get("startName")));
            pendingRecordsBuilder.append(String.format("   目标实例: %s\n", record.get("endName")));
            
            @SuppressWarnings("unchecked")
            Map<String, Object> properties = (Map<String, Object>) record.get("properties");
            if (properties != null && !properties.isEmpty()) {
                pendingRecordsBuilder.append("   关系属性:\n");
                for (Map.Entry<String, Object> prop : properties.entrySet()) {
                    // 排除reason属性，不作为评估的一部分
                    if ("reason".equals(prop.getKey())) {
                        continue;
                    }
                    pendingRecordsBuilder.append(String.format("     - %s: %s\n", 
                        prop.getKey(), prop.getValue()));
                }
            }
            pendingRecordsBuilder.append("\n");
        }
        
        // 替换模板变量
        Map<String, String> variables = new HashMap<>();
        variables.put("startClass", startClass);
        variables.put("startClassDescription", 
            startClassDef.getMeta() != null && startClassDef.getMeta().getDescription() != null 
                ? startClassDef.getMeta().getDescription() : "");
        variables.put("endClass", endClass);
        variables.put("endClassDescription", 
            endClassDef.getMeta() != null && endClassDef.getMeta().getDescription() != null 
                ? endClassDef.getMeta().getDescription() : "");
        variables.put("relationshipType", relationshipType);
        variables.put("relationshipDescription", relationshipDescription);
        variables.put("relationshipProperties", relationshipPropertiesStr);
        variables.put("additionalPrompt", additionalPrompt != null && !additionalPrompt.trim().isEmpty() 
            ? additionalPrompt : "无额外要求");
        variables.put("pendingRecords", pendingRecordsBuilder.toString());
        
        String prompt = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue());
        }

        return prompt;
    }
    
    /**
     * 调用LLM进行批量审核
     */
    private List<Map<String, Object>> callLLMForBatchReview(String prompt) {
        try {
            log.info("开始调用LLM进行批量审核...");
            log.debug("发送给LLM的提示词: {}", prompt);
            
            StringBuilder responseBuilder = new StringBuilder();
            
            // 使用流式响应
            qWenMaxClient.prompt()
                .user(prompt)
                .stream()
                .chatResponse()
                .doOnNext(chatResponse -> {
                    String content = chatResponse.getResult().getOutput().getText();
                    if (content != null && !content.trim().isEmpty()) {
                        responseBuilder.append(content);
                        log.debug("LLM输出: {}", content);
                    }
                })
                .blockLast();
            
            String response = responseBuilder.toString();
            log.info("LLM审核响应完成: {}", response);
            
            // 提取JSON内容
            String jsonContent = extractJsonFromResponse(response);
            log.debug("提取的JSON内容: {}", jsonContent);
            
            // 解析JSON
            List<Map<String, Object>> result = objectMapper.readValue(jsonContent, 
                new TypeReference<List<Map<String, Object>>>() {});
            
            log.info("成功解析审核结果，共{}条", result.size());
            return result;
            
        } catch (Exception e) {
            log.error("调用LLM批量审核失败", e);
            throw new RuntimeException("批量审核失败", e);
        }
    }
    
    /**
     * 批量AI审核节点实例
     * 
     * @param className 类名
     * @param pendingRecords 待审核记录列表
     * @param additionalPrompt 额外的审核提示词
     * @return 审核建议列表
     */
    public List<Map<String, Object>> batchReviewNodeInstances(
            String className, 
            List<Map<String, Object>> pendingRecords,
            String additionalPrompt) {
        
        log.info("开始批量AI审核节点实例 - 类: {}, 待审核数量: {}", className, pendingRecords.size());
        
        if (pendingRecords.isEmpty()) {
            return new ArrayList<>();
        }
        
        try {
            // 构建审核提示词
            String prompt = buildNodeBatchReviewPrompt(className, pendingRecords, additionalPrompt);
            log.info("批量审核提示词: {}", prompt);
            
            // 调用LLM进行审核
            List<Map<String, Object>> reviewResults = callLLMForBatchReview(prompt);
            
            log.info("批量AI审核完成，共审核{}条记录", reviewResults.size());
            return reviewResults;
            
        } catch (Exception e) {
            log.error("批量AI审核失败", e);
            throw new RuntimeException("批量AI审核失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 构建节点实例批量审核提示词
     */
    private String buildNodeBatchReviewPrompt(
            String className, 
            List<Map<String, Object>> pendingRecords,
            String additionalPrompt) throws Exception {
        
        // 加载提示词模板
        String template = PromptReader.readPrompt(BATCH_REVIEW_NODE_PROMPT_TEMPLATE_PATH);
        
        // 获取Schema定义
        SchemaDefinition classDef = schemaLoaderHelper.getClassDefinition(className);
        
        String classDescription = classDef.getMeta() != null && classDef.getMeta().getDescription() != null 
            ? classDef.getMeta().getDescription() : "";
        
        String classPropertiesStr = "无";
        Map<String, String> properties = classDef.getProp();
        if (properties != null && !properties.isEmpty()) {
            classPropertiesStr = properties.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("\n- ", "- ", ""));
        }
        
        // 构建待审核记录列表的文本表示
        StringBuilder pendingRecordsBuilder = new StringBuilder();
        for (int i = 0; i < pendingRecords.size(); i++) {
            Map<String, Object> record = pendingRecords.get(i);
            pendingRecordsBuilder.append("\n### 记录").append(i + 1).append("\n");
            pendingRecordsBuilder.append("- recordId: ").append(record.get("recordId")).append("\n");
            pendingRecordsBuilder.append("- instanceName: ").append(record.get("instanceName")).append("\n");
            
            Object description = record.get("description");
            if (description != null && !description.toString().isEmpty()) {
                pendingRecordsBuilder.append("- description: ").append(description).append("\n");
            }
            
            @SuppressWarnings("unchecked")
            Map<String, Object> props = (Map<String, Object>) record.get("properties");
            if (props != null && !props.isEmpty()) {
                pendingRecordsBuilder.append("- properties:\n");
                for (Map.Entry<String, Object> prop : props.entrySet()) {
                    pendingRecordsBuilder.append("  * ").append(prop.getKey()).append(": ")
                        .append(prop.getValue()).append("\n");
                }
            }
        }
        
        // 替换模板变量
        Map<String, String> variables = new HashMap<>();
        variables.put("className", className);
        variables.put("classDescription", classDescription);
        variables.put("classProperties", classPropertiesStr);
        variables.put("additionalPrompt", additionalPrompt != null && !additionalPrompt.trim().isEmpty() 
            ? additionalPrompt : "无额外要求");
        variables.put("pendingRecords", pendingRecordsBuilder.toString());
        
        String prompt = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        
        return prompt;
    }
}
