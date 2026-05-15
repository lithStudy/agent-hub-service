package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询生成记录参数
 *
 * @author System
 * @since 2025-10-08
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryGenerationRecordsParam {
    
    /**
     * 记录类型：instance-实例，relationship-关系
     */
    private String recordType;
    
    /**
     * 批次号
     */
    private String batchNo;
    
    /**
     * 类名（实例记录使用）
     */
    private String className;
    
    /**
     * 起始类（关系记录使用）
     */
    private String startClass;
    
    /**
     * 结束类（关系记录使用）
     */
    private String endClass;
    
    /**
     * 审核状态：0-待审核，1-已通过，2-已拒绝
     */
    private Integer reviewStatus;
    
    /**
     * 页码，默认1
     */
    private Integer pageNum = 1;
    
    /**
     * 每页大小，默认20
     */
    private Integer pageSize = 20;
}

