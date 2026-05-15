package com.mufeng.agenthub.biz.service.knowledgegrapheval;

import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.SolutionEvaluationRecordMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.SolutionGenerationRecordMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.SolutionEvaluationRecordPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.SolutionGenerationRecordPO;
import com.mufeng.agenthub.infrastructure.starter.batchtask.service.BatchTaskStatusService;
import com.mufeng.agenthub.infrastructure.util.IdGeneratorUtils;
import io.micrometer.common.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 方案生成和评估服务
 *
 * @author System
 * @since 2025-10-13
 */
@Slf4j
@Service
public class SolutionService {

    @Autowired
    @Qualifier("qWen32bClient")
    private ChatClient qWen32bClient;

    @Autowired
    @Qualifier("deepseekThinkClient")
    private ChatClient deepseekThinkClient;

    @Autowired
    @Qualifier("qWenMaxClient")
    private ChatClient qWenMaxClient;

    @Autowired
    private SolutionGenerationRecordMapper generationRecordMapper;

    @Autowired
    private SolutionEvaluationRecordMapper evaluationRecordMapper;

    @Autowired
    private BatchTaskStatusService batchTaskStatusService;

    @Autowired
    @Qualifier("batchTaskExecutor")
    private Executor batchTaskExecutor;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String FIXED_PLACEHOLDER = "{gen_result}";

    /**
     * 生成方案
     *
     * @param prompt 提示词
     * @param placeholderVars 占位符变量
     * @return 生成记录ID
     */
    public String generateSolution(String prompt, Map<String, String> placeholderVars) {
        return generateSolution(prompt, placeholderVars, null);
    }

    /**
     * 生成方案
     *
     * @param prompt 提示词
     * @param placeholderVars 占位符变量
     * @param batchIdentifier 批量标识
     * @return 生成记录ID
     */
    public String generateSolution(String prompt, Map<String, String> placeholderVars, String batchIdentifier) {
        long startTime = System.currentTimeMillis();
        
        // 创建生成记录
        SolutionGenerationRecordPO record = SolutionGenerationRecordPO.builder()
                .id(IdGeneratorUtils.getUlid())  // 生成业务ID
                .prompt(prompt)
                .placeholderVars(JSON.toJSONString(placeholderVars))
                .modelName("qwen3-32b")
                .status(0) // 生成中
                .batchIdentifier(batchIdentifier)
                .gmtCreated(LocalDateTime.now())
                .gmtModified(LocalDateTime.now())
                .isDeleted(0)
                .build();
        
        generationRecordMapper.insert(record);
        String recordId = record.getId();
        
        try {
            // 替换占位符
            String processedPrompt = replacePlaceholders(prompt, placeholderVars);
            
            log.info("开始生成方案，记录ID: {}, 处理后的提示词: {}", recordId, processedPrompt);
            
            // 调用大模型生成
            String result = qWen32bClient.prompt()
                    .user(processedPrompt)
                    .call()
                    .content();
            
            // 检查返回结果是否为空
            if (result == null || result.trim().isEmpty()) {
                log.warn("大模型返回空结果，记录ID: {}, processedPrompt: {}", recordId, processedPrompt);
                throw new IllegalStateException("大模型返回结果为空");
            }
            
            long generationTime = System.currentTimeMillis() - startTime;
            
            // 更新记录
            record.setGenerationResult(result);
            record.setGenerationTime(generationTime);
            record.setStatus(1); // 成功
            record.setGmtModified(LocalDateTime.now());
            
            generationRecordMapper.updateById(record);
            
            log.info("方案生成成功，记录ID: {}, 耗时: {}ms", recordId, generationTime);
            
        } catch (Exception e) {
            log.error("方案生成失败，记录ID: " + recordId, e);
            
            // 更新失败状态
            record.setStatus(2); // 失败
            record.setErrorMessage(e.getMessage());
            record.setGmtModified(LocalDateTime.now());
            
            generationRecordMapper.updateById(record);
        }
        
        return recordId;
    }

