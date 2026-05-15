package com.mufeng.agenthub.biz.service.knowledgegraphschema.helper;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.InstanceData;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.RelationshipData;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.SchemaConstants;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.VectorConfig;
import com.mufeng.agenthub.biz.service.hmschemegraph.KnowledgeGraphRepository;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.WriteOperation;
// 移除向量数据库相关导入，直接使用实体节点存储向量
import com.mufeng.agenthub.infrastructure.starter.vectordb.VectorDbOps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Neo4j服务 - 负责与Neo4j数据库的交互
 * 
 * 重构说明：内部实现已迁移到Repository和Service层，保持公共接口向后兼容
 *
 * @author System
 * @since 2025-09-27
 */
@Slf4j
@Service
public class Neo4jHelper {
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;

    @Autowired
    private VectorDbOps vectorDbOps;
    
    @Autowired
    private EmbeddingHelper embeddingHelper;

    @Autowired
    private VectorConfig vectorConfig;
    
    // 新架构的依赖注入
    @Autowired
    private KnowledgeGraphRepository repository;
    
    @Autowired
    private com.mufeng.agenthub.biz.service.knowledgegraphschema.service.VectorSearchService vectorSearchService;
    
    @Autowired
    private com.mufeng.agenthub.biz.service.knowledgegraphschema.service.IndexManagementService indexManagementService;
    
    @Autowired
    private com.mufeng.agenthub.biz.service.knowledgegraphschema.service.DataCleanupService dataCleanupService;


    // 移除向量数据库相关依赖，直接使用实体节点存储向量
    
    // 初始化和销毁逻辑已移至KnowledgeGraphConfig中统一管理
    
    /**
     * 获取带命名空间前缀的label
     * 
     * @param label 原始label
     * @return 带命名空间前缀的label
     */
    public String getLabelWithNamespace(String label) {
        return knowledgeGraphOps.getLabelWithNamespace(label);
    }
    
    /**
     * 获取已存在的实例
     */
    public List<String> getExistingInstances(String className) {
        return repository.findInstanceNamesByClass(className);
    }
    
    /**
     * 获取已存在的关系
     */
    public List<RelationshipData> getExistingRelationships(String startClass, String endClass) {
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String endLabelWithNamespace = getLabelWithNamespace(endClass);
        String cypher = String.format(
            "MATCH (a:`%s`)-[r]->(b:`%s`) " +
            "RETURN a.name AS startName, b.name AS endName, type(r) AS relType, properties(r) AS props",
            startLabelWithNamespace, endLabelWithNamespace
        );
        
        List<Map<String, Object>> records = knowledgeGraphOps.executeQuery(cypher);
        List<RelationshipData> relationships = new ArrayList<>();
        
        for (Map<String, Object> record : records) {
            RelationshipData rel = new RelationshipData(
                startClass,
                (String) record.get("startName"),
                endClass,
                (String) record.get("endName"),
                (String) record.get("relType")
            );
            
            // 设置属性
            Object propsObj = record.get("props");
            if (propsObj != null && propsObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> props = (Map<String, Object>) propsObj;
                rel.setProperties(props);
            }
            
            relationships.add(rel);
        }
        
        log.info("从Neo4j中获取到{}个关系", relationships.size());
        return relationships;
    }
    
    /**
     * 导入实例（向量直接存储在实体节点中）
     */
    public int importInstances(List<InstanceData> instances) {
        if (instances == null || instances.isEmpty()) {
            return 0;
        }
        
        List<WriteOperation> operations = new ArrayList<>();
        
        for (InstanceData instance : instances) {
            // 检查是否已存在（基于向量相似度或名称）
            if (checkInstanceExistsWithVector(instance)) {
                log.debug("实例已存在，跳过: {} - {}", 
                    instance.getClassName(), instance.getName());
                continue;
            }
            
            // 创建节点参数（包含向量数据）
            Map<String, Object> instanceProps = createInstanceParams(instance);
            Map<String, Object> params = new HashMap<>();
            params.put("props", instanceProps);
            String labelWithNamespace = getLabelWithNamespace(instance.getClassName());
            String cypher = String.format("CREATE (n:`%s` $props)", labelWithNamespace);
            operations.add(new WriteOperation(cypher, params));
        }
        
        // 批量导入节点（向量已包含在节点属性中）
        int imported = 0;
        if (!operations.isEmpty()) {
            imported = knowledgeGraphOps.executeBatchWrite(operations);
            log.info("成功导入{}个实例节点（含向量）", imported);
        }
        
        log.info("导入完成：总计{}个实例（共{}个）", imported, instances.size());
        return imported;
    }
    
