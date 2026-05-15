package com.mufeng.agenthub.biz.service.knowledgegraphschema.service;

import com.google.common.collect.Lists;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.SchemaConstants;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.SchemaLoaderHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.PathResult;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SmartQueryResult;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionContext;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionPipeline;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategyEnum;
import com.mufeng.agenthub.infrastructure.exception.AgentHubExceptionCode;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

import static com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction.EntityExtractionStrategyEnum.*;

/**
 * 知识图谱智能查询服务
 * 专门用于处理自然语言查询，提取实体并查询图谱路径，生成适合RAG的结果
 *
 * @author System
 * @since 2025-10-10
 */
@Slf4j
@Service
public class KnowledgeGraphSmartQueryService {
    
    @Autowired
    private EntityExtractionPipeline extractionPipeline;
    
    @Autowired
    private SchemaLoaderHelper schemaLoaderHelper;
    
    @Autowired
    private KnowledgeGraphOps knowledgeGraphOps;
    
    // 默认的终点节点类型
    private static final List<String> DEFAULT_END_NODE_TYPES = Arrays.asList(
        "运动方式", "运动类型", "运动强度", "运动注意事项","食材"
    );
    
    /**
     * 获取带命名空间前缀的label
     */
    private String getLabelWithNamespace(String label) {
        return knowledgeGraphOps.getLabelWithNamespace(label);
    }

    public static List<EntityExtractionStrategyEnum> getStrategyCollect(Integer startegyNum) {
        if (startegyNum == 1) {
            return Lists.newArrayList(LLM_ROUGH, LLM_SCOPED_REFINEMENT, TEXT_SIMILARITY);
        } else if (startegyNum == 2) {
            return Lists.newArrayList(LLM_ROUGH, LLM_SCOPED_REFINEMENT, VECTOR_SIMILARITY);
        }else if (startegyNum == 3) {
            return Lists.newArrayList(LLM_ROUGH, LLM_SCOPED_REFINEMENT, TEXT_SIMILARITY,VECTOR_SIMILARITY);
        }else if (startegyNum == 4) {
            return Lists.newArrayList(JSON_DIRECT_EXTRACTION, TEXT_SIMILARITY);
        }
        throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("没有匹配的策略");

    }
    

    /**
     * 执行智能查询（指定相似度策略）
     *
     * @param queryText 自然语言查询文本
     * @param maxPathLength 最大路径长度
     * @param maxPaths 最大返回路径数
     * @param startNodeTypes 起点节点类型（如果为空则不限制起点类型）
     * @param endNodeTypes 终点节点类型（如果为空则使用默认值）
     * @param credibilityWeight 可信度权重（已废弃，保留用于向后兼容）
     * @param popularityWeight 常见度权重（已废弃，保留用于向后兼容）
     * @param minCredibility 最低可信度（已废弃，保留用于向后兼容）
     * @param minPopularity 最低常见度（已废弃，保留用于向后兼容）
     * @param entityExtractionStrategyNum 实体提取策略
     * @return 查询结果，包含提取的实体和路径列表
     */
    public SmartQueryResult executeSmartQuery(
            String queryText,
            Integer maxPathLength,
            Integer maxPaths,
            List<String> startNodeTypes,
            List<String> endNodeTypes,
            Double minWeight,
            Integer entityExtractionStrategyNum) {
        // 将旧参数转换为新参数：minWeight = minCredibility * minPopularity（如果有设置）
        return executeSmartQueryWithWeight(queryText, maxPathLength, maxPaths, startNodeTypes,
                endNodeTypes, minWeight, entityExtractionStrategyNum);
    }
    
