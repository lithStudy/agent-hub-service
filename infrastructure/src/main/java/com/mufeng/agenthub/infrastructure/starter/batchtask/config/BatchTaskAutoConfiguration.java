package com.mufeng.agenthub.infrastructure.starter.batchtask.config;

import com.mufeng.agenthub.infrastructure.starter.batchtask.scheduler.BatchTaskCleanupScheduler;
import com.mufeng.agenthub.infrastructure.starter.batchtask.service.BatchTaskStatusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 批量任务自动配置
 *
 * @author System
 * @since 2025-01-27
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(BatchTaskProperties.class)
@ConditionalOnProperty(prefix = "agenthub.batchtask", name = "enabled", matchIfMissing = true)
@EnableScheduling
public class BatchTaskAutoConfiguration {

    /**
     * 创建批量任务状态服务
     */
    @Bean
    public BatchTaskStatusService batchTaskStatusService() {
        log.info("初始化批量任务状态服务");
        return new BatchTaskStatusService();
    }

    /**
     * 创建批量任务清理调度器
     */
    @Bean
    @ConditionalOnProperty(prefix = "agenthub.batchtask.cleanup", name = "enabled", havingValue = "true", matchIfMissing = true)
    public BatchTaskCleanupScheduler batchTaskCleanupScheduler(BatchTaskStatusService batchTaskStatusService,
                                                               BatchTaskProperties properties) {
        log.info("初始化批量任务清理调度器");
        return new BatchTaskCleanupScheduler(batchTaskStatusService, properties);
    }

    /**
     * 创建批量任务执行线程池
     */
    @Bean("batchTaskExecutor")
    public Executor batchTaskExecutor(BatchTaskProperties properties) {
        BatchTaskProperties.ThreadPool threadPoolConfig = properties.getThreadPool();
        
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                threadPoolConfig.getCorePoolSize(),
                threadPoolConfig.getMaxPoolSize(),
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(threadPoolConfig.getQueueCapacity()),
                r -> {
                    Thread thread = new Thread(r, "batch-task-" + System.currentTimeMillis());
                    thread.setDaemon(false);
                    return thread;
                }
        );
        
        // 允许核心线程超时
        executor.allowCoreThreadTimeOut(true);
        
        log.info("初始化批量任务线程池 - 核心线程数: {}, 最大线程数: {}, 队列容量: {}", 
                threadPoolConfig.getCorePoolSize(), 
                threadPoolConfig.getMaxPoolSize(), 
                threadPoolConfig.getQueueCapacity());
        
        return executor;
    }
}
