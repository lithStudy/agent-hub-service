package com.mufeng.agenthub.web.config;

import com.mufeng.agenthub.infrastructure.exception.AgentHubExceptionCode;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.context.NamespaceContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 命名空间拦截器 - 从请求中提取namespace并设置到NamespaceContext
 *
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Component
public class NamespaceInterceptor implements HandlerInterceptor {

    private static final String NAMESPACE_HEADER = "X-Namespace";
    private static final String DEFAULT_NAMESPACE = "default";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        try {
            String namespace = extractNamespace(request);
            NamespaceContext.setCurrentNamespace(namespace != null ? namespace : DEFAULT_NAMESPACE);
            log.debug("从请求中提取命名空间: {}, 方法: {}, 路径: {}", namespace, request.getMethod(), request.getRequestURI());
        } catch (Exception e) {
            log.warn("提取命名空间失败，使用默认值", e);
            NamespaceContext.setCurrentNamespace(DEFAULT_NAMESPACE);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 请求完成后清理Context，防止线程泄漏
        NamespaceContext.clear();
    }

    /**
     * 从请求中提取namespace
     * 优先级：请求头 > 查询参数 > 请求体JSON
     */
    private String extractNamespace(HttpServletRequest request) {
        // 1. 尝试从请求头中获取
        String namespace = request.getHeader(NAMESPACE_HEADER);
        if (namespace != null && !namespace.isEmpty()) {
            return namespace;
        }
        throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("命名空间不能为空");
    }
}
