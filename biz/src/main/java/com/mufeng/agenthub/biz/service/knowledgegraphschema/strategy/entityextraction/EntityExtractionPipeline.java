package com.mufeng.agenthub.biz.service.knowledgegraphschema.strategy.entityextraction;

//import com.drew.lang.StringUtil;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.service.KnowledgeGraphSmartQueryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 实体提取Pipeline执行器
 * 负责策略的注册、排序和串联执行
 * 
 * @author System
 * @since 2025-10-14
 */
@Slf4j
@Component
public class EntityExtractionPipeline {
    
    private final List<EntityExtractionStrategy> strategies;
    
    @Autowired
    public EntityExtractionPipeline(List<EntityExtractionStrategy> strategies) {
        // Spring自动注入所有策略实现，按Order排序
        this.strategies = strategies.stream()
            .sorted(Comparator.comparingInt(EntityExtractionStrategy::getOrder))
            .collect(Collectors.toList());
        
        log.info("EntityExtractionPipeline初始化完成，加载{}个策略: {}", 
            this.strategies.size(),
            this.strategies.stream()
                .map(s -> s.getClass().getSimpleName() + "(order=" + s.getOrder() + ")")
                .collect(Collectors.joining(", ")));
    }
    
    /**
     * 执行Pipeline，串联执行所有支持的策略
     * 
     * @param context 提取上下文
     * @return 最终提取的实体映射
     */
    public Map<String, String> execute(EntityExtractionContext context,Integer strategyNum) {
        log.info("开始执行实体提取Pipeline，查询文本: {}", context.getQueryText());
        List<EntityExtractionStrategyEnum> strategyCollect = KnowledgeGraphSmartQueryService.getStrategyCollect(strategyNum);

        for (EntityExtractionStrategy strategy : strategies) {
            if (!strategyCollect.contains(strategy.supports())) {
                continue;
            }
            log.info("执行策略: {}", strategy.getClass().getSimpleName());
            try {
                strategy.execute(context);
                Map<String, String> extractedEntitiesTemp = context.getExtractedEntities();
                extractedEntitiesTemp = extractedEntitiesTemp.entrySet().stream()
                        .filter(entry -> StringUtils.isNotBlank(entry.getValue()) && StringUtils.isNotBlank(entry.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
                context.setExtractedEntities(extractedEntitiesTemp);

                log.info("策略执行完成，当前已提取{}个实体",
                        context.getExtractedEntities().size());
            } catch (Exception e) {
                log.error("策略执行失败: {}", strategy.getClass().getSimpleName(), e);
                // 策略失败不中断整个Pipeline，继续执行下一个策略
            }
        }

        if (context.getExtractedEntities() != null) {
            for (Map.Entry<String, String> stringStringEntry : context.getExtractedEntities().entrySet()) {

            }
        }
        
        log.info("实体提取Pipeline执行完成，共提取{}个实体: {}", 
            context.getExtractedEntities().size(),
            context.getExtractedEntities().keySet());
        
        return context.getExtractedEntities();
    }
}

