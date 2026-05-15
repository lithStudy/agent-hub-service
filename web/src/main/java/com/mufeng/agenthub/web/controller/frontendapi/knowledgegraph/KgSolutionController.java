package com.mufeng.agenthub.web.controller.frontendapi.knowledgegraph;

import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.SolutionFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.BatchGenerationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.SolutionEvaluationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.SolutionGenerationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo.SolutionEvaluationVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo.SolutionGenerationVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 方案生成和评估Controller
 *
 * @author System
 * @since 2025-10-13
 */
@Slf4j
@RestController
@RequestMapping("/frontendapi/knowledgegraph/solution")
public class KgSolutionController {
    
    @Autowired
    private SolutionFacade solutionFacade;
    
    /**
     * 生成方案
     */
    @PostMapping("/generate")
    public Result<String> generateSolution(@RequestBody @Validated SolutionGenerationParam param) {
        log.info("收到方案生成请求，提示词长度: {}", param.getPrompt().length());
        String recordId = solutionFacade.generateSolution(param);
        return Result.success(recordId);
    }
    
    /**
     * 评估方案
     */
    @PostMapping("/evaluate")
    public Result<String> evaluateSolution(@RequestBody @Validated SolutionEvaluationParam param) {
        log.info("收到方案评估请求，生成记录ID: {}", param.getGenerationRecordId());
        String recordId = solutionFacade.evaluateSolution(param);
        return Result.success(recordId);
    }
    
    /**
     * 查询生成记录
     */
    @PostMapping("/generation/query")
    public Result<SolutionGenerationVO> getGenerationRecord(@RequestBody String recordId) {
        log.info("查询生成记录，ID: {}", recordId);
        SolutionGenerationVO vo = solutionFacade.getGenerationRecord(recordId);
        return Result.success(vo);
    }
    
    /**
     * 查询评估记录
     */
    @PostMapping("/evaluation/query")
    public Result<SolutionEvaluationVO> getEvaluationRecord(@RequestBody String recordId) {
        log.info("查询评估记录，ID: {}", recordId);
        SolutionEvaluationVO vo = solutionFacade.getEvaluationRecord(recordId);
        return Result.success(vo);
    }
    
    /**
     * 查询生成记录的所有评估记录
     */
    @PostMapping("/evaluations/query")
    public Result<List<SolutionEvaluationVO>> getEvaluationsByGenerationId(@RequestBody String generationRecordId) {
        log.info("查询生成记录的评估记录，生成记录ID: {}", generationRecordId);
        List<SolutionEvaluationVO> list = solutionFacade.getEvaluationsByGenerationId(generationRecordId);
        return Result.success(list);
    }
    
    /**
     * 查询所有生成记录
     */
    @PostMapping("/generations/query-all")
    public Result<List<SolutionGenerationVO>> getAllGenerationRecords() {
        log.info("查询所有生成记录");
        List<SolutionGenerationVO> list = solutionFacade.getAllGenerationRecords();
        return Result.success(list);
    }
    
    /**
     * 批量生成和评估方案
     */
    @PostMapping("/batch-generate-and-evaluate")
    public Result<String> batchGenerateAndEvaluate(@RequestBody @Validated BatchGenerationParam param) {
        log.info("收到批量生成和评估请求，轮次: {}", param.getRounds());
        // 异步执行，立即返回
        String batchNo = solutionFacade.batchGenerateAndEvaluate(param);
        return Result.success("批量任务已启动，请稍后在历史记录中查看结果:"+batchNo);
    }
}

