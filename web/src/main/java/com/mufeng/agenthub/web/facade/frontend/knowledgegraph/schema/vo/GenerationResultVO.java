package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

/**
 * 生成结果VO
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class GenerationResultVO {
    
    /**
     * 是否成功
     */
    private Boolean success;
    
    /**
     * 输出文件名
     */
    private String fileName;
    
    /**
     * 目标生成数量
     */
    private Integer targetCount;
    
    /**
     * 实际生成数量
     */
    private Integer generatedCount;
    
    /**
     * 跳过数量
     */
    private Integer skippedCount;
    
    /**
     * 失败数量
     */
    private Integer failedCount;
    
    /**
     * 处理时间（毫秒）
     */
    private Long processingTime;
    
    /**
     * 错误信息
     */
    private String errorMessage;
    
    /**
     * 结果消息
     */
    private String resultMessage;
}
