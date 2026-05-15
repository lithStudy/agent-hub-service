package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.Map;

/**
 * Schema定义类 - 用于表示知识图谱中的类定义
 *
 * @author System
 * @since 2025-09-27
 */
@Data
public class SchemaDefinition {
    
    /**
     * 类名称
     */
    private String className;
    
    /**
     * 元数据信息
     */
    private MetaInfo meta;
    
    /**
     * 属性定义
     */
    private Map<String, String> prop;
    
    /**
     * 元数据信息
     */
    @Data
    public static class MetaInfo {
        /**
         * 类的描述
         */
        private String description;
        
        /**
         * 特殊提示词（可选）
         */
        private String specialPrompt;
        
        /**
         * 范围值标识（可选，默认false）
         * true表示该类的实例具有范围值属性，如血压值、血糖值等
         * false表示该类的实例没有范围值属性
         */
        private Boolean scope = false;
        
        /**
         * 节点颜色（十六进制格式，如 #0074D9）
         */
        private String color;
    }
}
