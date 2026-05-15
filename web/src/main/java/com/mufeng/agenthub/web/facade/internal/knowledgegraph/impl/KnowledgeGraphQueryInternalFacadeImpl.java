package com.mufeng.agenthub.web.facade.internal.knowledgegraph.impl;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SmartQueryResult;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.service.KnowledgeGraphSmartQueryService;
import com.mufeng.agenthub.web.facade.internal.knowledgegraph.KnowledgeGraphQueryInternalFacade;
import com.mufeng.agenthub.web.facade.internal.knowledgegraph.param.KnowledgeGraphQueryParam;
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
public class KnowledgeGraphQueryInternalFacadeImpl implements KnowledgeGraphQueryInternalFacade {
    

    @Autowired
    private KnowledgeGraphSmartQueryService smartQueryService;



    @Override
    public String smartQueryKnowledgeGraph(KnowledgeGraphQueryParam param) {
        log.info("开始处理智能查询请求: queryText={}, strategy={}",
            param.getQueryText(), param.getEntityExtractionStrategyNum());

        // 调用Service层执行查询
        SmartQueryResult serviceResult = smartQueryService.executeSmartQuery(
                param.getQueryText(),
                param.getMaxPathLength(),
                param.getMaxPaths(),
                param.getStartNodeTypes(),
                param.getEndNodeTypes(),
                param.getMinWeight(),
                param.getEntityExtractionStrategyNum()
            );
        return smartQueryService.generateAggregatedReasonText(serviceResult.getPaths());
    }

    
}
