package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 批量审核参数
 *
 * @author System
 * @since 2025-10-08
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchReviewParam {
    
    /**
     * 记录类型：instance-实例，relationship-关系
     */
    private String recordType;
    
    /**
     * 记录ID列表
     */
    private List<String> ids;
    
    /**
     * 审核状态：1-通过，2-拒绝
     */
    private Integer reviewStatus;
    
    /**
     * 审核意见
     */
    private String reviewComment;
    
    /**
     * 审核人
     */
    private String reviewer;
}

