# 向量数据库操作 Starter

本模块提供了通用的向量数据库操作接口，支持多种向量数据库后端。当前实现基于Neo4j的向量存储和相似度搜索功能。

## 功能特性

- **通用抽象层**: 不依赖特定数据库概念的向量操作接口
- **向量集合管理**: 自动创建和管理向量集合
- **向量存储**: 支持单个和批量向量数据存储
- **相似度搜索**: 基于余弦相似度的向量搜索
- **元数据支持**: 支持向量关联的元数据存储和查询
- **自动去重**: 在存储时自动检测相似向量避免重复
- **配置化**: 支持灵活的配置选项

## 核心组件

### VectorDbOps
向量数据库操作的核心接口，提供通用的向量操作功能：
- `createCollection()`: 创建向量集合
- `storeVector()`: 存储向量数据
- `similaritySearch()`: 向量相似度搜索
- `batchStoreVectors()`: 批量存储向量数据
- `searchByMetadata()`: 基于元数据搜索向量

### VectorIndexManager
向量集合管理器，负责：
- 自动创建预定义集合
- 管理集合生命周期
- 提供集合查询接口

### Neo4jVectorDbOpsImpl
基于Neo4j的向量数据库操作实现，将通用向量操作映射到Neo4j的节点和向量索引。

## 配置说明

在 `application.properties` 中添加以下配置：

```properties
# 向量数据库配置
agenthub.vectordb.enabled=true
agenthub.vectordb.type=neo4j
agenthub.vectordb.default-dimension=128
agenthub.vectordb.default-similarity=cosine
agenthub.vectordb.default-vector-property=embedding
agenthub.vectordb.default-similarity-threshold=0.9
agenthub.vectordb.batch-size=100
agenthub.vectordb.index.auto-create=true
agenthub.vectordb.index.name-prefix=vector_idx_
agenthub.vectordb.index.validate-on-startup=true
```

## 数据模型

### VectorData
通用向量数据模型：
```java
public class VectorData {
    private String id;              // 向量唯一标识
    private double[] vector;        // 向量数据
    private Map<String, Object> metadata; // 元数据
}
```

### VectorSearchResult
向量搜索结果：
```java
public class VectorSearchResult {
    private String id;              // 向量ID
    private double score;           // 相似度分数
    private Map<String, Object> metadata; // 元数据
    private double[] vector;        // 向量数据（可选）
}
```

## 使用示例

### 基本向量操作

```java
@Autowired
private VectorDbOps vectorDbOps;

@Autowired
private VectorIndexManager vectorIndexManager;

// 创建向量集合
vectorDbOps.createCollection("疾病", 128, "cosine");

// 存储向量数据
Map<String, Object> metadata = new HashMap<>();
metadata.put("name", "糖尿病");
metadata.put("description", "代谢性疾病");
double[] vector = embeddingService.textToVector("糖尿病");
String vectorId = vectorDbOps.storeVector("疾病", "diabetes_001", vector, metadata);

// 相似度搜索
double[] queryVector = embeddingService.textToVector("高血糖");
List<VectorSearchResult> results = vectorDbOps.similaritySearch("疾病", queryVector, 10, 0.8);

// 批量存储向量
List<VectorData> vectors = Arrays.asList(
    new VectorData("diabetes_type1", vector1, metadata1),
    new VectorData("diabetes_type2", vector2, metadata2)
);
int stored = vectorDbOps.batchStoreVectors("疾病", vectors);

// 基于元数据搜索
Map<String, Object> filter = Map.of("category", "慢性病");
List<VectorData> filtered = vectorDbOps.searchByMetadata("疾病", filter, 20);
```

### 在Neo4jHelper中的集成

Neo4jHelper已经集成了向量数据库功能：

```java
// 导入实例时自动进行向量相似度检查
List<InstanceData> instances = Arrays.asList(
    new InstanceData("疾病", "二型糖尿病"),
    new InstanceData("疾病", "糖尿病")  // 会被检测为相似并跳过
);

int imported = neo4jHelper.importInstances(instances);
```

## 集合管理

向量数据库starter本身不包含任何业务相关的预定义集合。业务层需要根据实际需求创建和管理向量集合。

### 业务层集合管理示例

```java
// 在业务配置类中创建所需的向量集合
@Component
public class BusinessVectorConfig implements CommandLineRunner {
    
    @Autowired
    private VectorIndexManager vectorIndexManager;
    
    public static final String BUSINESS_COLLECTION = "business_entities";
    
    @Override
    public void run(String... args) throws Exception {
        // 创建业务所需的向量集合
        vectorIndexManager.createCollectionIfNotExists(BUSINESS_COLLECTION);
    }
}
```

## 扩展性设计

### 支持多种向量数据库

接口设计为通用抽象层，可以轻松扩展支持其他向量数据库：

```java
// 可以实现支持其他向量数据库
public class WeaviateVectorDbOpsImpl implements VectorDbOps { ... }
public class PineconeVectorDbOpsImpl implements VectorDbOps { ... }
public class ChromaVectorDbOpsImpl implements VectorDbOps { ... }
```

### 自定义集合

```java
// 创建自定义向量集合
vectorIndexManager.createCustomCollection("自定义疾病", 256, "dot");
```

## Neo4j 向量索引要求

使用此功能需要Neo4j 5.0+版本，并确保：
1. Neo4j实例支持向量索引功能
2. 有足够的内存用于向量计算
3. 正确配置向量索引参数

## 性能优化建议

1. **批量操作**: 使用 `batchStoreVectors()` 进行批量插入
2. **合适的维度**: 根据实际需求选择向量维度，过高会影响性能
3. **相似度阈值**: 合理设置相似度阈值，避免过度匹配
4. **集合管理**: 定期检查和维护向量集合
5. **元数据索引**: 为常用的元数据字段创建数据库索引

## 故障排除

### 常见问题

1. **集合创建失败**
   - 检查Neo4j版本是否支持向量索引
   - 确认连接权限和配置正确

2. **相似度搜索返回空结果**
   - 检查集合是否存在
   - 确认向量维度匹配
   - 验证相似度阈值设置
   - 确保集合中有数据

3. **向量存储失败**
   - 检查向量ID是否唯一
   - 验证向量维度与集合配置一致
   - 确认元数据格式正确

4. **性能问题**
   - 考虑降低向量维度
   - 调整批量操作大小
   - 检查Neo4j内存配置
   - 为常用元数据字段创建索引

### 调试模式

启用调试日志：
```properties
logging.level.com.mufeng.agenthub.infrastructure.starter.vectordb=DEBUG
```
