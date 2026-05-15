package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import com.mufeng.agenthub.biz.dal.hmschemegraph.enums.ReviewStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 审核节点实例参数
 *
 * @author System
 * @since 2025-11-25
 */
@Data
public class ReviewNodeInstanceParam {
    
    /**
     * 记录ID列表
     */
    @NotEmpty(message = "记录ID列表不能为空")
    private List<String> recordIds;
    
    /**
     * 审核状态：1-通过，2-拒绝
     */
    @NotNull(message = "审核状态不能为空")
    private Integer reviewStatus;
    
    /**
     * 审核意见
     */
    private String reviewComment;
    
    /**
     * 审核人
     */
    private String reviewer;
    
    /**
     * 审核通过后是否自动导入，默认true
     */
    private Boolean autoImport = true;
    
    /**
     * 获取审核状态枚举
     */
    public ReviewStatus getReviewStatusEnum() {
        return ReviewStatus.fromCode(reviewStatus);
    }
}

