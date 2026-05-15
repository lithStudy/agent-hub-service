package com.mufeng.agenthub.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 前端SPA路由配置
 * 处理前端应用的路由转发
 *
 * @author System
 * @since 2025-10-21
 */
@Configuration
public class AgentHubWebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置前端静态资源路径 - 使用通配符匹配所有静态资源
        // 这个配置会优先于 Controller 匹配，确保静态资源不被拦截
//        registry.addResourceHandler("/agent-hub/frontend/**")
//                .addResourceLocations("classpath:/static/knowledge-graph/")
//                .setCachePeriod(3600);
//
//        // 处理favicon.ico请求 - 重定向到前端资源
//        registry.addResourceHandler("/favicon.ico")
//                .addResourceLocations("classpath:/static/knowledge-graph/")
//                .setCachePeriod(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new NamespaceInterceptor())
                /* Spring MVC 匹配时已去掉 server.servlet.context-path（上下文路径），勿再写 /agent-hub 前缀 */
                .addPathPatterns("/frontendapi/**")
                .addPathPatterns("/internal/knowledgegraph/**")
                .excludePathPatterns("/frontendapi/knowledgegraph/namespace/**")
                .order(1); // 设置拦截器顺序为第一个，确保最先执行
    }


    /**
     * 定义自定义的线程池执行器（核心Bean）
     * 替代默认的SimpleAsyncTaskExecutor
     */
    @Bean(name = "asyncTaskExecutor")
    public Executor asyncTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 核心线程数（默认活跃的线程数）
        executor.setCorePoolSize(10);
        // 最大线程数（线程池能创建的最大线程数）
        executor.setMaxPoolSize(50);
        // 队列容量（核心线程满了之后，任务先进入队列等待）
        executor.setQueueCapacity(100);
        // 线程空闲超时时间（超过核心线程数的线程，空闲多久后销毁）
        executor.setKeepAliveSeconds(60);
        // 线程名称前缀（便于日志排查问题）
        executor.setThreadNamePrefix("async-task-");
        // 拒绝策略（队列满+最大线程数满时的处理方式）
        // CallerRunsPolicy：由提交任务的线程自己执行，避免任务丢失
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 初始化线程池
        executor.initialize();

        return executor;
    }
}