    /**
     * 执行智能查询（使用权重排序）
     *
     * @param queryText 自然语言查询文本
     * @param maxPathLength 最大路径长度
     * @param maxPaths 最大返回路径数
     * @param startNodeTypes 起点节点类型（如果为空则不限制起点类型）
     * @param endNodeTypes 终点节点类型（如果为空则使用默认值）
     * @param minWeight 最低权重
     * @param entityExtractionStrategyNum 实体提取策略
     * @return 查询结果，包含提取的实体和路径列表
     */
    public SmartQueryResult executeSmartQueryWithWeight(
            String queryText,
            Integer maxPathLength,
            Integer maxPaths,
            List<String> startNodeTypes,
            List<String> endNodeTypes,
            Double minWeight,
            Integer entityExtractionStrategyNum) {
        
        long startTime = System.currentTimeMillis();
        SmartQueryResult result = new SmartQueryResult();
        
        try {
            log.info("开始执行智能查询: {}", queryText);
            
            // 步骤1: 提取实体（返回实体名和类型的映射）
            Map<String, String> entityTypeMap = extractEntitiesTwoStage(queryText, entityExtractionStrategyNum, startNodeTypes);
            
            List<String> entities = new ArrayList<>(entityTypeMap.keySet());
            log.info("提取到{}个实体: {}", entities.size(), entities);
            result.setEntities(entities);
            
            if (entities.isEmpty()) {
                log.warn("未能从查询中提取到实体");
                return result;
            }
            
            // 步骤2: 使用提取的实体作为起点，查询到终点类型的路径（带类型限制）
            List<String> targetTypes = (endNodeTypes == null || endNodeTypes.isEmpty()) 
                ? DEFAULT_END_NODE_TYPES 
                : endNodeTypes;
            
            List<PathResult> paths = queryPathsFromEntitiesToTargetsWithWeight(
                entityTypeMap, targetTypes, maxPathLength, maxPaths, minWeight);
            
            log.info("查询到{}条路径", paths.size());
            result.setPaths(paths);
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("智能查询完成，耗时{}ms", duration);
            
        } catch (Exception e) {
            log.error("智能查询失败", e);
            throw new RuntimeException("智能查询失败: " + e.getMessage(), e);
        }
        
        return result;
    }
    
    /**
     * 使用Pipeline进行实体提取
     * 
     * @param queryText 查询文本
     * @param strategyNum 策略编号
     * @param startNodeTypes 起点节点类型限制（可选）
     * @return Map<实体名称, 实体类型>
     */
    private Map<String, String> extractEntitiesTwoStage(String queryText, Integer strategyNum, List<String> startNodeTypes) {
        try {
            // 构建提取上下文
            EntityExtractionContext context = new EntityExtractionContext();
            context.setQueryText(queryText);
            context.setSchemaLoader(schemaLoaderHelper);
            context.setStartNodeTypes(startNodeTypes);
            // 执行Pipeline
            return extractionPipeline.execute(context,strategyNum);
            
        } catch (Exception e) {
            log.error("实体提取失败", e);
            return new HashMap<>();
        }
    }
    
    /**
     * 从实体查询到目标类型的路径（支持多跳）- 使用权重排序
     * 
     * @param entityTypeMap 实体名称和类型的映射，用于限制查询范围
     * @param targetTypes 目标节点类型列表
     * @param maxPathLength 最大路径长度
     * @param maxPaths 最大返回路径数
     * @param minWeight 最低权重
     * @return 路径结果列表
     */
    private List<PathResult> queryPathsFromEntitiesToTargetsWithWeight(
            Map<String, String> entityTypeMap,
            List<String> targetTypes,
            Integer maxPathLength,
            Integer maxPaths,
            Double minWeight) {
        
        List<PathResult> allPaths = new ArrayList<>();
        
        // 为每个实体查询路径（直接使用已知的类型信息）
        for (Map.Entry<String, String> entry : entityTypeMap.entrySet()) {
            String entityName = entry.getKey();
            String entityClass = entry.getValue();
            
            log.info("查询实体 '{}' (类型:{}) 的路径", entityName, entityClass);
            
            // 为每个目标类型查询路径
            for (String targetType : targetTypes) {
                List<PathResult> paths = queryMultiHopPathsWithWeight(
                    entityName, entityClass, targetType, maxPathLength, minWeight);
                allPaths.addAll(paths);
            }
        }
        
        // 按权重排序
        allPaths.sort((p1, p2) -> {
            Double w1 = p1.getWeightScore() != null ? p1.getWeightScore() : 0.0;
            Double w2 = p2.getWeightScore() != null ? p2.getWeightScore() : 0.0;
            return Double.compare(w2, w1);
        });
        
        // 限制返回数量
        if (maxPaths != null && maxPaths > 0 && allPaths.size() > maxPaths) {
            allPaths = allPaths.subList(0, maxPaths);
        }
        
        return allPaths;
    }
    
