package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction;

/**
 * 实体提取策略接口
 * 所有实体提取策略实现此接口，通过责任链模式串联执行
 * 
 * @author System
 * @since 2025-10-14
 */
public interface EntityExtractionStrategy {
    
    EntityExtractionStrategyEnum supports();
    
    /**
     * 执行策略，提取实体并添加到context.extractedEntities中
     * 
     * @param context 提取上下文
     */
    void execute(EntityExtractionContext context);
    
    /**
     * 执行顺序（数字越小越先执行）
     * 
     * @return 顺序值
     */
    int getOrder();
}

