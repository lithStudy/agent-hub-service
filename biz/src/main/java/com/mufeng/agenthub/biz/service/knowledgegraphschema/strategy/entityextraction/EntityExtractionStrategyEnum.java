package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction;

/**
 * 查询策略
 */
public enum EntityExtractionStrategyEnum {
    LLM_ROUGH,      // 大模型粗提取
    LLM_SCOPED_REFINEMENT,      // 大模型重新提取
    TEXT_SIMILARITY,    // 文本相似度提取
    VECTOR_SIMILARITY, // 向量相似度提取
    JSON_DIRECT_EXTRACTION, // 直接JSON提取
    ;
}
