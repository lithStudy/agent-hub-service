package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 批量导入已审核通过记录参数
 *
 * @author System
 * @since 2025-10-08
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchImportApprovedParam {
    
    /**
     * 记录类型：instance-实例，relationship-关系
     */
    private String recordType;
    
    /**
     * 批次号（可选，如果不指定则导入所有已通过的记录）
     */
    private String batchNo;
    
    /**
     * 类名（实例记录使用，可选）
     */
    private String className;
    
    /**
     * 起始类（关系记录使用，可选）
     */
    private String startClass;
    
    /**
     * 结束类（关系记录使用，可选）
     */
    private String endClass;
}

