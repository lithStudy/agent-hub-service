package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 生成结果模型
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class GenerationResult {
    
    /**
     * 生成的实例列表
     */
    private List<InstanceData> instances;
    
    /**
     * 生成的关系列表
     */
    private List<RelationshipData> relationships;
    
    /**
     * 输出文件名
     */
    private String outputFileName;
    
    /**
     * 生成统计信息
     */
    private Statistics statistics;
    
    /**
     * 是否成功
     */
    private boolean success;
    
    /**
     * 错误信息
     */
    private String errorMessage;
    
    public GenerationResult() {
        this.instances = new ArrayList<>();
        this.relationships = new ArrayList<>();
        this.statistics = new Statistics();
        this.success = true;
    }
    
    /**
     * 统计信息
     */
    @Data
    public static class Statistics {

        /**
         * 实际生成数量
         */
        private int generatedCount;
        
        /**
         * 跳过的数量（已存在）
         */
        private int skippedCount;
        
        /**
         * 失败的数量
         */
        private int failedCount;
        
        /**
         * 处理时间（毫秒）
         */
        private long processingTime;
    }
}
