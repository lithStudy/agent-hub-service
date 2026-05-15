package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 批量操作结果VO
 *
 * @author System
 * @since 2025-10-08
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchOperationResultVO {
    
    /**
     * 是否成功
     */
    private Boolean success;
    
    /**
     * 消息
     */
    private String message;
    
    /**
     * 操作类型
     */
    private String operationType;
    
    /**
     * 影响的记录数
     */
    private Integer affectedCount;
    
    /**
     * 额外信息
     */
    private Object extraInfo;
}

