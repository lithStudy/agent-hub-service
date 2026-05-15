# 数据插入技术方案

本文档说明知识图谱**实例与关系**从生成、审核到写入 Neo4j 的完整插入逻辑，并**重点标注对 [智能查询](smart-query.md) 有直接影响的处理**。操作步骤见 [使用指南 - 实例与关系生成](usage-guide.md#6-实例与关系生成)。

---

## 1. 为什么插入逻辑要与查询分开讲

[智能查询](smart-query.md) 只消费 Neo4j 中**已存在且可匹配**的节点与边；查询效果的上限，在插入阶段就已决定：

| 插入阶段产出 | 影响的查询能力 |
|--------------|----------------|
| 节点 `name` 是否规范、离散 | 文本相似度策略能否命中 |
| 节点 `description` 是否含数值区间 | [Scoped LLM 精化](smart-query.md#42-llm_scoped_refinement--范围精化scoped-llm) 能否映射「62岁→老年」 |
| 节点 `embedding` 是否与查询向量一致 | [向量相似度策略](smart-query.md#44-vector_similarity--向量相似度匹配) |
| 关系 `weight` / `reason` | [路径权重过滤与排序](smart-query.md#52-cypher-与权重) |
| 类 `meta.scope` 标记 | 粗提后走精化还是走相似度 |
| 去重是否彻底 | 重复起点导致路径冗余、噪声 |

因此：**插入不是「把数据塞进库」**，而是为查询 Pipeline 准备「可对齐、可遍历、可排序」的 A-Box（实例层）。

---

## 2. 双层存储架构

```mermaid
flowchart LR
    subgraph Staging["暂存层 SQLite"]
        IGR[instance_generation_record]
        RGR[relationship_generation_record]
    end

    subgraph Graph["图库 Neo4j"]
        N[节点: name / description / embedding]
        R[关系: weight / reason / ...]
        VI[VECTOR INDEX per class]
    end

    LLM[大模型生成] --> Staging
    Staging -->|审核通过 import| Graph
    Graph --> SQ[智能查询 Pipeline]
```

| 层级 | 存储 | 状态 | 查询是否可见 |
|------|------|------|--------------|
| 生成记录表 | SQLite | 待审核 / 已拒绝 / 已通过未导入 | **否** |
| 图数据库 | Neo4j | 审核通过并 import 后 | **是** |

核心服务：`KgEnhancementService`（生成）、`GenerationRecordHelper`（暂存）、`Neo4jHelper`（入库）、`IndexManagementService`（向量索引）。

---

## 3. 端到端插入流程

```
Schema 类/关系定义（T-Box）
        ↓
┌───────────────────────────────────────┐
│ ① 生成实例（可选 incremental）         │
│    → 向量去重 → 写入 generation_record  │
└───────────────────────────────────────┘
        ↓ 人工/AI 审核
┌───────────────────────────────────────┐
│ ② importInstances → Neo4j 节点 + embedding │
│    → 自动创建 VECTOR INDEX（向量索引）    │
└───────────────────────────────────────┘
        ↓ 依赖主体/客体已入库
┌───────────────────────────────────────┐
│ ③ 单主体×多客体 分批生成关系            │
│    → weight/reason → generation_record │
└───────────────────────────────────────┘
        ↓ 审核
┌───────────────────────────────────────┐
│ ④ importRelationships → Neo4j 边       │
└───────────────────────────────────────┘
        ↓
   智能查询 / 方案生成 使用图谱数据
```

API 与界面对应见 [使用指南 §6](usage-guide.md#6-实例与关系生成)。

---

## 4. 实例插入

### 4.1 生成：`generateInstances`

**入口**：`POST .../schema/instances/batchgenerate` → `KgEnhancementService.generateInstances`

| 参数 | 作用 | 对查询的意义 |
|------|------|--------------|
| `className` | 目标类 | 决定向量索引分区、Scoped 候选集 |
| `targetCount` | 期望条数 | 影响类内节点覆盖度 |
| `incremental` | 增量模式 | 为 true 时把 Neo4j **已有实例名**注入 Prompt，减少重复生成 |
| `autoImport` | 是否跳过审核直接入库 | 生产环境建议 false，保证质量 |

**Prompt 组装**（`实例生成提示词.md`）要点：

- 注入类 `meta.description`、邻居关系上下文（`buildNeighborContext`）— 保证实例能与 Schema 边类型衔接，避免「查得到节点但路径断档」  
- **`scope=true` 的类**：强制在 `description` 中写清**数值区间与医学标准** — 直接服务查询阶段的 [Scoped LLM 精化](smart-query.md#42-llm_scoped_refinement--范围精化scoped-llm)  
- 要求实例名**不交叉、用状态不用趋势**（如「腰围偏高」而非「腰围增高」）— 减少向量近邻误匹配（参见 [评估文档中的语义陷阱](ontology-design-theory.md#评估闭环)）

### 4.2 生成后处理：`convertToInstances`（★ 查询相关）

对每个 LLM 返回的实例依次：

```
1. 批内重名 → 跳过
2. generateNodeEmbedding(className, name, description)
3. hasSimilarInstanceWithVector → 与 Neo4j 已有节点比向量（阈值见下）
4. 通过者写入 InstanceData（含 embedding 数组）
5. saveInstances → SQLite generation_record（embedding 序列化保存）
```

**Embedding 文本构成**（`EmbeddingHelper.generateNodeEmbedding`）— 与查询侧**完全一致**：

```
{className}
{nodeName}
{description}
```

> 查询时 `VectorSimilarityStrategy` 对「用户实体文本」也调用同一方法生成向量。插入时若省略 `description` 或区间描述不准确，会导致插入与查询向量空间不一致，召回率下降。

**去重阈值**（`VectorConfig`，前缀 `agenthub.hmscheme.vector`）：

| 配置项 | 默认 | 用途 |
|--------|------|------|
| `similarityThreshold` | `0.95` | 生成/导入时判定「是否已存在相似节点」 |
| `similarityFunction` | `cosine` | 与 Neo4j Vector Index 一致 |
| `vectorProperty` | `embedding` | 节点属性名 |
| `autoCreateIndex` | `true` | 首次导入时自动建索引 |

全局 `application.properties` 中 `agenthub.vectordb.default-similarity-threshold=0.9` 用于**查询**侧；入库去重更严（0.95），避免近义重复节点污染 [向量匹配](smart-query.md#44-vector_similarity--向量相似度匹配)。

### 4.3 审核与入库

| 步骤 | 说明 |
|------|------|
| 待审核 | 记录存于 `instance_generation_record`，`review_status = PENDING` |
| AI/人工审核 | `.../instances/review`、`.../instances/single-review-by-ai` |
| 通过 | `reviewNodeInstances` → `neo4jHelper.importSingleInstance` |

**入库 `importSingleInstance` / `importInstances`**（`Neo4jHelper`）：

1. **名称归一化**：`knowledgeGraphOps.normalize(name)` — 查询 MATCH 使用同一规则  
2. **属性**：`name`、`description`、自定义 `properties`、`dataSourceId`  
3. **embedding**：优先用记录中已保存向量，否则现场 `generateNodeEmbedding`  
4. **存在性检查**：先精确 `name`，再向量相似度 ≥ 阈值 → **跳过**，不重复插入  
5. **CREATE** 节点后，首次访问触发 `ensureVectorIndexExists`  

审核通过后才进入 Neo4j，因此 [智能查询](smart-query.md) 的 `KnowledgeGraphRepository.findNodeCandidatesWithDescByClass` 读到的都是**已把关**的节点。

### 4.4 手工插入

`manualAddInstance` → LLM 补全缺失 Prop → 同样进入 **待审核记录表** → 审核通过后 `importSingleInstance`。

与批量生成共用入库路径，保证查询行为一致。

---

## 5. 关系插入

### 5.1 生成：`generateRelationshipsBatch`

**设计动机**（与系列文章「第三版 Prompt」一致）：**一个主体 × 一批客体**，避免一次 Prompt 过长、客体被截断。

```
对每个主体实例 subject：
  过滤已与该主体连过的客体（incremental + existingRelSet）
  客体列表按 maxObjectsPerSubject 分片
  每片调用 单主体关系生成提示词.md
  校验：startInstance == subject 且 endInstance ∈ 当前分片
```

| 参数 | 默认/说明 | 对查询的意义 |
|------|-----------|--------------|
| `subjectInstances` | 可选 | 只为指定疾病补边，控制路径起点 |
| `maxObjectsPerSubject` | 控制分片大小 | 保证 `reason` 质量，避免敷衍三元组 |
| `relationshipType` | 可选过滤 | 只生成某一类边（如仅「表征风险」） |
| `incremental` | 读 Neo4j 已有边去重 | 避免重复边抬高路径数量 |

**前置条件**：主体、客体实例**必须先于关系审核入库**，否则 `checkNodesExist` 失败跳过。

### 5.2 关系属性：`weight` 与 `reason`（★ 查询核心）

Prompt 要求每条边携带：

```json
"properties": {
  "weight": "0.0-1.0",
  "reason": "建立关系的医学依据"
}
```

写入 Neo4j 后，[智能查询路径阶段](smart-query.md#5-阶段二路径检索) 使用：

```cypher
reduce(w = 1.0, r IN pathRels |
  w * COALESCE(toFloat(r.weight),
               toFloat(r.medical_reliability) * toFloat(r.prevalence),
               0.5))
```

| 属性 | 插入时要求 | 查询时作用 |
|------|------------|------------|
| `weight` | 按医学可靠性+常见度综合评分；&lt;0.3 建议不建边 | `minWeight` 过滤、`ORDER BY pathWeight` 排序 |
| `reason` | 具体医学依据，禁止空泛词 | 聚合为 `reasonText` / 界面「推理依据」 |

**插入建议**：关系权重分布应拉开差距；若全部为 0.8–1.0，`minWeight` 无法有效筛噪。

### 5.3 审核与入库

与节点对称：`relationship_generation_record` → 审核通过 → `importSingleRelationshipInstance`。

入库检查：

- 起止节点 `name` 存在  
- 同类型边不存在（`relationshipExists`）  
- `props` 含 `weight`、`reason` 等  

---

## 6. 对查询有直接帮助的 Schema 配置

在 [本体设计](ontology-design-theory.md) 阶段就要为插入预留查询契约：

### 6.1 `meta.scope = true`（值类型）

```json
"BMI": {
  "meta": {
    "description": "...",
    "scope": true
  }
}
```

| 插入侧 | 查询侧 |
|--------|--------|
| 实例 `description` 必须写区间 | `ScopedLLMRefinementStrategy` 读候选 `description` 做数值映射 |
| 实例名用离散档位（`bmi超重`） | 精化后直接作为路径起点 `name` |

### 6.2 邻居上下文写入生成 Prompt

`buildNeighborContext` 把该类在 Schema 上的出边/入边类型注入实例生成 Prompt → 实例更可能落在**真实会走路径**上的类 → 减少「有节点无路径」。

### 6.3 类 Meta `description`

进入 [LLM 粗提取](smart-query.md#41-llm_rough--大模型粗提取) 的类定义列表；插入时写好类描述，有利于生成阶段与查询阶段语义一致。

---

## 7. 向量索引生命周期（★ 查询依赖）

```
节点 CREATE（带 embedding 属性）
    ↓
import 时 ensureVectorIndexExists(className)
    ↓
CREATE VECTOR INDEX ... ON n.embedding
    ↓
等待索引状态 ONLINE（最长约 60s）
    ↓
VectorSimilarityStrategy / 生成去重 可调用 db.index.vector.queryNodes
```

索引命名：`vectorDbOps.getIndexName(namespace_label)`，与查询策略中索引名规则一致。

**运维注意**：

- 删类 `deleteNode` 会 `cleanupVectorIndexes`  
- 批量导入后若查询向量无结果，先 `SHOW INDEXES` 确认 ONLINE  
- 修改 `embedding` 模型维度后需重建索引与重算节点向量  

---

## 8. 增量与去重策略总览

| 阶段 | 机制 | 阈值/规则 |
|------|------|-----------|
| 实例生成 | 批内重名 | 同名跳过 |
| 实例生成 | `hasSimilarInstanceWithVector` | hmscheme.vector `0.95` |
| 实例导入 | `checkInstanceExistsWithVector` | 同上 + 精确 name |
| 关系生成 | `existingRelSet` | `start->end` 键 |
| 关系导入 | `checkRelationshipExists` | 三元组唯一 |

LightRAG 式「增量合并」在本项目中体现为：**生成前向量查重 + 导入前二次向量查重**，避免枢纽重复节点（见 [本体设计 - 枢纽节点](ontology-design-theory.md#问题三推理路径被通用节点污染)）。

---

## 9. 知识溯源与插入质量

审核通过前可执行 [知识溯源](usage-guide.md#7-知识溯源)（联网/文件）。配置 `agenthub.provenance.reject-without-provenance=true` 时，AI 审核通过但无依据可**自动改为拒绝**，从而**阻止进入 Neo4j**。

这对查询的意义：减少无依据边进入图谱，避免 [路径权重](smart-query.md#52-cypher-与权重) 误导 RAG。

---

## 10. 插入 ↔ 查询 对照速查

| 你在插入时做什么 | 查询里哪里用到 |
|------------------|----------------|
| 为 scope 类写清区间 description | `LLM_SCOPED_REFINEMENT` 候选匹配 |
| 节点 embedding 含 class+name+desc | `VECTOR_SIMILARITY` |
| 疾病名具体（2型糖尿病） | `TEXT_SIMILARITY` + 粗提 |
| 关系写 weight / reason | 路径过滤、排序、推理依据展示 |
| 先实例后关系、审核后 import | `MATCH (start{name})-[*]->(end)` 可执行 |
| incremental 注入已有实例 | 减少重复起点、重复路径 |
| 控制 maxObjectsPerSubject | 边质量 → 权重区分度 |

---

## 11. 常见问题（插入视角）

| 现象 | 根因 | 处理 |
|------|------|------|
| 智能查询实体空 | 实例未审核入库 | 完成审核 import |
| 向量策略永远匹配不到 | 无 embedding 或索引未 ONLINE | 重导实例、检查索引 |
| 「62岁」对不上档位 | scope 类 description 无区间 | 回改实例再导入 |
| 路径权重全是 1 | 生成时 weight 未区分 | 重生成关系或手工改边属性 |
| 关系 import 跳过 | 主体/客体未入库 | 先补节点 |
| 查询重复路径多 | 插入时近义节点未去重 | 提高去重阈值或合并节点 |

---

## 12. 核心代码索引

| 职责 | 类 |
|------|-----|
| 实例/关系生成 | `KgEnhancementService` |
| 生成记录持久化 | `GenerationRecordHelper` |
| Neo4j 写入与去重 | `Neo4jHelper` |
| Embedding | `EmbeddingHelper` |
| 向量索引 | `IndexManagementService` |
| 向量检索/去重 | `VectorSearchService` |
| 审核入库编排 | `KnowledgeGraphSchemaFacadeImpl` |
| 查询消费 | `KnowledgeGraphSmartQueryService` |

---

## 13. 相关文档

- [智能查询技术方案](smart-query.md) — 插入数据的消费方  
- [本体设计理论](ontology-design-theory.md) — scope、路径、权重的设计原则  
- [使用指南](usage-guide.md) — 界面操作与 API  
- [README](../README.md) — 项目总览  

---

## 14. 一句话总结

**插入阶段为查询准备三类契约：可对齐的节点（name + description + embedding）、可排序的边（weight + reason）、可遍历的图结构（先节点后边、审核后入库）**；违背任一契约，[智能查询](smart-query.md) 的策略链再完善也无法弥补数据问题。
