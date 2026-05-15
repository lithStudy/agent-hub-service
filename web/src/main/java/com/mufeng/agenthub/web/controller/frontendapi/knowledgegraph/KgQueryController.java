package com.mufeng.agenthub.web.controller.frontendapi.knowledgegraph;

import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.KnowledgeGraphQueryFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param.KnowledgeGraphQueryParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.KnowledgeGraphQueryResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 知识链路查询控制器
 *
 * @author System
 * @since 2025-09-29
 */
@Slf4j
@RestController("frontendKgQueryController")
@RequestMapping("/frontendapi/knowledgegraph/query")
@Tag(name = "知识图谱查询", description = "医学健康管理知识图谱查询接口")
public class KgQueryController {
    
    @Autowired
    private KnowledgeGraphQueryFacade knowledgeGraphQueryFacade;
    /**
     * 智能查询知识图谱
     *
     * 使用自然语言进行智能查询，系统会：
     * 1. 使用大模型从查询文本中提取实体
     * 2. 以提取的实体作为起点，在图谱中查询多跳路径
     * 3. 终点为：运动方式、运动类型、运动强度、运动注意事项
     * 4. 根据医学可信度和常见度对路径排序
     *
     * 返回的结果适合作为RAG提示词的一部分使用
     */
    @PostMapping("/paths")
    @Operation(summary = "智能查询", description = "使用自然语言智能查询知识图谱，自动提取实体并查询多跳路径")
    public Result<KnowledgeGraphQueryResultVO> smartQuery(@Validated @RequestBody KnowledgeGraphQueryParam param) {
        return Result.success(knowledgeGraphQueryFacade.smartQueryKnowledgeGraph(param));
    }

}
