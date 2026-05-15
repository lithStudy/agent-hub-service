package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema;

import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param.KnowledgeGraphQueryParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.KnowledgeGraphQueryResultVO;

/**
 * 知识链路查询门面接口
 *
 * @author System
 * @since 2025-09-29
 */
public interface KnowledgeGraphQueryFacade {

    /**
     * 智能查询知识图谱
     * 使用自然语言查询，自动提取实体并查询到运动相关节点的路径
     * 结果适合作为RAG提示词使用
     *
     * @param param 查询参数
     * @return 查询结果，包含提取的实体和简化的路径信息
     */
    KnowledgeGraphQueryResultVO smartQueryKnowledgeGraph(KnowledgeGraphQueryParam param);
}
