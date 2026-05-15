package com.mufeng.agenthub.biz.dal.hmschemegraph.enums;

import lombok.Getter;

/**
 * 审核状态枚举
 * 
 * @author System
 * @since 2025-11-21
 */
@Getter
public enum ReviewStatus {
    
    /**
     * 待审核（未导入到图谱）
     */
    PENDING(0, "待审核"),
    
    /**
     * 审核通过（已导入到图谱）
     */
    APPROVED(1, "审核通过"),
    
    /**
     * 审核拒绝
     */
    REJECTED(2, "审核拒绝");
    
    /**
     * 状态码
     */
    private final Integer code;
    
    /**
     * 状态描述
     */
    private final String description;
    
    ReviewStatus(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
    
    /**
     * 根据状态码获取枚举
     */
    public static ReviewStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (ReviewStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
    
    /**
     * 判断是否已导入（审核通过即已导入）
     */
    public boolean isImported() {
        return this == APPROVED;
    }
    
    /**
     * 判断是否需要审核
     */
    public boolean needsReview() {
        return this == PENDING;
    }
}