    /**
     * 评估方案
     *
     * @param generationRecordId 生成记录ID
     * @param evaluationPrompt 评估提示词
     * @param placeholderVars 占位符变量（不含固定占位符）
     * @return 评估记录ID
     */
    public String evaluateSolution(String generationRecordId, String evaluationPrompt, Map<String, String> placeholderVars) {
        return evaluateSolution(generationRecordId, evaluationPrompt, placeholderVars, null);
    }

    /**
     * 评估方案
     *
     * @param generationRecordId 生成记录ID
     * @param evaluationPrompt 评估提示词
     * @param placeholderVars 占位符变量（不含固定占位符）
     * @param batchIdentifier 批量标识
     * @return 评估记录ID
     */
    public String evaluateSolution(String generationRecordId, String evaluationPrompt, Map<String, String> placeholderVars, String batchIdentifier) {
        long startTime = System.currentTimeMillis();
        
        // 获取生成记录
        SolutionGenerationRecordPO generationRecord = generationRecordMapper.selectById(generationRecordId);
        if (generationRecord == null) {
            throw new IllegalArgumentException("生成记录不存在，ID: " + generationRecordId);
        }
        
        if (generationRecord.getStatus() != 1) {
            throw new IllegalArgumentException("生成记录状态不正确，无法进行评估");
        }
        
        // 创建评估记录
        SolutionEvaluationRecordPO record = SolutionEvaluationRecordPO.builder()
                .id(IdGeneratorUtils.getUlid())  // 生成业务ID
                .generationRecordId(generationRecordId)
                .evaluationPrompt(evaluationPrompt)
                .placeholderVars(JSON.toJSONString(placeholderVars))
                .modelName("qwen-max")
                .status(0) // 评估中
                .batchIdentifier(batchIdentifier)
                .gmtCreated(LocalDateTime.now())
                .gmtModified(LocalDateTime.now())
                .isDeleted(0)
                .build();
        
        evaluationRecordMapper.insert(record);
        String recordId = record.getId();
        
        try {
            // 合并占位符变量，添加固定占位符
            Map<String, String> allPlaceholders = new HashMap<>(placeholderVars != null ? placeholderVars : new HashMap<>());
            allPlaceholders.put(FIXED_PLACEHOLDER, generationRecord.getGenerationResult());
            
            // 替换占位符
            String processedPrompt = replacePlaceholders(evaluationPrompt, allPlaceholders);

            log.info("开始评估方案，记录ID: {}, 生成记录ID: {}, 处理后的评估提示词: {}",
                    recordId, generationRecordId, processedPrompt);
            
            // 调用大模型评估
//            String result = deepseekThinkClient.prompt()
//                    .user(processedPrompt)
//                    .call()
//                    .content();
            StringBuilder responseBuilder = new StringBuilder();
            StringBuilder responseReasonBuilder = new StringBuilder();
            deepseekThinkClient.prompt()
                    .user(processedPrompt).stream()
                    .chatResponse()
                    .doOnNext(chatResponse -> {
                        String reasoningContent = chatResponse.getResult().getOutput().getMetadata().get("reasoningContent").toString();
                        if (StringUtils.isNotEmpty(reasoningContent)) {
                            log.debug("deepseekThinkClient generationRecordId:{} llm reason out: {}",generationRecordId, reasoningContent);
                            responseReasonBuilder.append(reasoningContent);
                        }
                        String content = chatResponse.getResult().getOutput().getText();
                        if (content != null && !content.trim().isEmpty()) {
                            log.debug("deepseekThinkClient generationRecordId:{} llm content out: {}",generationRecordId, content);
                            responseBuilder.append(content);
                        }
                    })
                    .blockLast();
            String result = responseBuilder.toString();
            log.info("评估方案大模型返回，思考：{}，正文：{}",responseReasonBuilder,result);
            // 检查返回结果是否为空
            if (result == null || result.trim().isEmpty()) {
                log.warn("大模型返回空结果，记录ID: {}, processedPrompt: {}", recordId, processedPrompt);
                throw new IllegalStateException("大模型返回结果为空");
            }
            
            long evaluationTime = System.currentTimeMillis() - startTime;
            
            // 解析评分
            BigDecimal score = parseScoreFromResult(result);
            
            // 更新记录
            record.setEvaluationResult(result);
            record.setScore(score);
            record.setEvaluationTime(evaluationTime);
            record.setStatus(1); // 成功
            record.setGmtModified(LocalDateTime.now());
            
            evaluationRecordMapper.updateById(record);
            
            log.info("方案评估成功，记录ID: {}, 耗时: {}ms", recordId, evaluationTime);
            
        } catch (Exception e) {
            log.error("方案评估失败，记录ID: " + recordId, e);
            
            // 更新失败状态
            record.setStatus(2); // 失败
            record.setErrorMessage(e.getMessage());
            record.setGmtModified(LocalDateTime.now());
            
            evaluationRecordMapper.updateById(record);
        }
        
        return recordId;
    }

