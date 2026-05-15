package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 保存图谱布局参数
 *
 * @author System
 * @since 2025-11-26
 */
@Data
@Schema(description = "保存图谱布局参数")
public class SaveGraphLayoutParam {
    
    @NotBlank(message = "命名空间名称不能为空")
    @Schema(description = "命名空间名称", required = true, example = "default")
    private String namespaceName;
    
    @Schema(description = "节点位置数据，key为节点标签，value为坐标对象{x, y}", required = true)
    private Map<String, Position> positions;
    
    /**
     * 节点位置
     */
    @Data
    @Schema(description = "节点位置坐标")
    public static class Position {
        @Schema(description = "X坐标", example = "100.5")
        private Double x;
        
        @Schema(description = "Y坐标", example = "200.5")
        private Double y;
    }
}








