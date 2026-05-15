package com.mufeng.agenthub.biz.service.hmschemegraph;

import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.WriteOperation;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识图谱数据访问Repository
 * 统一封装所有Neo4j数据访问操作，提供领域对象级别的查询和持久化能力
 * 
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Repository
public class KnowledgeGraphRepository {
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;
    
    // ==================== 实例相关操作 ====================
    
    /**
     * 查询指定类的所有实例名称
     * 
     * @param className 类名
     * @return 实例名称列表
     */
    public List<String> findInstanceNamesByClass(String className) {
        String labelWithNamespace = getLabelWithNamespace(className);
        String cypher = "MATCH (n:`" + labelWithNamespace + "`) RETURN n.name AS name ORDER BY name";
        
        List<Map<String, Object>> records = knowledgeGraphOps.executeQuery(cypher);
        List<String> instances = new ArrayList<>();
        
        for (Map<String, Object> record : records) {
            String name = (String) record.get("name");
            if (name != null) {
                instances.add(name);
            }
        }
        
        log.debug("从类'{}'查询到{}个实例名称", className, instances.size());
        return instances;
    }
    
    /**
     * 查询指定类的所有实例（包含所有属性）
     * 
     * @param className 类名
     * @return 实例属性Map列表
     */
    public List<Map<String, Object>> findInstancesWithPropertiesByClass(String className) {
        String labelWithNamespace = getLabelWithNamespace(className);
        String cypher = String.format("MATCH (n:`%s`) RETURN properties(n) AS instance", labelWithNamespace);
        
        List<Map<String, Object>> records = knowledgeGraphOps.executeQuery(cypher);
        List<Map<String, Object>> instances = new ArrayList<>();
        
        for (Map<String, Object> record : records) {
            @SuppressWarnings("unchecked")
            Map<String, Object> instanceProps = (Map<String, Object>) record.get("instance");
            if (instanceProps != null) {
                instances.add(instanceProps);
            }
        }
        
        log.debug("从类'{}'查询到{}个实例（含属性）", className, instances.size());
        return instances;
    }
    
    /**
     * 查询指定类的所有实例（优化版：只查name和description）
     * 
     * @param className 类名
     * @return 实例Map列表，只包含name和description
     */
    public List<Map<String, Object>> findInstancesOptimizedByClass(String className) {
        String labelWithNamespace = getLabelWithNamespace(className);
        String cypher = String.format(
            "MATCH (n:`%s`) RETURN n.name AS name, n.description AS description, n.dataSourceId AS dataSourceId ORDER BY name", 
            labelWithNamespace
        );
        
        List<Map<String, Object>> instances = knowledgeGraphOps.executeQuery(cypher);
        log.debug("从类'{}'查询到{}个实例（优化查询）", className, instances.size());
        return instances;
    }
    
    /**
     * 检查实例是否存在
     * 
     * @param className 类名
     * @param instanceName 实例名称（标准化后的）
     * @return 是否存在
     */
    public boolean instanceExists(String className, String instanceName) {
        return knowledgeGraphOps.nodeExists(className, "name", instanceName);
    }
    
