package com.mufeng.agenthub.infrastructure.starter.batchtask.service;

import com.mufeng.agenthub.infrastructure.starter.batchtask.enums.TaskStatus;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 批量任务状态服务
 * 用于跟踪批量任务的执行状态
 *
 * @author System
 * @since 2025-01-27
 */
@Slf4j
public class BatchTaskStatusService {

    /**
     * 批量任务状态映射
     * key: batchIdentifier
     * value: 任务状态信息
     */
    private final Map<String, BatchTaskInfo> batchTaskMap = new ConcurrentHashMap<>();

    /**
     * 创建批量任务
     *
     * @param batchIdentifier 批量标识
     * @param totalTasks 总任务数
     * @return 任务信息
     */
    public BatchTaskInfo createBatchTask(String batchIdentifier, int totalTasks) {
        BatchTaskInfo taskInfo = new BatchTaskInfo(batchIdentifier, totalTasks);
        taskInfo.setStatus(TaskStatus.RUNNING);
        batchTaskMap.put(batchIdentifier, taskInfo);
        
        log.info("创建批量任务，标识: {}, 总任务数: {}", batchIdentifier, totalTasks);
        return taskInfo;
    }

    /**
     * 更新任务完成状态
     *
     * @param batchIdentifier 批量标识
     * @param success 是否成功
     */
    public void updateTaskCompletion(String batchIdentifier, boolean success) {
        BatchTaskInfo taskInfo = batchTaskMap.get(batchIdentifier);
        if (taskInfo == null) {
            log.warn("未找到批量任务，标识: {}", batchIdentifier);
            return;
        }

        if (success) {
            taskInfo.incrementCompleted();
        } else {
            taskInfo.incrementFailed();
        }

        // 检查是否所有任务都已完成
        if (taskInfo.isAllCompleted()) {
            taskInfo.setStatus(TaskStatus.COMPLETED);
            taskInfo.setEndTime(System.currentTimeMillis());
            
            long duration = taskInfo.getEndTime() - taskInfo.getStartTime();
            log.info("批量任务完成，标识: {}, 总任务数: {}, 成功: {}, 失败: {}, 耗时: {}ms", 
                    batchIdentifier, taskInfo.getTotalTasks(), 
                    taskInfo.getCompletedTasks(), taskInfo.getFailedTasks(), duration);
        }
    }

    /**
     * 获取批量任务状态
     *
     * @param batchIdentifier 批量标识
     * @return 任务信息
     */
    public BatchTaskInfo getBatchTaskStatus(String batchIdentifier) {
        BatchTaskInfo taskInfo = batchTaskMap.get(batchIdentifier);
        if (taskInfo != null) {
            taskInfo.updateLastAccessTime();
        }
        return taskInfo;
    }

    /**
     * 移除批量任务
     *
     * @param batchIdentifier 批量标识
     */
    public void removeBatchTask(String batchIdentifier) {
        batchTaskMap.remove(batchIdentifier);
        log.info("移除批量任务，标识: {}", batchIdentifier);
    }

    /**
     * 获取当前任务数量
     *
     * @return 任务数量
     */
    public int getTaskCount() {
        return batchTaskMap.size();
    }

    /**
     * 获取过期的任务列表
     *
     * @param ttlSeconds TTL时间(秒)
     * @return 过期任务列表
     */
    public List<BatchTaskInfo> getExpiredTasks(long ttlSeconds) {
        List<BatchTaskInfo> expiredTasks = new ArrayList<>();
        for (BatchTaskInfo taskInfo : batchTaskMap.values()) {
            if (taskInfo.isExpired(ttlSeconds)) {
                expiredTasks.add(taskInfo);
            }
        }
        return expiredTasks;
    }

    /**
     * 清理过期任务
     *
     * @param ttlSeconds TTL时间(秒)
     * @return 清理的任务数量
     */
    public int cleanupExpiredTasks(long ttlSeconds) {
        List<BatchTaskInfo> expiredTasks = getExpiredTasks(ttlSeconds);
        int cleanedCount = 0;
        
        for (BatchTaskInfo taskInfo : expiredTasks) {
            batchTaskMap.remove(taskInfo.getBatchIdentifier());
            cleanedCount++;
        }
        
        if (cleanedCount > 0) {
            log.info("清理过期任务完成，清理数量: {}", cleanedCount);
        }
        
        return cleanedCount;
    }

    /**
     * 清理最早的任务（当任务数超过最大值时）
     *
     * @param maxTaskSize 最大任务数
     * @return 清理的任务数量
     */
    public int cleanupOldestTasks(int maxTaskSize) {
        if (batchTaskMap.size() <= maxTaskSize) {
            return 0;
        }
        
        // 按最后访问时间排序，删除最早的已完成任务
        List<BatchTaskInfo> sortedTasks = new ArrayList<>(batchTaskMap.values());
        sortedTasks.sort((t1, t2) -> Long.compare(t1.getLastAccessTime(), t2.getLastAccessTime()));
        
        int toRemove = batchTaskMap.size() - maxTaskSize;
        int removedCount = 0;
        
        for (BatchTaskInfo taskInfo : sortedTasks) {
            if (removedCount >= toRemove) {
                break;
            }
            
            if (taskInfo.getStatus() == TaskStatus.COMPLETED || taskInfo.getStatus() == TaskStatus.FAILED) {
                batchTaskMap.remove(taskInfo.getBatchIdentifier());
                removedCount++;
            }
        }
        
        if (removedCount > 0) {
            log.info("清理最早任务完成，清理数量: {}", removedCount);
        }
        
        return removedCount;
    }
}