    /**
     * 查询生成记录
     *
     * @param recordId 记录ID
     * @return 生成记录
     */
    public SolutionGenerationRecordPO getGenerationRecord(String recordId) {
        return generationRecordMapper.selectById(recordId);
    }

    /**
     * 查询评估记录
     *
     * @param recordId 记录ID
     * @return 评估记录
     */
    public SolutionEvaluationRecordPO getEvaluationRecord(String recordId) {
        return evaluationRecordMapper.selectById(recordId);
    }

    /**
     * 查询生成记录的所有评估记录
     *
     * @param generationRecordId 生成记录ID
     * @return 评估记录列表
     */
    public List<SolutionEvaluationRecordPO> getEvaluationsByGenerationId(String generationRecordId) {
        return evaluationRecordMapper.selectByGenerationRecordId(generationRecordId);
    }

    /**
     * 查询所有生成记录
     *
     * @return 生成记录列表
     */
    public List<SolutionGenerationRecordPO> getAllGenerationRecords() {
        return generationRecordMapper.selectAll();
    }

    /**
     * 替换提示词中的占位符
     *
     * @param prompt 原始提示词
     * @param placeholderVars 占位符变量
     * @return 替换后的提示词
     */
    private String replacePlaceholders(String prompt, Map<String, String> placeholderVars) {
        if (placeholderVars == null || placeholderVars.isEmpty()) {
            return prompt;
        }
        
        String result = prompt;
        for (Map.Entry<String, String> entry : placeholderVars.entrySet()) {
            String placeholder = entry.getKey();
            String value = entry.getValue();
            
            // 确保占位符格式正确（{xxx}）
            if (!placeholder.startsWith("{")) {
                placeholder = "{" + placeholder;
            }
            if (!placeholder.endsWith("}")) {
                placeholder = placeholder + "}";
            }
            
            // 使用正则表达式替换，避免特殊字符问题
            result = result.replace(placeholder, value);
        }
        
        return result;
    }

    /**
     * 将Map转换为JSON字符串
     */
    private String convertMapToJson(Map<String, String> map) {
        if (map == null || map.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            log.error("转换Map到JSON失败", e);
            return null;
        }
    }

    /**
     * 从评估结果中解析方案评分
     * 输出格式：{"方案评分":评分总分,"评分依据":"评分依据内容..."}
     * 
     * @param result 评估结果
     * @return 方案评分，解析失败返回null
     */
    private BigDecimal parseScoreFromResult(String result) {
        if (result == null || result.trim().isEmpty()) {
            return null;
        }
        
        try {
            // 尝试提取JSON部分（可能包含其他文本）
            String jsonContent = extractJsonContent(result);
            if (jsonContent == null) {
                log.warn("未能从评估结果中提取JSON内容");
                return null;
            }
            
            // 解析JSON
            Map<String, Object> resultMap = objectMapper.readValue(jsonContent, new TypeReference<Map<String, Object>>() {});
            
            // 提取"方案评分"字段
            Object scoreObj = resultMap.get("方案评分");
            if (scoreObj == null) {
                log.warn("评估结果中未找到'方案评分'字段");
                return null;
            }
            
            // 转换为BigDecimal
            if (scoreObj instanceof Number) {
                return BigDecimal.valueOf(((Number) scoreObj).doubleValue());
            } else if (scoreObj instanceof String) {
                return new BigDecimal((String) scoreObj);
            } else {
                log.warn("方案评分字段类型无法识别: {}", scoreObj.getClass().getName());
                return null;
            }
            
        } catch (Exception e) {
            log.error("解析评估结果中的分数失败: {}", result, e);
            return null;
        }
    }
    
