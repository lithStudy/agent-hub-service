package com.mufeng.agenthub.infrastructure.starter.batchtask.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 批量任务配置属性
 *
 * @author System
 * @since 2025-01-27
 */
@ConfigurationProperties(prefix = "agenthub.batchtask")
public class BatchTaskProperties {
    
    /**
     * 是否启用批量任务管理
     */
    private boolean enabled = true;
    
    /**
     * 清理配置
     */
    private Cleanup cleanup = new Cleanup();
    
    /**
     * 线程池配置
     */
    private ThreadPool threadPool = new ThreadPool();
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public Cleanup getCleanup() {
        return cleanup;
    }
    
    public void setCleanup(Cleanup cleanup) {
        this.cleanup = cleanup;
    }
    
    public ThreadPool getThreadPool() {
        return threadPool;
    }
    
    public void setThreadPool(ThreadPool threadPool) {
        this.threadPool = threadPool;
    }
    
    /**
     * 清理配置
     */
    public static class Cleanup {
        /**
         * 是否启用自动清理
         */
        private boolean enabled = true;
        
        /**
         * 清理任务的 cron 表达式
         */
        private String cron = "0 0 * * * ?";
        
        /**
         * 已完成任务的保留时间(秒)
         */
        private long completedTaskTtl = 3600;
        
        /**
         * 内存中最大任务数
         */
        private int maxTaskSize = 1000;
        
        public boolean isEnabled() {
            return enabled;
        }
        
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
        
        public String getCron() {
            return cron;
        }
        
        public void setCron(String cron) {
            this.cron = cron;
        }
        
        public long getCompletedTaskTtl() {
            return completedTaskTtl;
        }
        
        public void setCompletedTaskTtl(long completedTaskTtl) {
            this.completedTaskTtl = completedTaskTtl;
        }
        
        public int getMaxTaskSize() {
            return maxTaskSize;
        }
        
        public void setMaxTaskSize(int maxTaskSize) {
            this.maxTaskSize = maxTaskSize;
        }
    }
    
    /**
     * 线程池配置
     */
    public static class ThreadPool {
        /**
         * 核心线程数
         */
        private int corePoolSize = 5;
        
        /**
         * 最大线程数
         */
        private int maxPoolSize = 10;
        
        /**
         * 队列容量
         */
        private int queueCapacity = 100;
        
        public int getCorePoolSize() {
            return corePoolSize;
        }
        
        public void setCorePoolSize(int corePoolSize) {
            this.corePoolSize = corePoolSize;
        }
        
        public int getMaxPoolSize() {
            return maxPoolSize;
        }
        
        public void setMaxPoolSize(int maxPoolSize) {
            this.maxPoolSize = maxPoolSize;
        }
        
        public int getQueueCapacity() {
            return queueCapacity;
        }
        
        public void setQueueCapacity(int queueCapacity) {
            this.queueCapacity = queueCapacity;
        }
    }
}
