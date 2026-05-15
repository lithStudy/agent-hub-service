package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 批量知识溯源结果
 *
 * @author System
 * @since 2025-12-01
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchProvenanceResultVO {
    
    /**
     * 是否成功
     */
    private Boolean success;
    
    /**
     * 总实例数
     */
    private Integer totalCount;
    
    /**
     * 成功溯源数（找到并关联了知识来源）
     */
    private Integer successCount;
    
    /**
     * 跳过数（已有溯源记录）
     */
    private Integer skippedCount;
    
    /**
     * 失败数（搜索失败或无结果）
     */
    private Integer failedCount;
    
    /**
     * 结果消息
     */
    private String message;
    
    /**
     * 详细结果列表
     */
    private List<ProvenanceItemResult> details;
    
    /**
     * 单个实例的溯源结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProvenanceItemResult {
        /**
         * 起始实例名称
         */
        private String startInstance;
        
        /**
         * 目标实例名称
         */
        private String endInstance;
        
        /**
         * 状态: success-成功, skipped-跳过, failed-失败
         */
        private String status;
        
        /**
         * 结果说明
         */
        private String message;
        
        /**
         * 关联的溯源记录ID列表
         */
        private List<String> provenanceIds;
        
        /**
         * 找到的相关依据数量
         */
        private Integer foundCount;
    }
}