    /**
     * 查询多跳路径（支持1-N跳）- 使用权重排序
     * 使用明确的类型标签限制查询范围，提高查询性能
     */
    private List<PathResult> queryMultiHopPathsWithWeight(
            String startEntityName,
            String startClass,
            String targetClass,
            Integer maxPathLength,
            Double minWeight) {
        
        int maxHops = (maxPathLength != null && maxPathLength > 0) ? maxPathLength - 1 : 4;
        
        String startLabelWithNamespace = getLabelWithNamespace(startClass);
        String targetLabelWithNamespace = getLabelWithNamespace(targetClass);
        
        // 设置默认值
        double minWeightValue = (minWeight != null) ? minWeight : 0.0;
        
        // Cypher查询：查找多跳路径，使用weight排序
        // 兼容处理：如果weight不存在，则使用medical_reliability*prevalence作为降级方案
        String cypher = String.format(
            "MATCH path = (start:`%s` {%s: $startEntityName})-[*1..%d]->(end:`%s`) " +
            "WITH path, nodes(path) as pathNodes, relationships(path) as pathRels, start, end " +
            "WITH path, pathNodes, pathRels, start, end, " +
            "     reduce(w = 1.0, r IN pathRels | w * COALESCE(toFloat(r.weight), toFloat(r.medical_reliability) * toFloat(r.prevalence), 0.5)) as pathWeight " +
            "WHERE pathWeight >= $minWeight " +
            "RETURN " +
            "  start.%s as startNode, " +
            "  end.%s as endNode, " +
            "  size(pathNodes) as pathLength, " +
            "  pathWeight, " +
            "  [n IN pathNodes | n.%s] as nodeNames, " +
            "  [n IN pathNodes | head(labels(n))] as nodeTypes, " +
            "  [r IN pathRels | type(r)] as relationshipTypes, " +
            "  [r IN pathRels | COALESCE(r.reason, '')] as reasons " +
            "ORDER BY pathWeight DESC " +
            "LIMIT 10",
            startLabelWithNamespace, SchemaConstants.NAME_PROPERTY_KEY, maxHops, targetLabelWithNamespace,
            SchemaConstants.NAME_PROPERTY_KEY,
            SchemaConstants.NAME_PROPERTY_KEY,
            SchemaConstants.NAME_PROPERTY_KEY
        );
        
        List<Map<String, Object>> results = knowledgeGraphOps.executeQuery(cypher,
            Map.of("startEntityName", startEntityName, 
                   "minWeight", minWeightValue));
        
        List<PathResult> paths = new ArrayList<>();
        for (Map<String, Object> result : results) {
            PathResult path = buildPathResultWithWeight(result, startClass, targetClass);
            paths.add(path);
        }
        
        return paths;
    }
    
