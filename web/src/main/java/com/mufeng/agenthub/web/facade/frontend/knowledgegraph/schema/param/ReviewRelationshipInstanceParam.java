package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import com.mufeng.agenthub.biz.dal.hmschemegraph.enums.ReviewStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 审核关系实例参数
 *
 * @author System
 * @since 2025-11-21
 */
@Data
public class ReviewRelationshipInstanceParam {
    
    /**
     * 记录ID列表（支持批量审核）
     */
    @NotEmpty(message = "记录ID列表不能为空")
    private List<String> recordIds;
    
    /**
     * 审核状态：APPROVED-通过，REJECTED-拒绝
     */
    @NotNull(message = "审核状态不能为空")
    private Integer reviewStatus;
    
    /**
     * 审核意见（可选）
     */
    private String reviewComment;
    
    /**
     * 审核人（可选，可以从登录信息中获取）
     */
    private String reviewer;
    
    /**
     * 获取审核状态枚举
     */
    public ReviewStatus getReviewStatusEnum() {
        return ReviewStatus.fromCode(reviewStatus);
    }
}

