package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.impl;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SmartQueryResult;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.service.KnowledgeGraphSmartQueryService;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.KnowledgeGraphQueryFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param.KnowledgeGraphQueryParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.transform.KgEnhancementTransform;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.KnowledgeGraphQueryResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 知识链路查询门面实现类
 *
 * @author System
 * @since 2025-09-29
 */
@Slf4j
@Service
public class KnowledgeGraphQueryFacadeImpl implements KnowledgeGraphQueryFacade {
    

    @Autowired
    private KnowledgeGraphSmartQueryService smartQueryService;

    @Override
    public KnowledgeGraphQueryResultVO smartQueryKnowledgeGraph(KnowledgeGraphQueryParam param) {
        log.info("开始处理智能查询请求: queryText={}, strategy={}, minWeight={}",
            param.getQueryText(), param.getEntityExtractionStrategyNum(), param.getMinWeight());

        // 调用Service层执行查询，直接使用minWeight参数
        SmartQueryResult serviceResult = smartQueryService.executeSmartQueryWithWeight(
                param.getQueryText(),
                param.getMaxPathLength(),
                param.getMaxPaths(),
                param.getStartNodeTypes(),
                param.getEndNodeTypes(),
                param.getMinWeight(),
                param.getEntityExtractionStrategyNum()
            );

        // 转换为VO
        KnowledgeGraphQueryResultVO vo = KgEnhancementTransform.convertToVO(serviceResult);
        vo.setAggregatedReasonText(smartQueryService.generateAggregatedReasonText(serviceResult.getPaths()));

        log.info("智能查询完成，提取{}个实体，返回{}条路径",
            vo.getEntities().size(), vo.getPaths().size());

        return vo;
    }

    
}
