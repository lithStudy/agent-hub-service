package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.util.Map;

/**
 * 类信息VO
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class ClassInfoVO {
    
    /**
     * 类名称
     */
    private String name;
    
    /**
     * 类描述
     */
    private String description;
    
    /**
     * 类属性定义
     */
    private Map<String, String> properties;
    
    /**
     * 特殊提示词（可选）
     */
    private String specialPrompt;
    
    /**
     * 节点颜色（十六进制格式，如 #0074D9）
     */
    private String color;
}