    /**
     * 从文本中提取JSON内容
     * 
     * @param text 文本
     * @return JSON字符串，未找到返回null
     */
    private String extractJsonContent(String text) {
        if (text == null) {
            return null;
        }
        
        // 尝试查找JSON对象（以{开头，以}结尾）
        Pattern pattern = Pattern.compile("\\{[^{}]*\"方案评分\"[^{}]*\\}", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(text);
        
        if (matcher.find()) {
            return matcher.group(0);
        }
        
        // 如果没有找到，尝试直接解析整个文本
        text = text.trim();
        if (text.startsWith("{") && text.endsWith("}")) {
            return text;
        }
        
        return null;
    }
    
    /**
     * 生成默认批量标识
     * 格式：yyymmddhhmmss
     * 
     * @return 批量标识
     */
    public String generateDefaultBatchIdentifier() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyMMddHHmmss");
        return now.format(formatter);
    }

    /**
     * 多线程批量生成和评估方案
     *
     * @param prompt 提示词
     * @param placeholderVars 占位符变量
     * @param evaluationPrompt 评估提示词
     * @param evaluationPlaceholderVars 评估占位符变量
     * @param rounds 轮次
     * @param batchIdentifier 批量标识
     * @return 生成记录ID列表
     */
    @Async
    public void batchGenerateAndEvaluateAsync(String prompt, Map<String, String> placeholderVars,
                                                     String evaluationPrompt, Map<String, String> evaluationPlaceholderVars,
                                                     int rounds, String batchIdentifier) {
        log.info("开始多线程批量生成和评估，轮次: {}, 批量标识: {}", rounds, batchIdentifier);
        
        // 创建批量任务状态跟踪
        batchTaskStatusService.createBatchTask(batchIdentifier, rounds);
        
        List<String> generationRecordIds = new ArrayList<>();
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        
        for (int i = 0; i < rounds; i++) {
            final int roundIndex = i + 1;
            
            // 为每个任务创建异步执行
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    log.info("开始执行第 {} 轮生成和评估", roundIndex);
                    
                    // 生成方案（同步执行，会等待完成）
                    String generationRecordId = generateSolution(prompt, placeholderVars, batchIdentifier);
                    generationRecordIds.add(generationRecordId);
                    
                    // 检查生成结果
                    SolutionGenerationRecordPO generationRecord = generationRecordMapper.selectById(generationRecordId);
                    if (generationRecord == null || generationRecord.getStatus() != 1) {
                        log.warn("第 {} 轮生成失败", roundIndex);
                        batchTaskStatusService.updateTaskCompletion(batchIdentifier, false);
                        return;
                    }
                    
                    // 评估方案（同步执行，会等待完成）
                    String evaluationRecordId = evaluateSolution(generationRecordId, evaluationPrompt, evaluationPlaceholderVars, batchIdentifier);
                    
                    // 检查评估结果
                    SolutionEvaluationRecordPO evaluationRecord = evaluationRecordMapper.selectById(evaluationRecordId);
                    if (evaluationRecord != null && evaluationRecord.getStatus() == 1) {
                        log.info("第 {} 轮生成和评估完成", roundIndex);
                        batchTaskStatusService.updateTaskCompletion(batchIdentifier, true);
                    } else {
                        log.warn("第 {} 轮评估失败", roundIndex);
                        batchTaskStatusService.updateTaskCompletion(batchIdentifier, false);
                    }
                    
                } catch (Exception e) {
                    log.error("第 {} 轮生成和评估出错", roundIndex, e);
                    batchTaskStatusService.updateTaskCompletion(batchIdentifier, false);
                }
            }, batchTaskExecutor);
            
            futures.add(future);
        }
        
        // 等待所有任务完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        
        log.info("多线程批量生成和评估完成，总轮次: {}，成功: {}", rounds, generationRecordIds.size());
    }

}

