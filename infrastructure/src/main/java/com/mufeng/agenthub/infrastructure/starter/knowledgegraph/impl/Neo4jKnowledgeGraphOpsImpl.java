package com.mufeng.agenthub.infrastructure.starter.knowledgegraph.impl;

import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.WriteOperation;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.config.KnowledgeGraphProperties;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.context.NamespaceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Neo4j知识图谱操作实现
 * 使用Spring Data Neo4j作为Neo4j的实现方式
 * 支持命名空间，自动为所有label添加namespace前缀（格式：namespace_LabelName）
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
public class Neo4jKnowledgeGraphOpsImpl implements KnowledgeGraphOps {
    
    private final KnowledgeGraphProperties properties;
    private final Neo4jClient neo4jClient;
    private final TransactionTemplate transactionTemplate;
    
    public Neo4jKnowledgeGraphOpsImpl(KnowledgeGraphProperties properties) {
        this.properties = properties;
        // 这里需要注入Neo4jClient，实际使用时通过Spring容器注入
        this.neo4jClient = null;
        this.transactionTemplate = null;
    }
    
    public Neo4jKnowledgeGraphOpsImpl(KnowledgeGraphProperties properties, 
                                    Neo4jClient neo4jClient, 
                                    TransactionTemplate transactionTemplate) {
        this.properties = properties;
        this.neo4jClient = neo4jClient;
        this.transactionTemplate = transactionTemplate;
    }
    
    /**
     * 获取带namespace前缀的label
     */
    @Override
    public String getLabelWithNamespace(String label) {
        String namespace = NamespaceContext.getCurrentNamespace();
        return namespace + "_" + label;
    }
    
    @Override
    public void init(String uri, String username, String password) {
        log.info("Neo4j知识图谱连接初始化: {}", uri);
        // Spring Data Neo4j会自动处理连接初始化
    }
    
    @Override
    public void close() {
        log.info("Neo4j知识图谱连接关闭");
        // Spring Data Neo4j会自动处理连接关闭
    }
    
    @Override
    public List<Map<String, Object>> executeQuery(String query, Map<String, Object> parameters) {
        try {
            return neo4jClient.query(query)
                .bindAll(parameters)
                .fetch()
                .all()
                .stream()
                .map(record -> (Map<String, Object>) record)
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("执行查询失败: {}", query, e);
            throw new RuntimeException("执行查询失败", e);
        }
    }
    
    @Override
    public List<Map<String, Object>> executeQuery(String query) {
        return executeQuery(query, Map.of());
    }
    
    @Override
    public int executeWrite(String query, Map<String, Object> parameters) {
        try {
            return transactionTemplate.execute(status -> {
                var result = neo4jClient.query(query)
                    .bindAll(parameters)
                    .run();
                return result.counters().nodesCreated() + result.counters().relationshipsCreated();
            });
        } catch (Exception e) {
            log.error("执行写操作失败: {}", query, e);
            throw new RuntimeException("执行写操作失败", e);
        }
    }
    
    @Override
    public int executeWrite(String query) {
        return executeWrite(query, Map.of());
    }
    
    @Override
    public int executeBatchWrite(List<WriteOperation> operations) {
        if (operations == null || operations.isEmpty()) {
            return 0;
        }
        
        try {
            return transactionTemplate.execute(status -> {
                int processed = 0;
                for (WriteOperation operation : operations) {
                    try {
                        // 直接使用neo4jClient执行，避免嵌套事务
                        var result = neo4jClient.query(operation.getQuery())
                            .bindAll(operation.getParameters())
                            .run();
                        processed += (result.counters().nodesCreated() + result.counters().relationshipsCreated());
                    } catch (Exception e) {
                        log.error("批量写操作中的单个操作失败: {}, 参数: {}", operation.getQuery(), operation.getParameters(), e);
                        // 标记事务回滚并抛出异常
                        status.setRollbackOnly();
                        throw new RuntimeException("批量写操作中的操作失败: " + e.getMessage(), e);
                    }
                }
                log.debug("批量写操作成功处理{}个操作", processed);
                return processed;
            });
        } catch (Exception e) {
            log.error("批量写操作失败", e);
            throw new RuntimeException("批量写操作失败", e);
        }
    }
    
    @Override
    public boolean nodeExists(String label, String propertyKey, Object propertyValue) {
        String labelWithNamespace = getLabelWithNamespace(label);
        String query = String.format("MATCH (n:`%s`) WHERE n.%s = $value RETURN n LIMIT 1", labelWithNamespace, propertyKey);
        List<Map<String, Object>> results = executeQuery(query, Map.of("value", propertyValue));
        return !results.isEmpty();
    }
    
    @Override
    public boolean relationshipExists(String startLabel, String startPropertyKey, Object startValue,
                                   String endLabel, String endPropertyKey, Object endValue, 
                                   String relationshipType) {
        String startLabelWithNamespace = getLabelWithNamespace(startLabel);
        String endLabelWithNamespace = getLabelWithNamespace(endLabel);
        String query = String.format(
            "MATCH (a:`%s`)-[r:`%s`]->(b:`%s`) " +
            "WHERE a.%s = $startValue AND b.%s = $endValue " +
            "RETURN r LIMIT 1",
            startLabelWithNamespace, relationshipType, endLabelWithNamespace, startPropertyKey, endPropertyKey
        );
        
        List<Map<String, Object>> results = executeQuery(query, Map.of(
            "startValue", startValue,
            "endValue", endValue
        ));
        
        return !results.isEmpty();
    }
    
    @Override
    public void createNode(String label, Map<String, Object> properties) {
        String labelWithNamespace = getLabelWithNamespace(label);
        String query = String.format("CREATE (n:`%s` $props)", labelWithNamespace);
        executeWrite(query, Map.of("props", properties));
        log.debug("创建节点: {} - {}", labelWithNamespace, properties);
    }
    
    @Override
    public void createRelationship(String startLabel, String startPropertyKey, Object startValue,
                                 String endLabel, String endPropertyKey, Object endValue,
                                 String relationshipType, Map<String, Object> properties) {
        String startLabelWithNamespace = getLabelWithNamespace(startLabel);
        String endLabelWithNamespace = getLabelWithNamespace(endLabel);
        String query = String.format(
            "MATCH (a:`%s`) WHERE a.%s = $startValue " +
            "MATCH (b:`%s`) WHERE b.%s = $endValue " +
            "CREATE (a)-[r:`%s` $props]->(b)",
            startLabelWithNamespace, startPropertyKey, endLabelWithNamespace, endPropertyKey, relationshipType
        );
        
        Map<String, Object> params = Map.of(
            "startValue", startValue,
            "endValue", endValue,
            "props", properties != null ? properties : Map.of()
        );
        
        executeWrite(query, params);
        log.debug("创建关系: {} -[{}]-> {}", startValue, relationshipType, endValue);
    }
    
    @Override
    public String normalize(String text) {
        if (text == null) {
            return "";
        }
        
        // 转换为小写
        text = text.toLowerCase();
        // 去除空格
        text = text.replaceAll("\\s+", "");
        // 统一标点符号
        text = text.replaceAll("[，。、；：！？（）【】《》''「」『』]", "");
        
        return text;
    }
}
