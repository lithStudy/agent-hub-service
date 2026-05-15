package com.mufeng.agenthub.biz.dal.hmschemegraph.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 实例来源关联PO（知识溯源）
 *
 * @author System
 * @since 2025-11-28
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstanceSourceMappingPO {
    
    /**
     * 物理主键ID
     */
    private Long pkId;
    
    /**
     * 业务ID
     */
    private String id;
    
    /**
     * 实例类型：node-节点实例，relationship-关系实例
     */
    private String instanceType;
    
    /**
     * 实例标识
     * 节点：className::instanceName
     * 关系：startClass::endClass::relationshipType::startInstance::endInstance
     */
    private String instanceId;
    
    /**
     * 关联的数据来源ID
     */
    private String sourceId;
    
    /**
     * 依据摘要（AI自动生成）
     */
    private String evidenceSummary;
    
    /**
     * 依据原文片段
     */
    private String evidenceContent;
    
    /**
     * 搜索类型：file_upload-文件上传，web_search-联网搜索
     */
    private String searchType;
    
    /**
     * 相关度评分（1-10）
     */
    private BigDecimal relevanceScore;
    
    /**
     * 创建时间
     */
    private LocalDateTime gmtCreated;
    
    /**
     * 修改时间
     */
    private LocalDateTime gmtModified;
    
    /**
     * 逻辑删除时间
     */
    private LocalDateTime gmtDeleted;
    
    /**
     * 是否删除：0-未删除，1-已删除
     */
    private Integer isDeleted;
    
    /**
     * 实例类型常量
     */
    public static final String TYPE_NODE = "node";
    public static final String TYPE_RELATIONSHIP = "relationship";
    
    /**
     * 搜索类型常量
     */
    public static final String SEARCH_FILE_UPLOAD = "file_upload";
    public static final String SEARCH_WEB_SEARCH = "web_search";
    
    /**
     * 构建节点实例标识
     */
    public static String buildNodeInstanceId(String className, String instanceName) {
        return className + "::" + instanceName;
    }
    
    /**
     * 构建关系实例标识
     */
    public static String buildRelationshipInstanceId(String startClass, String endClass, 
            String relationshipType, String startInstance, String endInstance) {
        return startClass + "::" + endClass + "::" + relationshipType + "::" + startInstance + "::" + endInstance;
    }
}

