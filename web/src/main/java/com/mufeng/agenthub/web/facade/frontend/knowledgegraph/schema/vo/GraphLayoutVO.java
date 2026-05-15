package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 图谱布局VO
 *
 * @author System
 * @since 2025-11-26
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "图谱布局信息")
public class GraphLayoutVO {
    
    @Schema(description = "命名空间名称")
    private String namespaceName;
    
    @Schema(description = "节点位置数据，key为节点标签，value为坐标对象{x, y}")
    private Map<String, Position> positions;
    
    /**
     * 节点位置
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "节点位置坐标")
    public static class Position {
        @Schema(description = "X坐标", example = "100.5")
        private Double x;
        
        @Schema(description = "Y坐标", example = "200.5")
        private Double y;
    }
}








