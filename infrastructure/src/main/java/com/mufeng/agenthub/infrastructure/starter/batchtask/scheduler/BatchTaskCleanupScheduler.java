package com.mufeng.agenthub.infrastructure.starter.batchtask.scheduler;

import com.mufeng.agenthub.infrastructure.starter.batchtask.config.BatchTaskProperties;
import com.mufeng.agenthub.infrastructure.starter.batchtask.service.BatchTaskStatusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 批量任务清理调度器
 * 定时清理过期的批量任务
 *
 * @author System
 * @since 2025-01-27
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "agenthub.batchtask.cleanup", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BatchTaskCleanupScheduler {

    private final BatchTaskStatusService batchTaskStatusService;
    private final BatchTaskProperties properties;

    public BatchTaskCleanupScheduler(BatchTaskStatusService batchTaskStatusService, 
                                   BatchTaskProperties properties) {
        this.batchTaskStatusService = batchTaskStatusService;
        this.properties = properties;
    }

    /**
     * 定时清理任务
     * 默认每小时执行一次
     */
    @Scheduled(cron = "${agenthub.batchtask.cleanup.cron:0 0 * * * ?}")
    public void cleanupTasks() {
        if (!properties.getCleanup().isEnabled()) {
            return;
        }

        log.debug("开始执行批量任务清理...");
        
        int totalCleaned = 0;
        
        // 1. 清理过期任务
        int expiredCleaned = batchTaskStatusService.cleanupExpiredTasks(
            properties.getCleanup().getCompletedTaskTtl()
        );
        totalCleaned += expiredCleaned;
        
        // 2. 清理超出最大任务数的任务
        int capacityCleaned = batchTaskStatusService.cleanupOldestTasks(
            properties.getCleanup().getMaxTaskSize()
        );
        totalCleaned += capacityCleaned;
        
        if (totalCleaned > 0) {
            log.info("批量任务清理完成，总清理数量: {}, 过期任务: {}, 容量清理: {}", 
                    totalCleaned, expiredCleaned, capacityCleaned);
        } else {
            log.debug("批量任务清理完成，无需清理的任务");
        }
    }
}
