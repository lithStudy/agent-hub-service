package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Cypher查询结果VO
 *
 * @author System
 * @since 2025-01-XX
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CypherQueryResultVO {
    
    /**
     * 原始查询结果（每行是一个Map，包含查询返回的所有字段）
     */
    private List<Map<String, Object>> records;
    
    /**
     * 图谱节点列表（从查询结果中提取的节点）
     */
    private List<GraphNodeVO> nodes;
    
    /**
     * 图谱边列表（从查询结果中提取的关系）
     */
    private List<GraphEdgeVO> edges;
    
    /**
     * 查询结果行数
     */
    private Integer recordCount;
    
    /**
     * 提取的节点数量
     */
    private Integer nodeCount;
    
    /**
     * 提取的边数量
     */
    private Integer edgeCount;
    
    /**
     * 是否为写操作
     */
    private Boolean isWriteOperation;
    
    /**
     * 写操作影响的行数（仅写操作时有效）
     */
    private Integer affectedRows;
    
    /**
     * 执行的命令数量（多条命令时）
     */
    private Integer commandCount;
    
    /**
     * 每个命令的单独结果列表（多条命令时使用）
     */
    private List<CommandResult> commandResults;
    
    /**
     * 单个命令的结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommandResult {
        /**
         * 命令序号（从1开始）
         */
        private Integer index;
        
        /**
         * 执行的Cypher命令
         */
        private String command;
        
        /**
         * 是否为写操作
         */
        private Boolean isWriteOperation;
        
        /**
         * 写操作影响的行数（仅写操作时有效）
         */
        private Integer affectedRows;
        
        /**
         * 查询结果（每行是一个Map，包含查询返回的所有字段）
         */
        private List<Map<String, Object>> records;
        
        /**
         * 查询结果行数
         */
        private Integer recordCount;
        
        /**
         * 图谱节点列表（从查询结果中提取的节点）
         */
        private List<GraphNodeVO> nodes;
        
        /**
         * 图谱边列表（从查询结果中提取的关系）
         */
        private List<GraphEdgeVO> edges;
        
        /**
         * 提取的节点数量
         */
        private Integer nodeCount;
        
        /**
         * 提取的边数量
         */
        private Integer edgeCount;
    }
    
    /**
     * 图谱节点VO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GraphNodeVO {
        /**
         * 节点ID（唯一标识）
         */
        private String id;
        
        /**
         * 节点标签（显示名称）
         */
        private String label;
        
        /**
         * 节点类型（类名）
         */
        private String type;
        
        /**
         * 节点所有属性
         */
        private Map<String, Object> properties;
    }
    
    /**
     * 图谱边VO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GraphEdgeVO {
        /**
         * 边ID（唯一标识）
         */
        private String id;
        
        /**
         * 源节点ID
         */
        private String source;
        
        /**
         * 目标节点ID
         */
        private String target;
        
        /**
         * 关系类型
         */
        private String type;
        
        /**
         * 边所有属性
         */
        private Map<String, Object> properties;
    }
}