    /**
     * 删除实例（支持级联删除关系）
     * 
     * @param className 类名
     * @param instanceName 实例名称
     * @param cascadeDelete 是否级联删除关系
     * @return 删除结果
     */
    public Map<String, Object> deleteInstance(String className, String instanceName, boolean cascadeDelete) {
        Map<String, Object> result = new HashMap<>();
        int deletedInstances = 0;
        int deletedRelationships = 0;
        
        String labelWithNamespace = getLabelWithNamespace(className);
        
        try {
            if (cascadeDelete) {
                // 删除该实例的所有出边关系
                String deleteOutgoingCypher = 
                    "MATCH (n:`" + labelWithNamespace + "` {name: $instanceName})-[r]->() " +
                    "DELETE r " +
                    "RETURN count(r) as deletedCount";
                Map<String, Object> params = new HashMap<>();
                params.put("instanceName", instanceName);
                List<Map<String, Object>> outgoingResults = knowledgeGraphOps.executeQuery(deleteOutgoingCypher, params);
                if (!outgoingResults.isEmpty()) {
                    deletedRelationships = ((Number) outgoingResults.get(0).get("deletedCount")).intValue();
                }
                
                // 删除指向该实例的所有入边关系
                String deleteIncomingCypher = 
                    "MATCH ()-[r]->(n:`" + labelWithNamespace + "` {name: $instanceName}) " +
                    "DELETE r " +
                    "RETURN count(r) as deletedCount";
                List<Map<String, Object>> incomingResults = knowledgeGraphOps.executeQuery(deleteIncomingCypher, params);
                if (!incomingResults.isEmpty()) {
                    deletedRelationships += ((Number) incomingResults.get(0).get("deletedCount")).intValue();
                }
            }
            
            // 删除实例节点
            String deleteInstanceCypher = 
                "MATCH (n:`" + labelWithNamespace + "` {name: $instanceName}) " +
                "DELETE n " +
                "RETURN count(n) as deletedCount";
            Map<String, Object> params = new HashMap<>();
            params.put("instanceName", instanceName);
            List<Map<String, Object>> instanceResults = knowledgeGraphOps.executeQuery(deleteInstanceCypher, params);
            if (!instanceResults.isEmpty()) {
                deletedInstances = ((Number) instanceResults.get(0).get("deletedCount")).intValue();
            }
            
            result.put("success", true);
            result.put("deletedInstances", deletedInstances);
            result.put("deletedRelationships", deletedRelationships);
            result.put("message", "成功删除实例 '" + instanceName + "' 及其相关数据");
            
        } catch (Exception e) {
            log.error("删除实例失败: {}.{}", className, instanceName, e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return result;
    }
    
    // ==================== 关系相关操作 ====================
    
    /**
     * 查询两个类之间的所有关系
     * 
     * @param startClass 起始类
     * @param endClass 结束类
     * @return 关系数据列表（包含起止实例名、关系类型、属性）
     */
    public List<Map<String, Object>> findRelationships(String startClass, String endClass) {
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String endLabelWithNamespace = getLabelWithNamespace(endClass);
        String cypher = String.format(
            "MATCH (a:`%s`)-[r]->(b:`%s`) " +
            "RETURN a.name AS startName, b.name AS endName, type(r) AS relType, properties(r) AS props",
            startLabelWithNamespace, endLabelWithNamespace
        );
        
        List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher);
        log.debug("查询到{}个关系: {} -> {}", results.size(), startClass, endClass);
        return results;
    }
    
    /**
     * 查询指定关系的所有实例对（优化版）
     * 
     * @param startClass 起始类
     * @param endClass 结束类
     * @param relationshipType 关系类型
     * @return 关系实例列表
     */
    public List<Map<String, Object>> findRelationshipInstances(String startClass, String endClass, String relationshipType) {
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String endLabelWithNamespace = getLabelWithNamespace(endClass);
        String cypher = String.format(
            "MATCH (a:`%s`)-[r:`%s`]->(b:`%s`) " +
            "RETURN a.name AS startName, b.name AS endName, properties(r) AS properties",
            startLabelWithNamespace, relationshipType, endLabelWithNamespace
        );
        
        List<Map<String, Object>> records = knowledgeGraphOps.executeQuery(cypher);
        log.debug("查询到{}个关系实例对", records.size());
        return records;
    }
    
    /**
     * 检查关系是否存在
     * 
     * @param startClass 起始类
     * @param endClass 结束类
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名（标准化后的）
     * @param endInstanceName 结束实例名（标准化后的）
     * @return 是否存在
     */
    public boolean relationshipExists(String startClass, String endClass, String relationshipType,
                                     String startInstanceName, String endInstanceName) {
        return knowledgeGraphOps.relationshipExists(
            startClass, "name", startInstanceName,
            endClass, "name", endInstanceName,
            relationshipType);
    }
    
    /**
     * 删除关系实例
     * 
     * @param startClass 起始类
     * @param endClass 结束类
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名
     * @param endInstanceName 结束实例名
     * @return 删除结果
     */
    public Map<String, Object> deleteRelationshipInstance(String startClass, String endClass, String relationshipType,
                                                          String startInstanceName, String endInstanceName) {
        Map<String, Object> result = new HashMap<>();
        int deletedRelationships = 0;
        
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String endLabelWithNamespace = getLabelWithNamespace(endClass);
        
        try {
            String deleteRelationshipCypher = 
                "MATCH (a:`" + startLabelWithNamespace + "` {name: $startName})-[r:`" + relationshipType + "`]->(b:`" + endLabelWithNamespace + "` {name: $endName}) " +
                "DELETE r " +
                "RETURN count(r) as deletedCount";
            Map<String, Object> params = new HashMap<>();
            params.put("startName", startInstanceName);
            params.put("endName", endInstanceName);
            List<Map<String, Object>> relationshipResults = knowledgeGraphOps.executeQuery(deleteRelationshipCypher, params);
            if (!relationshipResults.isEmpty()) {
                deletedRelationships = ((Number) relationshipResults.get(0).get("deletedCount")).intValue();
            }
            
            if (deletedRelationships == 0) {
                result.put("success", false);
                result.put("error", "未找到指定的关系实例");
                result.put("message", "未找到关系实例: " + startInstanceName + " -[" + relationshipType + "]-> " + endInstanceName);
            } else {
                result.put("success", true);
                result.put("deletedRelationships", deletedRelationships);
                result.put("message", "成功删除关系实例: " + startInstanceName + " -[" + relationshipType + "]-> " + endInstanceName);
            }
            
        } catch (Exception e) {
            log.error("删除关系实例失败: {} -[{}]-> {}", startInstanceName, relationshipType, endInstanceName, e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 更新关系实例属性
     * 
     * @param startClass 起始类
     * @param endClass 结束类
     * @param relationshipType 关系类型
     * @param startInstanceName 起始实例名
     * @param endInstanceName 结束实例名
     * @param properties 要更新的属性
     * @return 更新结果
     */
    public Map<String, Object> updateRelationshipInstanceProperties(String startClass, String endClass, String relationshipType,
                                                                   String startInstanceName, String endInstanceName, 
                                                                   Map<String, String> properties) {
        Map<String, Object> result = new HashMap<>();
        
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String endLabelWithNamespace = getLabelWithNamespace(endClass);
        
        try {
            // 首先检查关系实例是否存在
            String checkCypher = 
                "MATCH (a:`" + startLabelWithNamespace + "` {name: $startName})-[r:`" + relationshipType + "`]->(b:`" + endLabelWithNamespace + "` {name: $endName}) " +
                "RETURN count(r) as relationshipCount";
            Map<String, Object> params = new HashMap<>();
            params.put("startName", startInstanceName);
            params.put("endName", endInstanceName);
            List<Map<String, Object>> checkResults = knowledgeGraphOps.executeQuery(checkCypher, params);
            
            if (checkResults.isEmpty() || ((Number) checkResults.get(0).get("relationshipCount")).intValue() == 0) {
                result.put("success", false);
                result.put("error", "未找到指定的关系实例");
                return result;
            }
            
            // 构建更新属性的Cypher语句
            StringBuilder setClause = new StringBuilder();
            Map<String, Object> updateParams = new HashMap<>();
            updateParams.put("startName", startInstanceName);
            updateParams.put("endName", endInstanceName);
            
            if (properties != null && !properties.isEmpty()) {
                for (Map.Entry<String, String> entry : properties.entrySet()) {
                    String key = entry.getKey();
                    String value = entry.getValue();
                    String paramName = "prop_" + key.replaceAll("[^a-zA-Z0-9]", "_");
                    
                    if (setClause.length() > 0) {
                        setClause.append(", ");
                    }
                    setClause.append("r.").append(key).append(" = $").append(paramName);
                    updateParams.put(paramName, value);
                }
            }
            
            // 执行更新操作
            String updateCypher = 
                "MATCH (a:`" + startLabelWithNamespace + "` {name: $startName})-[r:`" + relationshipType + "`]->(b:`" + endLabelWithNamespace + "` {name: $endName}) " +
                "SET " + setClause.toString() + " " +
                "RETURN count(r) as updatedCount";
            
            List<Map<String, Object>> updateResults = knowledgeGraphOps.executeQuery(updateCypher, updateParams);
            
            if (!updateResults.isEmpty() && ((Number) updateResults.get(0).get("updatedCount")).intValue() > 0) {
                result.put("success", true);
                result.put("message", "成功更新关系实例属性: " + startInstanceName + " -[" + relationshipType + "]-> " + endInstanceName);
                result.put("updatedProperties", properties);
            } else {
                result.put("success", false);
                result.put("error", "更新关系实例属性失败");
            }
            
        } catch (Exception e) {
            log.error("更新关系实例属性失败: {} -[{}]-> {}", startInstanceName, relationshipType, endInstanceName, e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return result;
    }
    
    // ==================== 节点候选查询（供Strategy使用） ====================
    
    /**
     * 查询指定类的所有节点候选（只包含名称）
     * 用于文本相似度匹配
     * 
     * @param className 类名
     * @return 节点候选列表
     */
    public List<NodeCandidate> findNodeCandidatesByClass(String className) {
        String labelWithNamespace = getLabelWithNamespace(className);
        String cypher = String.format(
            "MATCH (n:`%s`) RETURN n.name as nodeName ORDER BY nodeName LIMIT 1000",
            labelWithNamespace
        );
        
        List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher, Map.of());
        
        return results.stream()
            .map(r -> new NodeCandidate((String) r.get("nodeName")))
            .filter(nc -> nc.getName() != null)
            .collect(Collectors.toList());
    }
    
    /**
     * 查询指定类的所有节点候选（包含名称和描述）
     * 用于LLM精确匹配
     * 
     * @param className 类名
     * @return 节点候选列表（含描述）
     */
    public List<NodeCandidateWithDesc> findNodeCandidatesWithDescByClass(String className) {
        String labelWithNamespace = getLabelWithNamespace(className);
        String cypher = String.format(
            "MATCH (n:`%s`) RETURN n.name as nodeName, n.description as nodeDesc ORDER BY nodeName LIMIT 1000",
            labelWithNamespace
        );
        
        List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher, Map.of());
        
        return results.stream()
            .map(r -> {
                String name = (String) r.get("nodeName");
                String desc = (String) r.get("nodeDesc");
                return new NodeCandidateWithDesc(name, desc);
            })
            .filter(nc -> nc.getName() != null)
            .collect(Collectors.toList());
    }
    
    // ==================== 统计和验证 ====================
    
    /**
     * 获取数据库统计信息
     * 
     * @return 统计信息Map
     */
    public Map<String, Object> getDatabaseStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // 获取节点数量
        String nodeCountCypher = "MATCH (n) RETURN count(n) as nodeCount";
        List<Map<String, Object>> nodeResults = knowledgeGraphOps.executeQuery(nodeCountCypher);
        if (!nodeResults.isEmpty()) {
            stats.put("nodeCount", nodeResults.get(0).get("nodeCount"));
        }
        
        // 获取关系数量
        String relCountCypher = "MATCH ()-[r]->() RETURN count(r) as relCount";
        List<Map<String, Object>> relResults = knowledgeGraphOps.executeQuery(relCountCypher);
        if (!relResults.isEmpty()) {
            stats.put("relationshipCount", relResults.get(0).get("relCount"));
        }
        
        return stats;
    }
    
    /**
     * 校验删除节点前的依赖关系
     * 
     * @param className 类名
     * @return 校验结果
     */
    public Map<String, Object> validateNodeDeletion(String className) {
        Map<String, Object> result = new HashMap<>();
        
        String labelWithNamespace = getLabelWithNamespace(className);
        
        // 检查该类是否存在实例
        String instanceCountCypher = "MATCH (n:`" + labelWithNamespace + "`) RETURN count(n) as count";
        List<Map<String, Object>> instanceResults = knowledgeGraphOps.executeQuery(instanceCountCypher);
        int instanceCount = 0;
        if (!instanceResults.isEmpty()) {
            instanceCount = ((Number) instanceResults.get(0).get("count")).intValue();
        }
        
        // 检查与该类相关的关系数量
        String relationshipCountCypher = 
            "MATCH (a:`" + labelWithNamespace + "`)-[r]->(b) " +
            "MATCH (c)-[s]->(d:`" + labelWithNamespace + "`) " +
            "RETURN count(r) + count(s) as totalCount";
        List<Map<String, Object>> relationshipResults = knowledgeGraphOps.executeQuery(relationshipCountCypher);
        int relationshipCount = 0;
        if (!relationshipResults.isEmpty()) {
            relationshipCount = ((Number) relationshipResults.get(0).get("totalCount")).intValue();
        }
        
        result.put("instanceCount", instanceCount);
        result.put("relationshipCount", relationshipCount);
        result.put("canDeleteSafely", instanceCount == 0 && relationshipCount == 0);
        
        List<String> warnings = new ArrayList<>();
        if (instanceCount > 0) {
            warnings.add("该类存在 " + instanceCount + " 个实例，删除前需要先删除这些实例");
        }
        if (relationshipCount > 0) {
            warnings.add("该类存在 " + relationshipCount + " 个关系，删除前需要先删除这些关系");
        }
        result.put("warnings", warnings);
        
        return result;
    }
    
    /**
     * 校验删除关系前的依赖关系
     * 
     * @param startClass 起始类
     * @param endClass 结束类
     * @param relationshipType 关系类型
     * @return 校验结果
     */
    public Map<String, Object> validateRelationshipDeletion(String startClass, String endClass, String relationshipType) {
        Map<String, Object> result = new HashMap<>();
        
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String endLabelWithNamespace = getLabelWithNamespace(endClass);
        
        // 检查该关系类型是否存在实例连接
        String relationshipCountCypher = 
            "MATCH (a:`" + startLabelWithNamespace + "`)-[r:`" + relationshipType + "`]->(b:`" + endLabelWithNamespace + "`) " +
            "RETURN count(r) as count";
        List<Map<String, Object>> relationshipResults = knowledgeGraphOps.executeQuery(relationshipCountCypher);
        int relationshipCount = 0;
        if (!relationshipResults.isEmpty()) {
            relationshipCount = ((Number) relationshipResults.get(0).get("count")).intValue();
        }
        
        result.put("relationshipCount", relationshipCount);
        result.put("canDeleteSafely", relationshipCount == 0);
        
        List<String> warnings = new ArrayList<>();
        if (relationshipCount > 0) {
            warnings.add("该关系类型存在 " + relationshipCount + " 个实例连接，删除前需要先删除这些连接");
        }
        result.put("warnings", warnings);
        
        return result;
    }
    
    /**
     * 删除节点类及其相关数据
     * 
     * @param className 类名
     * @param cascadeDelete 是否级联删除
     * @return 删除结果
     */
    public Map<String, Object> deleteNode(String className, boolean cascadeDelete) {
        Map<String, Object> result = new HashMap<>();
        int deletedInstances = 0;
        int deletedRelationships = 0;
        
        String labelWithNamespace = getLabelWithNamespace(className);
        
        try {
            if (cascadeDelete) {
                // 级联删除：先删除所有相关关系
                String deleteRelationshipsCypher = 
                    "MATCH (a:`" + labelWithNamespace + "`)-[r]->(b) " +
                    "MATCH (c)-[s]->(d:`" + labelWithNamespace + "`) " +
                    "DELETE r, s " +
                    "RETURN count(r) + count(s) as deletedCount";
                List<Map<String, Object>> relationshipResults = knowledgeGraphOps.executeQuery(deleteRelationshipsCypher);
                if (!relationshipResults.isEmpty()) {
                    deletedRelationships = ((Number) relationshipResults.get(0).get("deletedCount")).intValue();
                }
                
                // 删除所有实例
                String deleteInstancesCypher = "MATCH (n:`" + labelWithNamespace + "`) DELETE n RETURN count(n) as deletedCount";
                List<Map<String, Object>> instanceResults = knowledgeGraphOps.executeQuery(deleteInstancesCypher);
                if (!instanceResults.isEmpty()) {
                    deletedInstances = ((Number) instanceResults.get(0).get("deletedCount")).intValue();
                }
            }
            
            result.put("success", true);
            result.put("deletedInstances", deletedInstances);
            result.put("deletedRelationships", deletedRelationships);
            result.put("message", "成功删除类 '" + className + "' 及其相关数据");
            
        } catch (Exception e) {
            log.error("删除节点失败: {}", className, e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 删除关系类型及其相关数据
     * 
     * @param startClass 起始类
     * @param endClass 结束类
     * @param relationshipType 关系类型
     * @param cascadeDelete 是否级联删除
     * @return 删除结果
     */
    public Map<String, Object> deleteRelationship(String startClass, String endClass, String relationshipType, boolean cascadeDelete) {
        Map<String, Object> result = new HashMap<>();
        int deletedRelationships = 0;
        
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String endLabelWithNamespace = getLabelWithNamespace(endClass);
        
        try {
            if (cascadeDelete) {
                // 删除所有该类型的关系实例
                String deleteRelationshipsCypher = 
                    "MATCH (a:`" + startLabelWithNamespace + "`)-[r:`" + relationshipType + "`]->(b:`" + endLabelWithNamespace + "`) " +
                    "DELETE r " +
                    "RETURN count(r) as deletedCount";
                List<Map<String, Object>> relationshipResults = knowledgeGraphOps.executeQuery(deleteRelationshipsCypher);
                if (!relationshipResults.isEmpty()) {
                    deletedRelationships = ((Number) relationshipResults.get(0).get("deletedCount")).intValue();
                }
            }
            
            result.put("success", true);
            result.put("deletedRelationships", deletedRelationships);
            result.put("message", "成功删除关系类型 '" + relationshipType + "' 及其相关数据");
            
        } catch (Exception e) {
            log.error("删除关系失败: {} -[{}]-> {}", startClass, relationshipType, endClass, e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 执行批量写操作
     * 
     * @param operations 写操作列表
     * @return 处理的操作数量
     */
    public int executeBatchWrite(List<WriteOperation> operations) {
        return knowledgeGraphOps.executeBatchWrite(operations);
    }
    
    /**
     * 执行Cypher查询
     * 
     * @param cypher Cypher语句
     * @param params 参数
     * @return 查询结果
     */
    public List<Map<String, Object>> executeQuery(String cypher, Map<String, Object> params) {
        return knowledgeGraphOps.executeQuery(cypher, params);
    }
    
    /**
     * 执行Cypher查询（无参数）
     * 
     * @param cypher Cypher语句
     * @return 查询结果
     */
    public List<Map<String, Object>> executeQuery(String cypher) {
        return knowledgeGraphOps.executeQuery(cypher);
    }
    
    /**
     * 执行Cypher写操作（带参数）
     * 
     * @param cypher Cypher语句
     * @param params 参数
     * @return 影响的行数
     */
    public int executeWrite(String cypher, Map<String, Object> params) {
        return knowledgeGraphOps.executeWrite(cypher, params);
    }
    
    /**
     * 执行Cypher写操作（无参数）
     * 
     * @param cypher Cypher语句
     * @return 影响的行数
     */
    public int executeWrite(String cypher) {
        return knowledgeGraphOps.executeWrite(cypher);
    }
    
    /**
     * 标准化文本
     * 
     * @param text 原始文本
     * @return 标准化后的文本
     */
    public String normalize(String text) {
        return knowledgeGraphOps.normalize(text);
    }
    
    // ==================== 私有辅助方法 ====================
    
    /**
     * 获取带命名空间前缀的label
     * 
     * @param label 原始label
     * @return 带命名空间前缀的label
     */
    private String getLabelWithNamespace(String label) {
        return knowledgeGraphOps.getLabelWithNamespace(label);
    }
    
    // ==================== 内部类：节点候选 ====================
    
    /**
     * 节点候选（只包含名称）
     */
    @Data
    public static class NodeCandidate {
        private String name;
        
        public NodeCandidate(String name) {
            this.name = name;
        }
    }
    
    /**
     * 节点候选（包含名称和描述）
     */
    @Data
    public static class NodeCandidateWithDesc {
        private String name;
        private String description;
        
        public NodeCandidateWithDesc(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }
}

