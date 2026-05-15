package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.SchemaLoaderHelper;
import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 实体提取上下文
 * 在策略间传递数据的扁平化容器
 * 
 * @author System
 * @since 2025-10-14
 */
@Data
public class EntityExtractionContext {
    
    /**
     * 查询文本
     */
    private String queryText;
    
    /**
     * 已提取的实体 (实体名 -> 类型)
     */
    private Map<String, String> extractedEntities;
    
    /**
     * Schema加载器
     */
    private SchemaLoaderHelper schemaLoader;
    
    /**
     * 起点节点类型限制（可选）
     * 如果指定，则只提取这些类型的实体
     */
    private List<String> startNodeTypes;

    /**
     * 运行时元数据（用于策略间传递额外信息、配置参数等）
     */
    private Map<String, Object> metadata;
    
    public EntityExtractionContext() {
        this.extractedEntities = new HashMap<>();
        this.metadata = new HashMap<>();
    }
}

