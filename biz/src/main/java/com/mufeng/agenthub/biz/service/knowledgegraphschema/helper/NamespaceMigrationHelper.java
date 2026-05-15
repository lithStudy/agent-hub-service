package com.mufeng.agenthub.biz.service.knowledgegraphschema.helper;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.service.NamespaceService;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.MigrationSummary;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.ClassDefinitionMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.RelationshipDefinitionMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 命名空间迁移助手 - 负责将Neo4j中的旧标签迁移到新的命名空间格式
 *
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Component
public class NamespaceMigrationHelper {
    
    @Resource
    private Neo4jClient neo4jClient;
    
    @Resource
    private NamespaceService namespaceService;
    
    @Resource
    private ClassDefinitionMapper classDefinitionMapper;
    
    @Resource
    private RelationshipDefinitionMapper relationshipDefinitionMapper;
    
    private static final String DEFAULT_NAMESPACE = "diagnosisScheme";
//    private static final String DEFAULT_NAMESPACE = "hmschemegraph";
    private static final int BATCH_SIZE = 1000;
    
    /**
     * 获取所有待迁移的标签（不含下划线的旧格式标签）
     */
    public List<String> getUnmigratedLabels() {
        log.info("开始查询待迁移的标签...");
        
        String cypher = "CALL db.labels() YIELD label " +
                        "WHERE NOT label CONTAINS '_' " +
                        "RETURN label";
        
        List<String> labels = new ArrayList<>();
        neo4jClient.query(cypher)
                .fetchAs(String.class)
                .mappedBy((typeSystem, record) -> record.get("label").asString())
                .all()
                .forEach(labels::add);
        
        log.info("查询到 {} 个待迁移的标签: {}", labels.size(), labels);
        return labels;
    }
    
    /**
     * 迁移单个标签的所有节点（分批循环执行）
     * 
     * @param oldLabel 旧标签名称
     * @param namespace 命名空间
     * @return 迁移的节点总数
     */
    private int migrateLabelInBatches(String oldLabel, String namespace) {
        log.info("开始迁移标签: {} -> {}_{}", oldLabel, namespace, oldLabel);

        String newLabel = namespace + "_" + oldLabel;
        int totalUpdated = 0;
        int batchCount = 0;
        
        while (true) {
            // 使用反引号包裹标签名，处理特殊字符
            String cypher = String.format(
                "MATCH (n:`%s`) " +
                "WITH n LIMIT %d " +
                "SET n:`%s` " +
                "REMOVE n:`%s` " +
                "RETURN count(n) as updated",
                oldLabel, BATCH_SIZE, newLabel, oldLabel
            );
            
            Integer updated = neo4jClient.query(cypher)
                    .fetchAs(Integer.class)
                    .mappedBy((typeSystem, record) -> record.get("updated").asInt())
                    .one()
                    .orElse(0);
            
            totalUpdated += updated;
            batchCount++;
            
            log.debug("标签 {} 第 {} 批迁移完成，本批更新 {} 个节点", oldLabel, batchCount, updated);
            
            // 如果本批次没有更新任何节点，说明迁移完成
            if (updated == 0) {
                break;
            }
        }
        
        log.info("标签 {} 迁移完成，共迁移 {} 个节点，执行 {} 批次", oldLabel, totalUpdated, batchCount);
        return totalUpdated;
    }
    
    /**
     * 执行完整迁移（Neo4j + SQLite）
     */
    public MigrationSummary migrateAllToNamespace() {
        log.info("========== 开始执行命名空间迁移 ==========");
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. 确保命名空间存在
            NamespacePO namespace = ensureNamespaceExists();
            log.info("目标命名空间: {} (ID: {})", namespace.getNamespaceName(), namespace.getId());
            
            // 2. 获取所有待迁移的标签
            List<String> labels = getUnmigratedLabels();
            
            if (labels.isEmpty()) {
                log.info("没有需要迁移的标签");
                return MigrationSummary.builder()
                        .totalLabels(0)
                        .totalNodesUpdated(0)
                        .durationMs(System.currentTimeMillis() - startTime)
                        .message("没有需要迁移的标签")
                        .build();
            }
            
            // 3. 迁移Neo4j中的所有标签
            int totalNodesUpdated = 0;
            for (String label : labels) {
                try {
                    int updated = migrateLabelInBatches(label, DEFAULT_NAMESPACE);
                    totalNodesUpdated += updated;
                } catch (Exception e) {
                    log.error("迁移标签 {} 时发生错误", label, e);
                    throw new RuntimeException("迁移标签 " + label + " 失败: " + e.getMessage(), e);
                }
            }
            
            // 4. 更新SQLite中的命名空间关联
//            updateSQLiteNamespaceReferences(namespace.getId());
            
            long duration = System.currentTimeMillis() - startTime;
            String message = String.format(
                "迁移成功完成！共迁移 %d 个标签，%d 个节点，耗时 %.2f 秒",
                labels.size(), totalNodesUpdated, duration / 1000.0
            );
            
            log.info("========== 迁移完成 ==========");
            log.info(message);
            
            return MigrationSummary.builder()
                    .totalLabels(labels.size())
                    .totalNodesUpdated(totalNodesUpdated)
                    .durationMs(duration)
                    .message(message)
                    .build();
                    
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            String errorMessage = "迁移失败: " + e.getMessage();
            log.error("========== 迁移失败 ==========", e);
            
            return MigrationSummary.builder()
                    .totalLabels(0)
                    .totalNodesUpdated(0)
                    .durationMs(duration)
                    .message(errorMessage)
                    .build();
        }
    }
    
    /**
     * 确保命名空间存在，不存在则创建
     */
    private NamespacePO ensureNamespaceExists() {
        NamespacePO namespace = namespaceService.getNamespaceByName(DEFAULT_NAMESPACE);
        
        if (namespace == null) {
            log.info("命名空间 {} 不存在，创建中...", DEFAULT_NAMESPACE);
            namespace = namespaceService.createNamespace(
                DEFAULT_NAMESPACE,
                "默认命名空间（HMS主题图谱）"
            );
            log.info("命名空间创建成功: {}", namespace);
        }
        
        return namespace;
    }
//
//    /**
//     * 更新SQLite数据库中的命名空间引用
//     */
//    private void updateSQLiteNamespaceReferences(Long namespaceId) {
//        log.info("开始更新SQLite数据库的命名空间引用...");
//
//        try {
//            // 更新class_definition表
//            int classUpdated = classDefinitionMapper.updateNamespaceId(namespaceId, 1L);
//            log.info("更新class_definition表，影响 {} 行", classUpdated);
//
//            // 更新relationship_definition表
//            int relUpdated = relationshipDefinitionMapper.updateNamespaceId(namespaceId, 1L);
//            log.info("更新relationship_definition表，影响 {} 行", relUpdated);
//
//            log.info("SQLite数据库更新完成");
//        } catch (Exception e) {
//            log.error("更新SQLite数据库失败", e);
//            throw new RuntimeException("更新SQLite数据库失败: " + e.getMessage(), e);
//        }
//    }
}

