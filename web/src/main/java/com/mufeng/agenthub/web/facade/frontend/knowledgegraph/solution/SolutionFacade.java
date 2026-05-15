package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution;

import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.BatchGenerationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.SolutionEvaluationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.SolutionGenerationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo.SolutionEvaluationVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo.SolutionGenerationVO;

import java.util.List;

/**
 * 方案生成和评估Facade接口
 *
 * @author System
 * @since 2025-10-13
 */
public interface SolutionFacade {
    
    /**
     * 生成方案
     *
     * @param param 生成参数
     * @return 生成记录ID
     */
    String generateSolution(SolutionGenerationParam param);
    
    /**
     * 评估方案
     *
     * @param param 评估参数
     * @return 评估记录ID
     */
    String evaluateSolution(SolutionEvaluationParam param);
    
    /**
     * 批量生成和评估方案
     *
     * @param param 批量参数
     * @return 生成记录ID列表
     */
    String batchGenerateAndEvaluate(BatchGenerationParam param);
    
    /**
     * 查询生成记录
     *
     * @param recordId 记录ID
     * @return 生成记录
     */
    SolutionGenerationVO getGenerationRecord(String recordId);
    
    /**
     * 查询评估记录
     *
     * @param recordId 记录ID
     * @return 评估记录
     */
    SolutionEvaluationVO getEvaluationRecord(String recordId);
    
    /**
     * 查询生成记录的所有评估记录
     *
     * @param generationRecordId 生成记录ID
     * @return 评估记录列表
     */
    List<SolutionEvaluationVO> getEvaluationsByGenerationId(String generationRecordId);
    
    /**
     * 查询所有生成记录
     *
     * @return 生成记录列表
     */
    List<SolutionGenerationVO> getAllGenerationRecords();
}