    /**
     * 构建PathResult对象 - 使用权重
     */
    private PathResult buildPathResultWithWeight(Map<String, Object> result, String startClass, String endClass) {
        PathResult path = new PathResult();
        
        // 基本信息
        path.setStartNode((String) result.get("startNode"));
        path.setStartNodeType(startClass);
        path.setEndNode((String) result.get("endNode"));
        path.setEndNodeType(endClass);
        path.setPathLength(((Number) result.get("pathLength")).intValue());
        
        // 使用权重
        double pathWeight = ((Number) result.get("pathWeight")).doubleValue();
        path.setWeightScore(pathWeight);
        path.setCombinedScore(pathWeight); // 综合评分直接使用权重
        
        // 为向后兼容设置旧字段
        path.setCredibilityScore(pathWeight);
        path.setPopularityScore(pathWeight);
        
        // 获取节点和关系信息
        @SuppressWarnings("unchecked")
        List<String> nodeNames = (List<String>) result.get("nodeNames");
        @SuppressWarnings("unchecked")
        List<String> nodeTypes = (List<String>) result.get("nodeTypes");
        @SuppressWarnings("unchecked")
        List<String> relationshipTypes = (List<String>) result.get("relationshipTypes");
        @SuppressWarnings("unchecked")
        List<String> reasons = (List<String>) result.get("reasons");
        
        // 构建节点列表
        List<PathResult.PathNode> nodes = new ArrayList<>();
        for (int i = 0; i < nodeNames.size(); i++) {
            PathResult.PathNode node = new PathResult.PathNode();
            node.setName(nodeNames.get(i));
            node.setType(i < nodeTypes.size() ? nodeTypes.get(i) : "Unknown");
            node.setLabel(nodeNames.get(i));
            nodes.add(node);
        }
        path.setNodes(nodes);
        
        // 设置关系列表
        path.setRelationships(relationshipTypes);
        
        // 构建路径文本（使用权重格式）
        String pathText = buildPathTextWithWeight(nodeNames, relationshipTypes, pathWeight);
        path.setPathText(pathText);
        
        // 构建推理文本
        String reasonText = buildReasonText(nodeNames, nodeTypes, relationshipTypes, reasons);
        path.setReasonText(reasonText);
        
        return path;
    }
    
    /**
     * 构建路径文本 - 用于RAG提示词（使用权重格式）
     * 格式: "糖尿病 --[适合]--> 有氧运动 --[包括]--> 快走 (权重:0.85)"
     */
    private String buildPathTextWithWeight(List<String> nodeNames, List<String> relationshipTypes,
                                           double weight) {
        StringBuilder sb = new StringBuilder();
        
        for (int i = 0; i < nodeNames.size(); i++) {
            sb.append(nodeNames.get(i));
            
            if (i < relationshipTypes.size()) {
                sb.append(" --[").append(relationshipTypes.get(i)).append("]--> ");
            }
        }
        
        sb.append(String.format(" (权重:%.2f)", weight));
        
        return sb.toString();
    }
    
    /**
     * 构建路径文本 - 用于RAG提示词（旧版格式，保留用于向后兼容）
     * 格式: "糖尿病 --[适合]--> 有氧运动 --[包括]--> 快走 (可信度:0.95, 常见度:0.88)"
     * @deprecated 请使用buildPathTextWithWeight
     */
    @Deprecated
    private String buildPathText(List<String> nodeNames, List<String> relationshipTypes,
                                  double credibility, double popularity) {
        StringBuilder sb = new StringBuilder();
        
        for (int i = 0; i < nodeNames.size(); i++) {
            sb.append(nodeNames.get(i));
            
            if (i < relationshipTypes.size()) {
                sb.append(" --[").append(relationshipTypes.get(i)).append("]--> ");
            }
        }
        
        sb.append(String.format(" (可信度:%.2f, 常见度:%.2f)", credibility, popularity));
        
        return sb.toString();
    }
    
    /**
     * 构建推理文本 - 用于RAG提示词（优化版）
     * 格式: "糖尿病 -[适合(有助于控制血糖)]-> 有氧运动 -[包括]-> 快走"
     * 优化：采用紧凑格式，减少冗余描述，提高可读性
     */
    private String buildReasonText(List<String> nodeNames, List<String> nodeTypes,
                                    List<String> relationshipTypes, List<String> reasons) {
        if (nodeNames == null || nodeNames.size() < 2) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        
        // 构建紧凑的路径描述
        for (int i = 0; i < nodeNames.size() - 1; i++) {
            sb.append(nodeNames.get(i));
            sb.append(" -[");
            sb.append(relationshipTypes.get(i));
            
            // 添加reason（如果有且不为空）
            if (i < reasons.size() && reasons.get(i) != null && !reasons.get(i).trim().isEmpty()) {
                sb.append("(").append(reasons.get(i)).append(")");
            }
            
            sb.append("]-> ");
        }
        
        // 添加最后一个节点
        sb.append(nodeNames.get(nodeNames.size() - 1));
        
        return sb.toString();
    }


