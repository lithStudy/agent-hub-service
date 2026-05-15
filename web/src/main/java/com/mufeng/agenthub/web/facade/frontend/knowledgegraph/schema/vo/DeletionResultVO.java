package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 删除结果VO
 *
 * @author System
 * @since 2025-01-03
 */
@Data
@Schema(description = "删除结果")
public class DeletionResultVO {
    
    @Schema(description = "删除类型：node-删除节点，relationship-删除关系", example = "node")
    private String deletionType;
    
    @Schema(description = "删除的目标名称", example = "疾病")
    private String targetName;
    
    @Schema(description = "是否成功删除", example = "true")
    private Boolean success;
    
    @Schema(description = "删除的实例数量", example = "5")
    private Integer deletedInstances;
    
    @Schema(description = "删除的关系数量", example = "12")
    private Integer deletedRelationships;
    
    @Schema(description = "删除的向量索引数量", example = "1")
    private Integer deletedVectorIndexes;
    
    @Schema(description = "警告信息列表")
    private List<String> warnings;
    
    @Schema(description = "详细信息")
    private Map<String, Object> details;
    
    @Schema(description = "操作消息", example = "成功删除类'疾病'及其相关数据")
    private String message;
}
