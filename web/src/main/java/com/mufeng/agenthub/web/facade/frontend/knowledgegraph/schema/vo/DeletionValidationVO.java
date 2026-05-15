package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 删除校验结果VO
 *
 * @author System
 * @since 2025-01-03
 */
@Data
@Schema(description = "删除校验结果")
public class DeletionValidationVO {
    
    @Schema(description = "是否可以安全删除", example = "false")
    private Boolean canDeleteSafely;
    
    @Schema(description = "存在的实例数量", example = "5")
    private Integer instanceCount;
    
    @Schema(description = "存在的关系数量", example = "12")
    private Integer relationshipCount;
    
    @Schema(description = "警告信息列表")
    private List<String> warnings;
    
    @Schema(description = "建议操作", example = "建议先删除相关实例和关系，或使用级联删除")
    private String suggestion;
    
    @Schema(description = "需要确认的详细信息")
    private String confirmationMessage;
}
