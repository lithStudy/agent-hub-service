package com.mufeng.agenthub.infrastructure.starter.knowledgegraph.context;

import lombok.extern.slf4j.Slf4j;

/**
 * 命名空间上下文 - 使用ThreadLocal存储当前请求的namespace
 * 
 * @author System
 * @since 2025-10-20
 */
@Slf4j
public class NamespaceContext {
    
    private static final ThreadLocal<String> NAMESPACE_CONTEXT = new ThreadLocal<>();
    
    private static final String DEFAULT_NAMESPACE = "default";
    
    /**
     * 设置当前namespace
     */
    public static void setCurrentNamespace(String namespace) {
        if (namespace == null || namespace.isEmpty()) {
            NAMESPACE_CONTEXT.set(DEFAULT_NAMESPACE);
        } else {
            NAMESPACE_CONTEXT.set(namespace);
        }
        log.debug("设置命名空间上下文: {}", NAMESPACE_CONTEXT.get());
    }
    
    /**
     * 获取当前namespace，如果未设置则返回默认值
     */
    public static String getCurrentNamespace() {
        String namespace = NAMESPACE_CONTEXT.get();
        if (namespace == null || namespace.isEmpty()) {
            namespace = DEFAULT_NAMESPACE;
            NAMESPACE_CONTEXT.set(namespace);
        }
        return namespace;
    }
    
    /**
     * 获取当前namespace（可能为null）
     */
    public static String getCurrentNamespaceOrNull() {
        return NAMESPACE_CONTEXT.get();
    }
    
    /**
     * 清理当前namespace（防止线程泄漏）
     */
    public static void clear() {
        log.debug("清理命名空间上下文");
        NAMESPACE_CONTEXT.remove();
    }
}
