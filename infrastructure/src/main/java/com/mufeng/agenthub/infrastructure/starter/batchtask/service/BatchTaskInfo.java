package com.mufeng.agenthub.infrastructure.starter.batchtask.service;

import com.mufeng.agenthub.infrastructure.starter.batchtask.enums.TaskStatus;
import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 批量任务信息
 *
 * @author System
 * @since 2025-01-27
 */
@Getter
@Setter
public class BatchTaskInfo {
    private final String batchIdentifier;
    private final int totalTasks;
    private final AtomicInteger completedTasks = new AtomicInteger(0);
    private final AtomicInteger failedTasks = new AtomicInteger(0);
    private TaskStatus status = TaskStatus.PENDING;
    private long startTime;
    private long endTime;
    private long lastAccessTime;

    public BatchTaskInfo(String batchIdentifier, int totalTasks) {
        this.batchIdentifier = batchIdentifier;
        this.totalTasks = totalTasks;
        this.startTime = System.currentTimeMillis();
        this.lastAccessTime = this.startTime;
    }

    public int getCompletedTasks() {
        return completedTasks.get();
    }

    public int getFailedTasks() {
        return failedTasks.get();
    }

    public void incrementCompleted() {
        completedTasks.incrementAndGet();
        updateLastAccessTime();
    }

    public void incrementFailed() {
        failedTasks.incrementAndGet();
        updateLastAccessTime();
    }

    public boolean isAllCompleted() {
        return completedTasks.get() + failedTasks.get() >= totalTasks;
    }

    public double getProgress() {
        return (double) (completedTasks.get() + failedTasks.get()) / totalTasks * 100;
    }

    /**
     * 更新最后访问时间
     */
    public void updateLastAccessTime() {
        this.lastAccessTime = System.currentTimeMillis();
    }

    /**
     * 检查任务是否已过期
     *
     * @param ttlSeconds TTL时间(秒)
     * @return 是否过期
     */
    public boolean isExpired(long ttlSeconds) {
        if (status != TaskStatus.COMPLETED && status != TaskStatus.FAILED) {
            return false;
        }
        long ttlMillis = ttlSeconds * 1000;
        return (System.currentTimeMillis() - lastAccessTime) > ttlMillis;
    }
}
