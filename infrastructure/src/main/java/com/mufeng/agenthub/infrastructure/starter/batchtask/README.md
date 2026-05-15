# 批量任务状态管理 Starter

这是一个通用的批量任务状态管理 Spring Boot Starter，提供任务状态跟踪、自动清理等功能。

## 功能特性

- **任务状态跟踪**: 支持 PENDING、RUNNING、COMPLETED、FAILED 四种状态
- **批量任务管理**: 支持创建、更新、查询批量任务状态
- **自动清理**: 支持 TTL 清理和容量清理两种策略
- **线程池配置**: 可配置的异步执行线程池
- **Spring Boot 自动配置**: 开箱即用，支持条件配置

## 快速开始

### 1. 添加依赖

确保你的项目已经依赖了 `infrastructure` 模块。

### 2. 配置属性

在 `application.properties` 中添加配置：

```properties
# 启用批量任务管理
agenthub.batchtask.enabled=true

# 清理配置
agenthub.batchtask.cleanup.enabled=true
agenthub.batchtask.cleanup.cron=0 0 * * * ?
agenthub.batchtask.cleanup.completedTaskTtl=3600
agenthub.batchtask.cleanup.maxTaskSize=1000

# 线程池配置
agenthub.batchtask.threadPool.corePoolSize=5
agenthub.batchtask.threadPool.maxPoolSize=10
agenthub.batchtask.threadPool.queueCapacity=100
```

### 3. 使用示例

```java
@Service
public class MyService {
    
    @Autowired
    private BatchTaskStatusService batchTaskStatusService;
    
    @Autowired
    @Qualifier("batchTaskExecutor")
    private Executor batchTaskExecutor;
    
    public void processBatchTasks() {
        // 创建批量任务
        String batchId = "batch-" + System.currentTimeMillis();
        BatchTaskInfo taskInfo = batchTaskStatusService.createBatchTask(batchId, 10);
        
        // 异步执行任务
        CompletableFuture.runAsync(() -> {
            for (int i = 0; i < 10; i++) {
                try {
                    // 执行具体任务
                    doTask(i);
                    
                    // 更新任务完成状态
                    batchTaskStatusService.updateTaskCompletion(batchId, true);
                } catch (Exception e) {
                    // 更新任务失败状态
                    batchTaskStatusService.updateTaskCompletion(batchId, false);
                }
            }
        }, batchTaskExecutor);
        
        // 查询任务状态
        BatchTaskInfo status = batchTaskStatusService.getBatchTaskStatus(batchId);
        System.out.println("任务进度: " + status.getProgress() + "%");
    }
}
```

## 配置说明

### 基础配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `agenthub.batchtask.enabled` | `true` | 是否启用批量任务管理 |

### 清理配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `agenthub.batchtask.cleanup.enabled` | `true` | 是否启用自动清理 |
| `agenthub.batchtask.cleanup.cron` | `0 0 * * * ?` | 清理任务的 cron 表达式 |
| `agenthub.batchtask.cleanup.completedTaskTtl` | `3600` | 已完成任务的保留时间(秒) |
| `agenthub.batchtask.cleanup.maxTaskSize` | `1000` | 内存中最大任务数 |

### 线程池配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `agenthub.batchtask.threadPool.corePoolSize` | `5` | 核心线程数 |
| `agenthub.batchtask.threadPool.maxPoolSize` | `10` | 最大线程数 |
| `agenthub.batchtask.threadPool.queueCapacity` | `100` | 队列容量 |

## API 说明

### BatchTaskStatusService

- `createBatchTask(String batchIdentifier, int totalTasks)`: 创建批量任务
- `updateTaskCompletion(String batchIdentifier, boolean success)`: 更新任务完成状态
- `getBatchTaskStatus(String batchIdentifier)`: 获取任务状态
- `removeBatchTask(String batchIdentifier)`: 移除任务
- `getTaskCount()`: 获取当前任务数量
- `cleanupExpiredTasks(long ttlSeconds)`: 清理过期任务
- `cleanupOldestTasks(int maxTaskSize)`: 清理最早的任务

### BatchTaskInfo

- `getBatchIdentifier()`: 获取批量标识
- `getTotalTasks()`: 获取总任务数
- `getCompletedTasks()`: 获取已完成任务数
- `getFailedTasks()`: 获取失败任务数
- `getStatus()`: 获取任务状态
- `getProgress()`: 获取任务进度百分比
- `isAllCompleted()`: 检查是否所有任务都已完成

## 注意事项

1. 批量任务信息存储在内存中，应用重启后会丢失
2. 自动清理功能依赖 Spring 的 `@Scheduled` 注解，需要启用 `@EnableScheduling`
3. 线程池配置建议根据实际业务需求调整
4. 建议定期监控任务数量，避免内存溢出
