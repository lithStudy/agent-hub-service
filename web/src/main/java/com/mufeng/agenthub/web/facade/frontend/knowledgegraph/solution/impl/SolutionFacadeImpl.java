package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.service.knowledgegrapheval.SolutionService;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.SolutionEvaluationRecordPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.SolutionGenerationRecordPO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.SolutionFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.BatchGenerationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.SolutionEvaluationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.param.SolutionGenerationParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo.SolutionEvaluationVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.solution.vo.SolutionGenerationVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 方案生成和评估Facade实现
 *
 * @author System
 * @since 2025-10-13
 */
@Slf4j
@Service
public class SolutionFacadeImpl implements SolutionFacade {
    
    @Autowired
    private SolutionService solutionService;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public String generateSolution(SolutionGenerationParam param) {
        return solutionService.generateSolution(param.getPrompt(), param.getPlaceholderVars());
    }
    
    @Override
    public String evaluateSolution(SolutionEvaluationParam param) {
        return solutionService.evaluateSolution(
                param.getGenerationRecordId(),
                param.getEvaluationPrompt(),
                param.getPlaceholderVars()
        );
    }
    
    @Override
    public SolutionGenerationVO getGenerationRecord(String recordId) {
        SolutionGenerationRecordPO po = solutionService.getGenerationRecord(recordId);
        return convertGenerationPOToVO(po);
    }
    
    @Override
    public SolutionEvaluationVO getEvaluationRecord(String recordId) {
        SolutionEvaluationRecordPO po = solutionService.getEvaluationRecord(recordId);
        return convertEvaluationPOToVO(po);
    }
    
    @Override
    public List<SolutionEvaluationVO> getEvaluationsByGenerationId(String generationRecordId) {
        List<SolutionEvaluationRecordPO> poList = solutionService.getEvaluationsByGenerationId(generationRecordId);
        return poList.stream()
                .map(this::convertEvaluationPOToVO)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<SolutionGenerationVO> getAllGenerationRecords() {
        List<SolutionGenerationRecordPO> poList = solutionService.getAllGenerationRecords();
        return poList.stream()
                .map(this::convertGenerationPOToVOWithScore)
                .collect(Collectors.toList());
    }
    
    @Override
    public String batchGenerateAndEvaluate(BatchGenerationParam param) {
        // 如果没有提供批量标识，生成默认标识
        String batchIdentifier = param.getBatchIdentifier();
        if (batchIdentifier == null || batchIdentifier.trim().isEmpty()) {
            batchIdentifier = solutionService.generateDefaultBatchIdentifier();
        }
        // 使用多线程批量执行
        solutionService.batchGenerateAndEvaluateAsync(
                param.getPrompt(),
                param.getPlaceholderVars(),
                param.getEvaluationPrompt(),
                param.getEvaluationPlaceholderVars(),
                param.getRounds(),
                batchIdentifier
        );
        return batchIdentifier;
    }
    
    /**
     * 转换生成记录PO到VO
     */
    private SolutionGenerationVO convertGenerationPOToVO(SolutionGenerationRecordPO po) {
        if (po == null) {
            return null;
        }
        
        return SolutionGenerationVO.builder()
                .id(po.getId())
                .prompt(po.getPrompt())
                .placeholderVars(convertJsonToMap(po.getPlaceholderVars()))
                .generationResult(po.getGenerationResult())
                .modelName(po.getModelName())
                .generationTime(po.getGenerationTime())
                .status(po.getStatus())
                .errorMessage(po.getErrorMessage())
                .batchIdentifier(po.getBatchIdentifier())
                .gmtCreated(po.getGmtCreated())
                .gmtModified(po.getGmtModified())
                .build();
    }
    
    /**
     * 转换评估记录PO到VO
     */
    private SolutionEvaluationVO convertEvaluationPOToVO(SolutionEvaluationRecordPO po) {
        if (po == null) {
            return null;
        }
        
        return SolutionEvaluationVO.builder()
                .id(po.getId())
                .generationRecordId(po.getGenerationRecordId())
                .evaluationPrompt(po.getEvaluationPrompt())
                .placeholderVars(convertJsonToMap(po.getPlaceholderVars()))
                .evaluationResult(po.getEvaluationResult())
                .score(po.getScore())
                .modelName(po.getModelName())
                .evaluationTime(po.getEvaluationTime())
                .status(po.getStatus())
                .errorMessage(po.getErrorMessage())
                .batchIdentifier(po.getBatchIdentifier())
                .gmtCreated(po.getGmtCreated())
                .gmtModified(po.getGmtModified())
                .build();
    }
    
    /**
     * 转换生成记录PO到VO（包含评估分数）
     */
    private SolutionGenerationVO convertGenerationPOToVOWithScore(SolutionGenerationRecordPO po) {
        if (po == null) {
            return null;
        }
        
        // 获取该生成记录的所有评估记录
        List<SolutionEvaluationRecordPO> evaluationList = solutionService.getEvaluationsByGenerationId(po.getId());
        
        // 计算评估分数统计
        Double maxScore = null;
        Double avgScore = null;
        Integer evaluationCount = evaluationList.size();
        
        if (!evaluationList.isEmpty()) {
            // 过滤出有分数的评估记录
            List<Double> scores = evaluationList.stream()
                    .filter(eval -> eval.getScore() != null)
                    .map(eval -> eval.getScore().doubleValue())
                    .collect(Collectors.toList());
            
            if (!scores.isEmpty()) {
                maxScore = scores.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
                avgScore = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            }
        }
        
        return SolutionGenerationVO.builder()
                .id(po.getId())
                .prompt(po.getPrompt())
                .placeholderVars(convertJsonToMap(po.getPlaceholderVars()))
                .generationResult(po.getGenerationResult())
                .modelName(po.getModelName())
                .generationTime(po.getGenerationTime())
                .status(po.getStatus())
                .errorMessage(po.getErrorMessage())
                .batchIdentifier(po.getBatchIdentifier())
                .gmtCreated(po.getGmtCreated())
                .gmtModified(po.getGmtModified())
                .maxScore(maxScore)
                .avgScore(avgScore)
                .evaluationCount(evaluationCount)
                .build();
    }
    
    /**
     * 将JSON字符串转换为Map
     */
    private Map<String, String> convertJsonToMap(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new HashMap<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            log.error("转换JSON到Map失败", e);
            return new HashMap<>();
        }
    }
}