    public String generateAggregatedReasonText(List<PathResult> paths) {
        if (paths == null || paths.isEmpty()) {
            return "";
        }

        // 使用Set存储去重的节点-关系-节点三元组
        Set<String> uniqueTriples = new LinkedHashSet<>();

        // 提取所有路径中的三元组
        for (PathResult path : paths) {
            if (path.getNodes() != null && path.getRelationships() != null) {
                List<PathResult.PathNode> nodes = path.getNodes();
                List<String> relationships = path.getRelationships();

                for (int i = 0; i < nodes.size() - 1 && i < relationships.size(); i++) {
                    String startNode = nodes.get(i).getName();
                    String relationship = relationships.get(i);
                    String endNode = nodes.get(i + 1).getName();

                    // 构建三元组字符串
                    String triple = String.format("%s -[%s]-> %s", startNode, relationship, endNode);
                    uniqueTriples.add(triple);
                }
            }
        }

        // 将去重后的三元组连接成聚合文本
        if (uniqueTriples.isEmpty()) {
            return "";
        }

        // 生成更智能的聚合文本
        return generateSmartAggregatedText(uniqueTriples);
    }

    /**
     * 生成智能聚合文本
     * 将三元组按语义关系重新组织，生成更易读的摘要
     */
    private static String generateSmartAggregatedText(Set<String> uniqueTriples) {
        if (uniqueTriples.isEmpty()) {
            return "";
        }

        // 如果三元组较少，直接连接
        if (uniqueTriples.size() <= 5) {
            return String.join(" | ", uniqueTriples);
        }

        // 按起点节点分组，但保持完整的三元组信息
        Map<String, List<String>> groupedByStart = new LinkedHashMap<>();

        for (String triple : uniqueTriples) {
            // 提取起点节点
            String startNode = triple.split(" -\\[")[0];
            groupedByStart.computeIfAbsent(startNode, k -> new ArrayList<>()).add(triple);
        }

        // 构建分组后的文本
        List<String> sections = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : groupedByStart.entrySet()) {
            String startNode = entry.getKey();
            List<String> triples = entry.getValue();

            if (triples.size() == 1) {
                // 单个三元组，直接添加
                sections.add(triples.get(0));
            } else {
                // 多个三元组，按关系类型分组
                Map<String, List<String>> relationGroups = new LinkedHashMap<>();

                for (String triple : triples) {
                    // 提取关系类型
                    String[] parts = triple.split(" -\\[");
                    if (parts.length > 1) {
                        String relationship = parts[1].split("\\]")[0];
                        String endNode = parts[1].split("\\]-> ")[1];

                        relationGroups.computeIfAbsent(relationship, k -> new ArrayList<>()).add(endNode);
                    }
                }

                // 构建该起点节点的描述
                List<String> nodeDescriptions = new ArrayList<>();
                for (Map.Entry<String, List<String>> relEntry : relationGroups.entrySet()) {
                    String relationship = relEntry.getKey();
                    List<String> endNodes = relEntry.getValue();

                    if (endNodes.size() == 1) {
                        nodeDescriptions.add(String.format("%s -[%s]-> %s", startNode, relationship, endNodes.get(0)));
                    } else {
                        nodeDescriptions.add(String.format("%s -[%s]-> %s", startNode, relationship, String.join("、", endNodes)));
                    }
                }

                sections.addAll(nodeDescriptions);
            }
        }

        return String.join(" | ", sections);
    }
}