    /**
     * 导入单个实例到Neo4j
     * 
     * @param className 类名
     * @param instanceData 实例数据
     * @return 是否导入成功
     */
    public boolean importSingleInstance(String className, Map<String, String> instanceData) {
        try {
            String name = instanceData.get("name");
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("实例名称不能为空");
            }
            
            // 转换为InstanceData对象
            InstanceData instance = new InstanceData(className, name);
            instance.setDescription(instanceData.get("description"));
            
            // 设置其他属性
            Map<String, Object> properties = new HashMap<>();
            String dataSourceId = null;
            for (Map.Entry<String, String> entry : instanceData.entrySet()) {
                String key = entry.getKey();
                if ("dataSourceId".equals(key)) {
                    dataSourceId = entry.getValue();
                } else if (!"name".equals(key) && !"description".equals(key)) {
                    properties.put(key, entry.getValue());
                }
            }
            instance.setProperties(properties);
            instance.setDataSourceId(dataSourceId);
            
            // 检查是否已存在
            if (checkInstanceExistsWithVector(instance)) {
                log.warn("实例已存在，跳过导入: {} - {}", className, name);
                return false;
            }
            
            // 创建节点参数（包含向量数据）
            Map<String, Object> instanceProps = createInstanceParams(instance);
            Map<String, Object> params = new HashMap<>();
            params.put("props", instanceProps);
            String labelWithNamespace = getLabelWithNamespace(className);
            String cypher = String.format("CREATE (n:`%s` $props)", labelWithNamespace);
            
            // 执行导入
            List<WriteOperation> operations = new ArrayList<>();
            operations.add(new WriteOperation(cypher, params));
            int result = knowledgeGraphOps.executeBatchWrite(operations);
            
            if (result > 0) {
                log.info("成功导入单个实例: {} - {}", className, name);
                return true;
            } else {
                log.warn("导入单个实例失败: {} - {}", className, name);
                return false;
            }
        } catch (Exception e) {
            String name = instanceData.get("name");
            log.error("导入单个实例时发生错误: {} - {}", className, name, e);
            throw new RuntimeException("导入单个实例失败", e);
        }
    }
    
    /**
     * 导入单个关系实例
     * @param startClass 起始类名
     * @param endClass 结束类名
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名称
     * @param endInstanceName 结束实例名称
     * @param relationshipData 关系属性数据
     * @return 是否导入成功
     */
    public boolean importSingleRelationshipInstance(String startClass, String endClass, 
                                                   String relationshipType,
                                                   String startInstanceName, 
                                                   String endInstanceName,
                                                   Map<String, String> relationshipData) {
        try {
            log.info("开始导入单个关系实例: {} -[{}]-> {}", startInstanceName, relationshipType, endInstanceName);
            
            // 检查起始和结束实例是否存在
            if (!knowledgeGraphOps.nodeExists(startClass, "name", knowledgeGraphOps.normalize(startInstanceName))) {
                throw new IllegalArgumentException("起始实例不存在: " + startInstanceName);
            }
            if (!knowledgeGraphOps.nodeExists(endClass, "name", knowledgeGraphOps.normalize(endInstanceName))) {
                throw new IllegalArgumentException("结束实例不存在: " + endInstanceName);
            }
            
            // 检查关系是否已存在
            if (checkRelationshipInstanceExists(startClass, endClass, relationshipType, 
                                               startInstanceName, endInstanceName)) {
                log.warn("关系实例已存在，跳过导入: {} -[{}]-> {}", 
                    startInstanceName, relationshipType, endInstanceName);
                return false;
            }
            
            // 创建关系参数
            Map<String, Object> props = new HashMap<>();
            if (relationshipData != null) {
                for (Map.Entry<String, String> entry : relationshipData.entrySet()) {
                    props.put(entry.getKey(), entry.getValue());
                }
            }
            
            Map<String, Object> params = new HashMap<>();
            params.put("startValue", knowledgeGraphOps.normalize(startInstanceName));
            params.put("endValue", knowledgeGraphOps.normalize(endInstanceName));
            params.put("props", props);
            
            // 创建Cypher语句
            String startLabelWithNamespace = getLabelWithNamespace(startClass);
            String endLabelWithNamespace = getLabelWithNamespace(endClass);
            String cypher = String.format(
                "MATCH (a:`%s`) WHERE a.%s = $startValue " +
                "MATCH (b:`%s`) WHERE b.%s = $endValue " +
                "CREATE (a)-[r:`%s` $props]->(b)",
                startLabelWithNamespace, "name",
                endLabelWithNamespace, "name",
                relationshipType
            );
            
            // 执行导入
            List<WriteOperation> operations = new ArrayList<>();
            operations.add(new WriteOperation(cypher, params));
            int result = knowledgeGraphOps.executeBatchWrite(operations);
            
            if (result > 0) {
                log.info("成功导入单个关系实例: {} -[{}]-> {}", 
                    startInstanceName, relationshipType, endInstanceName);
                return true;
            } else {
                log.warn("导入单个关系实例失败: {} -[{}]-> {}", 
                    startInstanceName, relationshipType, endInstanceName);
                return false;
            }
        } catch (Exception e) {
            log.error("导入单个关系实例时发生错误: {} -[{}]-> {}", 
                startInstanceName, relationshipType, endInstanceName, e);
            throw new RuntimeException("导入单个关系实例失败", e);
        }
    }
    
    /**
     * 检查关系实例是否存在
     * @param startClass 起始类名
     * @param endClass 结束类名
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名称
     * @param endInstanceName 结束实例名称
     * @return 是否存在
     */
    public boolean checkRelationshipInstanceExists(String startClass, String endClass, 
                                                   String relationshipType,
                                                   String startInstanceName, 
                                                   String endInstanceName) {
        return knowledgeGraphOps.relationshipExists(
            startClass, "name", knowledgeGraphOps.normalize(startInstanceName),
            endClass, "name", knowledgeGraphOps.normalize(endInstanceName),
            relationshipType);
    }
    
    /**
     * 导入关系
     */
    public int importRelationships(List<RelationshipData> relationships) {
        if (relationships == null || relationships.isEmpty()) {
            return 0;
        }
        
        List<WriteOperation> operations = new ArrayList<>();
        
        for (RelationshipData relationship : relationships) {
            // 检查节点是否存在
            if (!checkNodesExist(relationship)) {
                log.warn("关系的节点不存在，跳过: {} -> {}", 
                    relationship.getStartInstance(), 
                    relationship.getEndInstance());
                continue;
            }
            
            // 检查关系是否已存在
            if (checkRelationshipExists(relationship)) {
                log.debug("关系已存在，跳过: {} -[{}]-> {}", 
                    relationship.getStartInstance(),
                    relationship.getRelationshipType(),
                    relationship.getEndInstance());
                continue;
            }
            
            // 创建关系
            Map<String, Object> params = createRelationshipParams(relationship);
            String startLabelWithNamespace = getLabelWithNamespace(relationship.getStartClass());
            String endLabelWithNamespace = getLabelWithNamespace(relationship.getEndClass());
            String cypher = String.format(
                "MATCH (a:`%s`) WHERE a.%s = $startValue " +
                "MATCH (b:`%s`) WHERE b.%s = $endValue " +
                "CREATE (a)-[r:`%s` $props]->(b)",
                startLabelWithNamespace, "name",
                endLabelWithNamespace, "name",
                relationship.getRelationshipType()
            );
            operations.add(new WriteOperation(cypher, params));
        }
        
        int imported = knowledgeGraphOps.executeBatchWrite(operations);
        log.info("成功导入{}个关系（共{}个）", imported, relationships.size());
        return imported;
    }
    

    /**
     * 使用向量数据库检查实例是否存在
     */
    private boolean checkInstanceExistsWithVector(InstanceData instance) {
        // 首先进行传统的名称匹配检查
        String normalizedName = knowledgeGraphOps.normalize(instance.getName());
        if (knowledgeGraphOps.nodeExists(instance.getClassName(), 
            SchemaConstants.NAME_PROPERTY_KEY, normalizedName)) {
            return true;
        }
        
        // 使用向量进行相似度检查
        return checkInstanceExistsBySimilarityVector(instance);
    }
    
    /**
     * 基于实体节点向量检查实例是否存在
     */
    private boolean checkInstanceExistsBySimilarityVector(InstanceData instance) {
        // 优先使用实例中已有的向量，如果没有则生成
        double[] queryVector = instance.getEmbedding();
        if (queryVector == null || queryVector.length == 0) {
            log.debug("实例 '{}' 没有预生成向量，现在生成", instance.getName());
            queryVector = embeddingHelper.generateNodeEmbedding(
                instance.getClassName(), 
                instance.getName(), 
                instance.getDescription()
            );
            // 将生成的向量保存到实例中，避免后续重复生成
            instance.setEmbedding(queryVector);
        }
        
        if (queryVector.length == 0) {
            return false;
        }
        
        // 直接在实体节点上进行向量相似度查询
        // 使用带命名空间的标签名生成索引名，确保与创建索引时一致
        String labelWithNamespace = getLabelWithNamespace(instance.getClassName());
        String indexName = vectorDbOps.getIndexName(labelWithNamespace);

        // 确保向量索引存在
        ensureVectorIndexExists(instance.getClassName(), indexName);

        // 使用Neo4j向量索引查询相似实例
        List<Double> queryVectorList = Arrays.stream(queryVector).boxed().collect(Collectors.toList());

        String cypher = String.format(
                "CALL db.index.vector.queryNodes('%s', 1, $queryVector) " +
                        "YIELD node, score " +
                        "WHERE score >= $threshold " +
                        "RETURN node.%s as name, score",
                indexName, SchemaConstants.NAME_PROPERTY_KEY
        );

        List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher,
                Map.of("queryVector", queryVectorList, "threshold", vectorConfig.getSimilarityThreshold()));

        if (!results.isEmpty()) {
            Map<String, Object> result = results.get(0);
            Double score = (Double) result.get("score");

            log.info("发现相似实例: '{}'  向量相似度为 {}",
                    instance.getName(), score);
            return true;
        }
        
        return false;
    }
    
    /**
     * 检查指定实例名在指定类中是否有相似节点（公共方法）
     */
    public boolean hasSimilarInstance(String className, String instanceName) {
        return vectorSearchService.hasSimilarInstance(className, instanceName);
    }
    
    /**
     * 使用预生成的向量检查指定实例名在指定类中是否有相似节点
     */
    public boolean hasSimilarInstanceWithVector(String className, String instanceName, double[] queryVector) {
        return vectorSearchService.hasSimilarInstanceWithVector(className, instanceName, queryVector);
    }
    
    /**
     * 确保向量索引存在
     */
    private void ensureVectorIndexExists(String className, String indexName) {
        indexManagementService.ensureVectorIndexExists(className, indexName);
    }
    

    /**
     * 创建实例参数（包含向量数据）
     */
    private Map<String, Object> createInstanceParams(InstanceData instance) {
        // 归一化处理
        String normalizedName = knowledgeGraphOps.normalize(instance.getName());
        
        Map<String, Object> params = new HashMap<>();
        params.put(SchemaConstants.NAME_PROPERTY_KEY, normalizedName);
        params.put(SchemaConstants.DESCRIPTION_PROPERTY_KEY, instance.getDescription());
        
        // 优先使用实例中已有的向量，如果没有则生成
        double[] vector = instance.getEmbedding();
        if (vector == null || vector.length == 0) {
            log.debug("实例 '{}' 没有预生成向量，现在生成", instance.getName());
            vector = embeddingHelper.generateNodeEmbedding(
                instance.getClassName(), 
                instance.getName(), 
                instance.getDescription()
            );
            // 将生成的向量保存到实例中
            instance.setEmbedding(vector);
        }
        
        if (vector.length > 0) {
            // 存储为List<Double>格式，用于向量索引
            List<Double> vectorList = Arrays.stream(vector).boxed().collect(Collectors.toList());
            params.put("embedding", vectorList);
        }
        
        // 添加其他属性
        if (instance.getProperties() != null) {
            params.putAll(instance.getProperties());
        }
        
        // 添加数据来源ID
        if (instance.getDataSourceId() != null) {
            params.put("dataSourceId", instance.getDataSourceId());
        }
        
        log.debug("创建实例: {} - {}", instance.getClassName(), normalizedName);
        return params;
    }
    
    /**
     * 检查节点是否存在
     */
    private boolean checkNodesExist(RelationshipData relationship) {
        // 检查起始节点
        boolean startExists = knowledgeGraphOps.nodeExists(relationship.getStartClass(), 
            "name", knowledgeGraphOps.normalize(relationship.getStartInstance()));
        
        if (!startExists) {
            return false;
        }
        
        // 检查目标节点
        return knowledgeGraphOps.nodeExists(relationship.getEndClass(), 
            "name", knowledgeGraphOps.normalize(relationship.getEndInstance()));
    }
    
    /**
     * 检查关系是否存在
     */
    private boolean checkRelationshipExists(RelationshipData relationship) {
        return knowledgeGraphOps.relationshipExists(
            relationship.getStartClass(), "name", knowledgeGraphOps.normalize(relationship.getStartInstance()),
            relationship.getEndClass(), "name", knowledgeGraphOps.normalize(relationship.getEndInstance()),
            relationship.getRelationshipType());
    }
    
    /**
     * 创建关系参数
     */
    private Map<String, Object> createRelationshipParams(RelationshipData relationship) {
        Map<String, Object> props = relationship.getProperties() != null ?
            relationship.getProperties() : new HashMap<>();
        
        // 添加数据来源ID
        if (relationship.getDataSourceId() != null) {
            props.put("dataSourceId", relationship.getDataSourceId());
        }
        
        Map<String, Object> params = new HashMap<>();
        params.put("startValue", knowledgeGraphOps.normalize(relationship.getStartInstance()));
        params.put("endValue", knowledgeGraphOps.normalize(relationship.getEndInstance()));
        params.put("props", props);
        
        log.debug("创建关系: {} -[{}]-> {}",
            relationship.getStartInstance(),
            relationship.getRelationshipType(),
            relationship.getEndInstance());
        
        return params;
    }
    
    /**
     * 清理向量索引
     */
    public int cleanupVectorIndexes(String className) {
        return indexManagementService.cleanupVectorIndexes(className);
    }
    
    /**
     * 清理向量数据
     */
    public int cleanupVectorData(String className) {
        return dataCleanupService.cleanupVectorData(className);
    }
    
    /**
     * 清理所有节点数据
     */
    public int cleanupAllNodes() {
        return dataCleanupService.cleanupAllNodes();
    }
    
    /**
     * 清理所有关系数据
     */
    public int cleanupAllRelationships() {
        return dataCleanupService.cleanupAllRelationships();
    }
    
    
    /**
     * 校验删除节点前的依赖关系
     */
    public Map<String, Object> validateNodeDeletion(String className) {
        return repository.validateNodeDeletion(className);
    }
    
    /**
     * 校验删除关系前的依赖关系
     */
    public Map<String, Object> validateRelationshipDeletion(String startClass, String endClass, String relationshipType) {
        return repository.validateRelationshipDeletion(startClass, endClass, relationshipType);
    }
    
    /**
     * 删除节点类及其相关数据
     */
    public Map<String, Object> deleteNode(String className, boolean cascadeDelete) {
        Map<String, Object> result = repository.deleteNode(className, cascadeDelete);
        
        // 删除向量索引
        if ((Boolean) result.get("success")) {
            int deletedVectorIndexes = cleanupVectorIndexes(className);
            result.put("deletedVectorIndexes", deletedVectorIndexes);
        }
        
        return result;
    }
    
    /**
     * 删除关系类型及其相关数据
     */
    public Map<String, Object> deleteRelationship(String startClass, String endClass, String relationshipType, boolean cascadeDelete) {
        return repository.deleteRelationship(startClass, endClass, relationshipType, cascadeDelete);
    }
    
    /**
     * 获取数据库统计信息
     */
    public Map<String, Object> getDatabaseStats() {
        Map<String, Object> stats = repository.getDatabaseStats();
        
        // 获取向量索引数量
        List<String> vectorIndexes = vectorSearchService.getExistingVectorIndexes();
        stats.put("vectorIndexCount", vectorIndexes.size());
        stats.put("vectorIndexes", vectorIndexes);
        
        // 获取向量数据数量
        String vectorCountCypher = String.format(
            "MATCH (n) WHERE n.%s IS NOT NULL RETURN count(n) as vectorCount",
            vectorConfig.getVectorProperty()
        );
        List<Map<String, Object>> vectorResults = repository.executeQuery(vectorCountCypher);
        if (!vectorResults.isEmpty()) {
            stats.put("vectorDataCount", vectorResults.get(0).get("vectorCount"));
        }
        
        return stats;
    }
    
    /**
     * 获取指定类的所有实例
     * @param className 类名
     * @return 实例列表，每个实例包含所有属性
     */
    public List<Map<String, Object>> getInstancesByClass(String className) {
        return repository.findInstancesWithPropertiesByClass(className);
    }
    
    /**
     * 获取指定类的所有实例（优化版本）
     * @param className 类名
     * @return 实例列表，只包含name和description字段以提升性能
     */
    public List<Map<String, Object>> getInstancesByClassOptimized(String className) {
        return repository.findInstancesOptimizedByClass(className);
    }
    
    /**
     * 获取指定关系的所有实例对
     * @param startClass 起始类名
     * @param endClass 目标类名
     * @param relationshipType 关系类型
     * @return 关系实例列表，每个包含起始节点、目标节点和关系属性
     */
    public List<Map<String, Object>> getRelationshipInstances(String startClass, String endClass, String relationshipType) {
        return repository.findRelationshipInstances(startClass, endClass, relationshipType);
    }
    
    /**
     * 获取指定关系的所有实例对（优化版本）
     * @param startClass 起始类名
     * @param endClass 目标类名
     * @param relationshipType 关系类型
     * @return 关系实例列表，只包含必要字段以提升性能
     */
    public List<Map<String, Object>> getRelationshipInstancesOptimized(String startClass, String endClass, String relationshipType) {
        return repository.findRelationshipInstances(startClass, endClass, relationshipType);
    }
    
    /**
     * 删除实例及其相关关系
     * @param className 类名
     * @param instanceName 实例名称
     * @param cascadeDelete 是否级联删除相关关系
     * @return 删除结果
     */
    public Map<String, Object> deleteInstance(String className, String instanceName, boolean cascadeDelete) {
        return repository.deleteInstance(className, instanceName, cascadeDelete);
    }

    /**
     * 删除关系实例
     * @param startClass 起始类名
     * @param endClass 目标类名
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名称
     * @param endInstanceName 目标实例名称
     * @return 删除结果
     */
    public Map<String, Object> deleteRelationshipInstance(String startClass, String endClass, String relationshipType, 
                                                         String startInstanceName, String endInstanceName) {
        return repository.deleteRelationshipInstance(startClass, endClass, relationshipType, startInstanceName, endInstanceName);
    }
    
    /**
     * 更新关系实例属性
     * @param startClass 起始类名
     * @param endClass 目标类名
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名称
     * @param endInstanceName 目标实例名称
     * @param properties 新的关系属性
     * @return 更新结果
     */
    public Map<String, Object> updateRelationshipInstanceProperties(String startClass, String endClass, String relationshipType, 
                                                                  String startInstanceName, String endInstanceName, Map<String, String> properties) {
        return repository.updateRelationshipInstanceProperties(startClass, endClass, relationshipType, startInstanceName, endInstanceName, properties);
    }
    
    /**
     * 获取关系实例属性（从图谱直接查询）
     * @param startClass 起始类名
     * @param endClass 目标类名
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名称
     * @param endInstanceName 目标实例名称
     * @return 关系属性Map
     */
    public Map<String, Object> getRelationshipProperties(String startClass, String endClass, String relationshipType,
                                                        String startInstanceName, String endInstanceName) {
        String startLabel = getLabelWithNamespace(startClass);
        String endLabel = getLabelWithNamespace(endClass);
        String relType = getLabelWithNamespace(relationshipType);
        
        String cypher = String.format(
            "MATCH (a:`%s` {name: $startName})-[r:`%s`]->(b:`%s` {name: $endName}) " +
            "RETURN properties(r) AS props",
            startLabel, relType, endLabel
        );
        
        Map<String, Object> params = new HashMap<>();
        params.put("startName", startInstanceName);
        params.put("endName", endInstanceName);
        
        List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher, params);
        if (results != null && !results.isEmpty()) {
            Object props = results.get(0).get("props");
            if (props instanceof Map) {
                return (Map<String, Object>) props;
            }
        }
        return new HashMap<>();
    }
    
    /**
     * 获取节点实例属性（从图谱直接查询）
     * @param className 类名
     * @param instanceName 实例名称
     * @return 节点属性Map
     */
    public Map<String, Object> getNodeProperties(String className, String instanceName) {
        String label = getLabelWithNamespace(className);
        
        String cypher = String.format(
            "MATCH (n:`%s` {name: $name}) RETURN properties(n) AS props",
            label
        );
        
        Map<String, Object> params = new HashMap<>();
        params.put("name", instanceName);
        
        List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher, params);
        if (results != null && !results.isEmpty()) {
            Object props = results.get(0).get("props");
            if (props instanceof Map) {
                return (Map<String, Object>) props;
            }
        }
        return new HashMap<>();
    }
}
