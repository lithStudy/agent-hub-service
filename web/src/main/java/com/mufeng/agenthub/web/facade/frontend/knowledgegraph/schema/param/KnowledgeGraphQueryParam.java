package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 知识图谱智能查询参数
 *
 * @author System
 * @since 2025-10-10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeGraphQueryParam {
    
    /**
     * 用户输入的自然语言查询文本
     */
    @NotBlank(message = "查询文本不能为空")
    @Size(min = 2, max = 2000, message = "查询文本长度必须在2-2000字符之间")
    private String queryText;
    
    /**
     * 最大路径长度限制（可选，默认5）
     * 防止查询过长的路径，提升性能
     */
    @Min(value = 2, message = "最大路径长度不能小于2")
    @Max(value = 10, message = "最大路径长度不能大于10")
    @Builder.Default
    private Integer maxPathLength = 5;
    
    /**
     * 最大返回路径数量（可选，默认20）
     */
    @Min(value = 1, message = "返回路径数量不能小于1")
    @Max(value = 100, message = "返回路径数量不能大于100")
    @Builder.Default
    private Integer maxPaths = 20;
    
    /**
     * 指定的终点节点类型列表（可选）
     * 如果不指定，默认查询：运动方式、运动类型、运动强度、运动注意事项
     */
    private List<String> endNodeTypes;
    
    /**
     * 指定的起点节点类型列表（可选）
     * 如果不指定，则从查询文本中提取的所有实体都可以作为起点
     */
    private List<String> startNodeTypes;
    
    /**
     * 是否启用评分排序（可选，默认true）
     * 如果启用，会根据医学可信度和常见度进行排序
     */
    @Builder.Default
    private Boolean enableScoring = true;
    
    /**
     * 最低权重（可选，默认0.0）
     * 用于过滤权重偏低的路径数据
     */
    @Min(value = 0, message = "最低权重不能小于0")
    @Max(value = 1, message = "最低权重不能大于1")
    @Builder.Default
    private Double minWeight = 0.0;
    
    /**
     * @deprecated 请使用minWeight，保留用于向后兼容
     */
    @Deprecated
    @Min(value = 0, message = "可信度权重不能小于0")
    @Max(value = 1, message = "可信度权重不能大于1")
    @Builder.Default
    private Double credibilityWeight = 0.7;
    
    /**
     * @deprecated 请使用minWeight，保留用于向后兼容
     */
    @Deprecated
    @Min(value = 0, message = "常见度权重不能小于0")
    @Max(value = 1, message = "常见度权重不能大于1")
    @Builder.Default
    private Double popularityWeight = 0.3;
    
    /**
     * @deprecated 请使用minWeight，保留用于向后兼容
     */
    @Deprecated
    @Min(value = 0, message = "最低可信度不能小于0")
    @Max(value = 1, message = "最低可信度不能大于1")
    @Builder.Default
    private Double minCredibility = 0.0;
    
    /**
     * @deprecated 请使用minWeight，保留用于向后兼容
     */
    @Deprecated
    @Min(value = 0, message = "最低常见度不能小于0")
    @Max(value = 1, message = "最低常见度不能大于1")
    @Builder.Default
    private Double minPopularity = 0.0;
    
    @Builder.Default
    private Integer entityExtractionStrategyNum = 1;
}

