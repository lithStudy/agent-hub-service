package com.mufeng.agenthub.infrastructure.starter.knowledgegraph;

import java.util.List;
import java.util.Map;

/**
 * 知识图谱操作接口
 * 提供知识图谱的通用操作能力，包括查询、写入、节点和关系管理
 *
 * @author System
 * @since 2025-09-28
 */
public interface KnowledgeGraphOps {
    
    /**
     * 初始化知识图谱连接
     *
     * @param uri      连接URI
     * @param username 用户名
     * @param password 密码
     */
    void init(String uri, String username, String password);
    
    /**
     * 关闭知识图谱连接
     */
    void close();
    
    /**
     * 执行查询操作（带参数）
     *
     * @param query      查询语句
     * @param parameters 查询参数
     * @return 查询结果列表
     */
    List<Map<String, Object>> executeQuery(String query, Map<String, Object> parameters);
    
    /**
     * 执行查询操作（无参数）
     *
     * @param query 查询语句
     * @return 查询结果列表
     */
    List<Map<String, Object>> executeQuery(String query);
    
    /**
     * 执行写操作（带参数）
     *
     * @param query      写操作语句
     * @param parameters 操作参数
     * @return 影响的行数
     */
    int executeWrite(String query, Map<String, Object> parameters);
    
    /**
     * 执行写操作（无参数）
     *
     * @param query 写操作语句
     * @return 影响的行数
     */
    int executeWrite(String query);
    
    /**
     * 执行批量写操作
     *
     * @param operations 写操作列表
     * @return 处理的操作数量
     */
    int executeBatchWrite(List<WriteOperation> operations);
    
    /**
     * 检查节点是否存在
     *
     * @param label         节点标签
     * @param propertyKey   属性键
     * @param propertyValue 属性值
     * @return 节点是否存在
     */
    boolean nodeExists(String label, String propertyKey, Object propertyValue);
    
    /**
     * 检查关系是否存在
     *
     * @param startLabel       起始节点标签
     * @param startPropertyKey 起始节点属性键
     * @param startValue       起始节点属性值
     * @param endLabel         结束节点标签
     * @param endPropertyKey   结束节点属性键
     * @param endValue         结束节点属性值
     * @param relationshipType 关系类型
     * @return 关系是否存在
     */
    boolean relationshipExists(String startLabel, String startPropertyKey, Object startValue,
                             String endLabel, String endPropertyKey, Object endValue, 
                             String relationshipType);
    
    /**
     * 创建节点
     *
     * @param label      节点标签
     * @param properties 节点属性
     */
    void createNode(String label, Map<String, Object> properties);
    
    /**
     * 创建关系
     *
     * @param startLabel       起始节点标签
     * @param startPropertyKey 起始节点属性键
     * @param startValue       起始节点属性值
     * @param endLabel         结束节点标签
     * @param endPropertyKey   结束节点属性键
     * @param endValue         结束节点属性值
     * @param relationshipType 关系类型
     * @param properties       关系属性
     */
    void createRelationship(String startLabel, String startPropertyKey, Object startValue,
                           String endLabel, String endPropertyKey, Object endValue,
                           String relationshipType, Map<String, Object> properties);
    
    /**
     * 标准化文本
     * 用于知识图谱中的文本匹配和去重
     *
     * @param text 原始文本
     * @return 标准化后的文本
     */
    String normalize(String text);
    
    /**
     * 获取带命名空间前缀的label
     * 格式：namespace_label
     *
     * @param label 原始label
     * @return 带命名空间前缀的label
     */
    String getLabelWithNamespace(String label);
}



