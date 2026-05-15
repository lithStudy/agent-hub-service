package com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage;

import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Neo4j数据导出服务
 * 负责将Neo4j知识图谱数据导出为Cypher脚本格式
 * 使用MERGE语句确保增量插入时不会重复创建节点和关系
 *
 * @author System
 * @since 2025-01-21
 */
@Slf4j
@Service
public class CypherExportService {
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;
    
    /**
     * 导出指定命名空间的数据为Cypher脚本
     *
     * @param namespace 命名空间，如果为null或空字符串则导出所有数据
     * @return Cypher脚本内容
     */
    public String exportToCypher(String namespace) {
        log.info("开始导出Neo4j数据为Cypher脚本，命名空间: {}", namespace);
        
        StringBuilder script = new StringBuilder();
        script.append("// Neo4j数据导出脚本\n");
        script.append("// 生成时间: ").append(new Date()).append("\n");
        if (namespace != null && !namespace.trim().isEmpty()) {
            script.append("// 命名空间: ").append(namespace).append("\n");
        }
        script.append("\n");
        
        try {
            // 导出节点
            List<Map<String, Object>> nodes = queryAllNodes(namespace);
            log.info("查询到 {} 个节点", nodes.size());
            
            for (Map<String, Object> nodeData : nodes) {
                String nodeScript = generateNodeMergeStatement(nodeData);
                if (nodeScript != null && !nodeScript.trim().isEmpty()) {
                    script.append(nodeScript).append("\n");
                }
            }
            
            script.append("\n");
            
            // 导出关系
            List<Map<String, Object>> relationships = queryAllRelationships(namespace);
            log.info("查询到 {} 个关系", relationships.size());
            
            for (Map<String, Object> relData : relationships) {
                String relScript = generateRelationshipMergeStatement(relData);
                if (relScript != null && !relScript.trim().isEmpty()) {
                    script.append(relScript).append("\n");
                }
            }
            
            log.info("Cypher脚本生成完成，总长度: {} 字符", script.length());
            return script.toString();
            
        } catch (Exception e) {
            log.error("导出Cypher脚本失败", e);
            throw new RuntimeException("导出Cypher脚本失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 查询所有节点
     *
     * @param namespace 命名空间过滤
     * @return 节点数据列表
     */
    private List<Map<String, Object>> queryAllNodes(String namespace) {
        String query;
        Map<String, Object> params = new HashMap<>();
        
        if (namespace != null && !namespace.trim().isEmpty()) {
            // 按命名空间过滤
            query = "MATCH (n) WHERE ANY(label IN labels(n) WHERE label STARTS WITH $namespace) " +
                   "RETURN n, labels(n) as labels";
            params.put("namespace", namespace + "_");
        } else {
            // 查询所有节点
            query = "MATCH (n) RETURN n, labels(n) as labels";
        }
        
        try {
            return knowledgeGraphOps.executeQuery(query, params);
        } catch (Exception e) {
            log.error("查询节点失败", e);
            throw new RuntimeException("查询节点失败", e);
        }
    }
    
    /**
     * 查询所有关系
     *
     * @param namespace 命名空间过滤
     * @return 关系数据列表
     */
    private List<Map<String, Object>> queryAllRelationships(String namespace) {
        String query;
        Map<String, Object> params = new HashMap<>();
        
        if (namespace != null && !namespace.trim().isEmpty()) {
            // 按命名空间过滤
            query = "MATCH (a)-[r]->(b) " +
                   "WHERE ANY(label IN labels(a) WHERE label STARTS WITH $namespace) " +
                   "AND ANY(label IN labels(b) WHERE label STARTS WITH $namespace) " +
                   "RETURN a, r, b, type(r) as relType, labels(a) as startLabels, labels(b) as endLabels";
            params.put("namespace", namespace + "_");
        } else {
            // 查询所有关系
            query = "MATCH (a)-[r]->(b) RETURN a, r, b, type(r) as relType, labels(a) as startLabels, labels(b) as endLabels";
        }
        
        try {
            return knowledgeGraphOps.executeQuery(query, params);
        } catch (Exception e) {
            log.error("查询关系失败", e);
            throw new RuntimeException("查询关系失败", e);
        }
    }
    
    /**
     * 生成节点MERGE语句
     *
     * @param nodeData 节点数据
     * @return Cypher语句
     */
    private String generateNodeMergeStatement(Map<String, Object> nodeData) {
        try {
            Object nodeObj = nodeData.get("n");
            @SuppressWarnings("unchecked")
            List<String> labels = (List<String>) nodeData.get("labels");
            
            if (nodeObj == null || labels == null || labels.isEmpty()) {
                return null;
            }
            
            // 获取节点属性 - 处理Neo4j InternalNode对象
            Map<String, Object> properties = extractPropertiesFromNode(nodeObj);
            
            // 查找name属性作为唯一标识
            String nameValue = null;
            if (properties.containsKey("name")) {
                nameValue = String.valueOf(properties.get("name"));
            }
            
            if (nameValue == null || nameValue.trim().isEmpty()) {
                log.warn("节点缺少name属性，跳过: {}", labels);
                return null;
            }
            
            // 构建标签字符串
            String labelStr = labels.stream()
                    .map(label -> "`" + label + "`")
                    .collect(Collectors.joining(":"));
            
            // 生成MERGE语句
            StringBuilder cypher = new StringBuilder();
            cypher.append("MERGE (n:").append(labelStr).append(" {name: ");
            cypher.append(escapeString(nameValue)).append("})");
            
            // 生成SET子句
            List<String> setClauses = new ArrayList<>();
            for (Map.Entry<String, Object> entry : properties.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                
                if (!"name".equals(key)) { // name已经在MERGE条件中
                    String setClause = "n." + key + " = " + formatValue(value);
                    setClauses.add(setClause);
                }
            }
            
            if (!setClauses.isEmpty()) {
                cypher.append("\nSET ").append(String.join(", ", setClauses));
            }
            
            cypher.append(";");
            
            return cypher.toString();
            
        } catch (Exception e) {
            log.error("生成节点MERGE语句失败", e);
            return null;
        }
    }
    
    /**
     * 生成关系MERGE语句
     *
     * @param relData 关系数据
     * @return Cypher语句
     */
    private String generateRelationshipMergeStatement(Map<String, Object> relData) {
        try {
            Object startNodeObj = relData.get("a");
            Object endNodeObj = relData.get("b");
            Object relationshipObj = relData.get("r");
            String relType = (String) relData.get("relType");
            @SuppressWarnings("unchecked")
            List<String> startLabels = (List<String>) relData.get("startLabels");
            @SuppressWarnings("unchecked")
            List<String> endLabels = (List<String>) relData.get("endLabels");
            
            if (startNodeObj == null || endNodeObj == null || relationshipObj == null || 
                relType == null || startLabels == null || endLabels == null) {
                return null;
            }
            
            // 获取节点属性 - 处理Neo4j InternalNode对象
            Map<String, Object> startNodeProps = extractPropertiesFromNode(startNodeObj);
            Map<String, Object> endNodeProps = extractPropertiesFromNode(endNodeObj);
            Map<String, Object> relationshipProps = extractPropertiesFromRelationship(relationshipObj);
            
            // 获取起始和结束节点的name属性
            String startName = String.valueOf(startNodeProps.get("name"));
            String endName = String.valueOf(endNodeProps.get("name"));
            
            if (startName == null || endName == null || 
                "null".equals(startName) || "null".equals(endName)) {
                log.warn("关系缺少节点name属性，跳过: {}", relType);
                return null;
            }
            
            // 构建标签字符串
            String startLabelStr = startLabels.stream()
                    .map(label -> "`" + label + "`")
                    .collect(Collectors.joining(":"));
            String endLabelStr = endLabels.stream()
                    .map(label -> "`" + label + "`")
                    .collect(Collectors.joining(":"));
            
            // 生成关系MERGE语句
            StringBuilder cypher = new StringBuilder();
            cypher.append("MATCH (a:").append(startLabelStr).append(" {name: ");
            cypher.append(escapeString(startName)).append("})\n");
            cypher.append("MATCH (b:").append(endLabelStr).append(" {name: ");
            cypher.append(escapeString(endName)).append("})\n");
            cypher.append("MERGE (a)-[r:`").append(relType).append("`]->(b)");
            
            // 生成关系属性SET子句
            List<String> setClauses = new ArrayList<>();
            for (Map.Entry<String, Object> entry : relationshipProps.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                String setClause = "r." + key + " = " + formatValue(value);
                setClauses.add(setClause);
            }
            
            if (!setClauses.isEmpty()) {
                cypher.append("\nSET ").append(String.join(", ", setClauses));
            }
            
            cypher.append(";");
            
            return cypher.toString();
            
        } catch (Exception e) {
            log.error("生成关系MERGE语句失败", e);
            return null;
        }
    }
    
    /**
     * 格式化属性值
     *
     * @param value 属性值
     * @return 格式化后的字符串
     */
    private String formatValue(Object value) {
        if (value == null) {
            return "null";
        }
        
        if (value instanceof String) {
            return escapeString((String) value);
        }
        
        if (value instanceof Number) {
            return value.toString();
        }
        
        if (value instanceof Boolean) {
            return value.toString();
        }
        
        if (value instanceof List) {
            @SuppressWarnings("unchecked")
            List<Object> list = (List<Object>) value;
            String listStr = list.stream()
                    .map(this::formatValue)
                    .collect(Collectors.joining(", "));
            return "[" + listStr + "]";
        }
        
        if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) value;
            String mapStr = map.entrySet().stream()
                    .map(entry -> entry.getKey() + ": " + formatValue(entry.getValue()))
                    .collect(Collectors.joining(", "));
            return "{" + mapStr + "}";
        }
        
        // 其他类型转换为字符串
        return escapeString(String.valueOf(value));
    }
    
    /**
     * 从Neo4j节点对象中提取属性
     *
     * @param nodeObj Neo4j节点对象
     * @return 属性Map
     */
    private Map<String, Object> extractPropertiesFromNode(Object nodeObj) {
        Map<String, Object> properties = new HashMap<>();
        
        try {
            // 使用反射获取Neo4j InternalNode的属性
            if (nodeObj.getClass().getName().contains("InternalNode")) {
                // 通过反射调用asMap()方法
                java.lang.reflect.Method asMapMethod = nodeObj.getClass().getMethod("asMap");
                @SuppressWarnings("unchecked")
                Map<String, Object> nodeMap = (Map<String, Object>) asMapMethod.invoke(nodeObj);
                properties.putAll(nodeMap);
            } else if (nodeObj instanceof Map) {
                // 如果已经是Map，直接转换
                @SuppressWarnings("unchecked")
                Map<String, Object> nodeMap = (Map<String, Object>) nodeObj;
                properties.putAll(nodeMap);
            } else {
                log.warn("未知的节点对象类型: {}", nodeObj.getClass().getName());
            }
        } catch (Exception e) {
            log.error("提取节点属性失败", e);
        }
        
        return properties;
    }
    
    /**
     * 从Neo4j关系对象中提取属性
     *
     * @param relObj Neo4j关系对象
     * @return 属性Map
     */
    private Map<String, Object> extractPropertiesFromRelationship(Object relObj) {
        Map<String, Object> properties = new HashMap<>();
        
        try {
            // 使用反射获取Neo4j InternalRelationship的属性
            if (relObj.getClass().getName().contains("InternalRelationship")) {
                // 通过反射调用asMap()方法
                java.lang.reflect.Method asMapMethod = relObj.getClass().getMethod("asMap");
                @SuppressWarnings("unchecked")
                Map<String, Object> relMap = (Map<String, Object>) asMapMethod.invoke(relObj);
                properties.putAll(relMap);
            } else if (relObj instanceof Map) {
                // 如果已经是Map，直接转换
                @SuppressWarnings("unchecked")
                Map<String, Object> relMap = (Map<String, Object>) relObj;
                properties.putAll(relMap);
            } else {
                log.warn("未知的关系对象类型: {}", relObj.getClass().getName());
            }
        } catch (Exception e) {
            log.error("提取关系属性失败", e);
        }
        
        return properties;
    }
    
    /**
     * 转义字符串中的特殊字符
     *
     * @param str 原始字符串
     * @return 转义后的字符串
     */
    private String escapeString(String str) {
        if (str == null) {
            return "null";
        }
        
        // 转义单引号
        str = str.replace("'", "\\'");
        // 转义反斜杠
        str = str.replace("\\", "\\\\");
        // 转义换行符
        str = str.replace("\n", "\\n");
        str = str.replace("\r", "\\r");
        // 转义制表符
        str = str.replace("\t", "\\t");
        
        return "'" + str + "'";
    }
}
