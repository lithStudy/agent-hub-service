# 智能查询技术方案

本文档专门说明 **知识图谱智能查询** 的端到端技术实现：从自然语言输入，到图谱节点匹配，再到多跳路径检索与 RAG 上下文组装。阅读本文无需翻代码，但文末附有核心类索引便于对照。

> 界面操作见 [使用指南 - 智能查询](usage-guide.md#8-智能查询)；设计动机见 [本体设计理论 - 查询反向约束](ontology-design-theory.md#4-查询策略如何反向约束本体)。**查询所依赖的节点/边如何写入图谱**，见 **[数据插入技术方案](data-insertion.md)**。

![智能查询界面](img/图谱智能查询.png)

---

## 1. 要解决什么问题

用户输入的是自然语言，图谱里存的是**已审核的离散节点**。智能查询必须完成两件事：

| 阶段 | 问题 | 输出 |
|------|------|------|
| **实体对齐** | 「我 62 岁、BMI 22.1、有糖尿病」如何对应到图谱里的 `老年`、`bmi正常`、`2型糖尿病`？ | `Map<实体名, 类名>` |
| **路径检索** | 从这些起点出发，沿哪些关系能走到「运动/食材/禁忌」等答案类节点？ | 带权重的多跳路径列表 |

与 LightRAG 等「关键词 → 向量找实体 → 一跳扩展」不同，本方案强调：

- **Schema 约束下的受控提取**（不是自由抽取实体类型）
- **值类型（scope）与实体类型分流处理**
- **预设终点类型的有向多跳遍历**（而非无限制全图扩散）

---

## 2. 总体架构

```mermaid
flowchart TB
    subgraph Input
        Q[用户 queryText]
        P[KnowledgeGraphQueryParam<br/>策略编号 / 跳数 / 权重等]
    end

    subgraph Phase1["阶段一：实体提取 Pipeline"]
        CTX[EntityExtractionContext]
        P1[策略链按 order 串联]
        MAP["extractedEntities<br/>实体名 → 类名"]
    end

    subgraph Phase2["阶段二：路径检索"]
        CY[Cypher 多跳 MATCH]
        PR[PathResult 列表]
        AGG[aggregatedReasonText<br/>推理依据聚合]
    end

    Q --> CTX
    P --> Phase1
    P --> Phase2
    CTX --> P1 --> MAP
    MAP --> CY --> PR --> AGG
```

**入口类**：`KnowledgeGraphSmartQueryService.executeSmartQueryWithWeight`  
**API**：`POST /frontendapi/knowledgegraph/query/paths`  
**编排器**：`EntityExtractionPipeline`

---

## 3. 阶段一：实体提取 Pipeline

### 3.1 责任链（Chain of Responsibility）模式

所有策略实现统一接口 `EntityExtractionStrategy`：

| 方法 | 含义 |
|------|------|
| `supports()` | 策略枚举标识 |
| `getOrder()` | 执行顺序，**数字越小越先执行** |
| `execute(context)` | 读写 `context.extractedEntities` |

`EntityExtractionPipeline` 在启动时注入全部策略并排序，根据用户选择的 **策略编号** 过滤后依次执行；**单个策略失败不中断**后续策略。

**共享上下文** `EntityExtractionContext`：

| 字段 | 用途 |
|------|------|
| `queryText` | 原始查询或 JSON 文本 |
| `extractedEntities` | `实体名 → 类名`，策略间累加/替换 |
| `schemaLoader` | 读取类定义、判断 `scope` |
| `startNodeTypes` | 可选，限制 LLM 粗提时可见的类列表 |
| `metadata` | 策略间扩展信息（如相似度中间结果） |

### 3.2 策略注册顺序（代码中的 order）

| Order | 策略类 | 枚举 |
|------:|--------|------|
| 50 | `JsonDirectExtractionStrategy` | `JSON_DIRECT_EXTRACTION` |
| 100 | `LLMRoughExtractionStrategy` | `LLM_ROUGH` |
| 200 | `ScopedLLMRefinementStrategy` | `LLM_SCOPED_REFINEMENT` |
| 300 | `TextSimilarityStrategy` | `TEXT_SIMILARITY` |
| 400 | `VectorSimilarityStrategy` | `VECTOR_SIMILARITY` |

### 3.3 前端可选的四种策略组合

用户在前端「高级设置 → 相似度匹配策略」中选择 `entityExtractionStrategyNum`（1–4），后端 `getStrategyCollect` 映射为：

| 编号 | 名称 | 包含策略 | 典型场景 |
|------|------|----------|----------|
| **1** | 文本匹配 | `LLM_ROUGH` → `LLM_SCOPED_REFINEMENT` → `TEXT_SIMILARITY` | 响应快、字面相近实体多 |
| **2** | 向量匹配 | `LLM_ROUGH` → `LLM_SCOPED_REFINEMENT` → `VECTOR_SIMILARITY` | 同义改写多（如「血压高」→「高血压」） |
| **3** | 组合匹配 | 上述 + **同时** `TEXT_SIMILARITY` 与 `VECTOR_SIMILARITY` | 召回最全，耗时与 Token 最高 |
| **4** | JSON 直接匹配 | `JSON_DIRECT_EXTRACTION` → `TEXT_SIMILARITY` | API/结构化输入，跳过 LLM 粗提 |

```java
// KnowledgeGraphSmartQueryService.getStrategyCollect
// 1: LLM_ROUGH, LLM_SCOPED_REFINEMENT, TEXT_SIMILARITY
// 2: LLM_ROUGH, LLM_SCOPED_REFINEMENT, VECTOR_SIMILARITY
// 3: LLM_ROUGH, LLM_SCOPED_REFINEMENT, TEXT_SIMILARITY, VECTOR_SIMILARITY
// 4: JSON_DIRECT_EXTRACTION, TEXT_SIMILARITY
```

### 3.4 核心分流：`scope` 标记

类定义 JSON 中 `meta.scope: true` 表示 **值类型（Value Type）**（如年龄、BMI、血糖档位），其余为 **实体类型（Entity Type）**（如疾病名、药物名）。

| 类型 | 用户说法示例 | 图谱节点示例 | 由谁精对齐 |
|------|--------------|--------------|------------|
| scope=true | `62`、`22.1`、`6.6` | `老年`、`bmi正常` | `LLM_SCOPED_REFINEMENT` |
| scope=false | `糖尿病`、`高血压` | `2型糖尿病` | `TEXT_SIMILARITY` 或 `VECTOR_SIMILARITY` |

**设计原因**：值类型需要读节点 **description 中的区间** 才能映射；实体类型更适合字面或语义相似度。

---

## 4. 五种策略详解

### 4.1 LLM_ROUGH — 大模型粗提取

| 项 | 说明 |
|----|------|
| **目的** | 理解自然语言，把提及内容映射到 Schema **类名** |
| **模型** | `qWenMaxClient`（通义 qwen-max） |
| **Prompt** | `agent/.../prompt/hmschemegraph/实体提取提示词.md` |
| **输入** | 用户 query + 全部（或 `startNodeTypes` 过滤后）类定义 |
| **输出** | `[{ "entityName", "className" }]` → 写入 `extractedEntities` |
| **校验** | `classExists(className)`，非法类丢弃 |

**Prompt 要点**：

- 标注 `[值类型]` / `[实体类型]`，值类型只保留用户原始数值文本  
- 逗号分隔的多个实体拆成多条（如「花生,小麦」→ 三个实体）  
- 实体类型尽量贴近图谱命名，但允许略粗（后续策略纠正）

**示例**：

```
输入："我62岁，BMI 22.1，血糖6.6，有糖尿病"
粗提结果：
  "62"     → 年龄
  "22.1"   → BMI
  "6.6"    → 餐后2小时血糖（或血糖类，取决于 Schema）
  "糖尿病" → 疾病
```

**局限**：此时 `entityName` **还不是** Neo4j 中真实节点名；scope 类尤其需要下一阶段。

---

### 4.2 LLM_SCOPED_REFINEMENT — 范围精化（Scoped LLM）

| 项 | 说明 |
|----|------|
| **目的** | 仅处理 `scope=true` 的粗提结果，映射到**候选列表中的真实节点** |
| **Prompt** | `实体精确匹配提示词.md` |
| **候选来源** | `KnowledgeGraphRepository.findNodeCandidatesWithDescByClass`（含 name + description） |
| **输出** | `[{ "actualNodeName", "className", "mentionedText", "matchReason" }]` |

**执行逻辑**：

1. 从 `extractedEntities` 筛出 scope 类条目  
2. 按类分组，拉取该类下全部候选节点及描述  
3. LLM 在候选中做**受约束选择**（禁止编造列表外节点）  
4. **删除**粗提时的原始 key（如 `"62"`），**写入** `actualNodeName`（如 `"老年"`）

**示例**：

```
粗提：「62」→ 年龄
候选：青年(18-39)、中年(40-59)、老年(≥60)
精化：「老年」→ 年龄
```

**与 LightRAG 的区别**：LightRAG 用向量把「糖尿病」对齐到图谱实体；本策略对**数值型**显式用描述区间推理，避免 Embedding 把「偏低」「正常」混在一起。

---

### 4.3 TEXT_SIMILARITY — 文本相似度匹配

| 项 | 说明 |
|----|------|
| **目的** | 处理 `scope=false` 的实体，将用户文本对齐到类内已有节点 |
| **算法** | `TextSimilarityUtils.calculateTextSimilarity`（Jaro-Winkler 距离，Jaro-Winkler Distance） |
| **阈值** | `SIMILARITY_THRESHOLD = 0.6` |
| **Top-K** | 每实体最多 `MAX_SIMILAR_NODES = 3` |

**相似度计算规则**（按优先级）：

1. 忽略大小写与空格后**完全相等** → `1.0`  
2. **包含关系**（substring）→ `0.8 + 0.2 * (短长比)`  
3. 否则 → **Jaro-Winkler**，前缀一致有 Winkler 加成  

**流程**：

1. 遍历当前 `extractedEntities` 中 **非 scope** 条目  
2. 查询该类全部节点名  
3. 计算相似度，保留 ≥ 0.6 的节点，按分数降序取前 3  
4. 将 `matchedNode → className` 放入 `extractedEntities`  
5. 若无匹配，**保留**原始 `entityText`  

**示例**：

```
输入实体文本："糖尿病"
候选：2型糖尿病(0.85)、1型糖尿病(0.75)、妊娠糖尿病(0.65)
结果：可能写入多个超过阈值的节点
```

**特点**：速度快、无 Embedding 成本；对「同义但字面差大」弱于向量。

**实现注意**：匹配成功时会把图谱节点 **追加** 进 Map，**不会自动删除**粗提时的原始 key。因此结果集中可能同时存在 `"糖尿病"` 与 `"2型糖尿病"`，路径阶段会对每个 key 各查一遍（可能带来重复路径，属当前实现行为）。

---

### 4.4 VECTOR_SIMILARITY — 向量相似度匹配

| 项 | 说明 |
|----|------|
| **目的** | 非 scope 实体的语义级对齐 |
| **向量生成** | `EmbeddingHelper.generateNodeEmbedding(className, entityText, "")`（DashScope Embedding） |
| **检索** | Neo4j **Vector Index**（向量索引） |
| **索引名** | `{namespace}_{className小写}_vector_idx` |
| **阈值** | `VECTOR_SIMILARITY_THRESHOLD = 0.85` |
| **Top-K** | 先取 `top_k = 6`，过滤后再 `limit 3` |

**Cypher 形态**：

```cypher
CALL db.index.vector.queryNodes('{index}', $top_k, $query_vector)
YIELD node, score
WHERE score >= $similarity_threshold
RETURN node.name AS nodeName, score AS similarity
ORDER BY score DESC
```

**示例**：

```
输入："血压高"
向量近邻：高血压(0.92)、血压正常(0.15) → 命中「高血压」
```

**依赖**：实例入库时需已写入 `embedding` 属性并建好向量索引（见实例生成流程）。

**与文本策略相同**：匹配后追加节点，可能保留原始粗提 key。

---

### 4.5 JSON_DIRECT_EXTRACTION — JSON 直接提取

| 项 | 说明 |
|----|------|
| **目的** | 跳过 LLM 粗提，服务 API 集成或已结构化的患者信息 |
| **Order** | 50（在 LLM 粗提之前执行） |
| **输入格式** | JSON 对象：`{ "类名": "实体1、实体2" }` 或英文/中文逗号分隔 |
| **校验** | 类名必须 `classExists` |

**示例 queryText**：

```json
{
  "疾病": "高血压,2型糖尿病",
  "BMI": "bmi超重"
}
```

解析为：

```
高血压     → 疾病
2型糖尿病  → 疾病
bmi超重    → BMI
```

**策略 4** 组合下仅执行：`JSON_DIRECT_EXTRACTION` + `TEXT_SIMILARITY`（无 LLM、无 scope 精化）。若 JSON 中含 scope 类且值为原始数字，**不会**自动做区间映射，需调用方直接传图谱节点名。

---

## 5. 阶段二：路径检索

实体 Map 确定后，`KnowledgeGraphSmartQueryService` 进入图遍历。

### 5.1 遍历模型

对每个 `(实体名, 类名)`：

- 作为 **起点**：`(start:类 {name: 实体名})`  
- 对每个 **终点类型**（默认或 `endNodeTypes`）执行变长路径查询  

**默认终点类型**：

```
运动方式、运动类型、运动强度、运动注意事项、食材
```

可通过 `KnowledgeGraphQueryParam.endNodeTypes` 覆盖。

### 5.2 Cypher 与权重

```cypher
MATCH path = (start:`{startClass}` {name: $startEntityName})-[*1..{maxHops}]->(end:`{endClass}`)
WITH path, relationships(path) AS pathRels, ...
     reduce(w = 1.0, r IN pathRels |
       w * COALESCE(toFloat(r.weight),
                    toFloat(r.medical_reliability) * toFloat(r.prevalence),
                    0.5)) AS pathWeight
WHERE pathWeight >= $minWeight
RETURN ... ORDER BY pathWeight DESC LIMIT 10
```

| 参数 | 含义 |
|------|------|
| `maxPathLength` | 路径**节点数**上限；Cypher 跳数 = `maxPathLength - 1`，默认最多 4 跳 |
| `minWeight` | 路径权重积的下限，过滤弱证据链 |
| `maxPaths` | 全局返回路径条数上限（合并排序后截断） |

**路径权重**：各边 `weight` 的**连乘**；若边上无 `weight`，降级为 `medical_reliability * prevalence`，再缺省 `0.5`。

### 5.3 结果结构 `PathResult`

| 字段 | 用途 |
|------|------|
| `nodes` / `relationships` | 图可视化与列表视图 |
| `pathText` | RAG 用紧凑路径：`A --[关系]--> B (权重:0.85)` |
| `reasonText` | 带 `reason` 属性的推理说明 |
| `weightScore` | 排序依据 |

### 5.4 推理依据聚合

`generateAggregatedReasonText` 将所有路径拆成 **去重三元组** `起点 -[关系]-> 终点`，再按起点分组、合并同关系下的多个终点，得到界面「推理依据」栏文本。

示例形态：

```
bmi超重 -[表征风险]-> 高血脂、冠心病 | bmi正常 -[表征风险]-> 高尿酸
```

---

## 6. 请求参数一览

`KnowledgeGraphQueryParam`（POST body）：

| 参数 | 默认 | 说明 |
|------|------|------|
| `queryText` | 必填 | 自然语言或 JSON（策略 4） |
| `entityExtractionStrategyNum` | `1` | 策略组合 1–4 |
| `maxPathLength` | `5` | 最大路径节点数 |
| `maxPaths` | `20` | 返回路径条数上限 |
| `minWeight` | `0.0` | 路径权重过滤 |
| `startNodeTypes` | 空 | 限制粗提可见类；前端常填 `疾病,症状,药物,过敏情况` |
| `endNodeTypes` | 空则用默认五类 | 答案侧节点类型 |

前端默认（`KnowledgeQuery.vue`）：`maxPaths=60`、`minWeight=0.3`、策略 `1`。

---

## 7. 端到端示例

**用户问题**：`bmi高的人可能有什么疾病风险`

| 步骤 | 行为 |
|------|------|
| LLM 粗提 | `bmi高` → BMI（可能还有其它误提，取决于模型） |
| Scoped 精化 | 若 `bmi高` 标为 scope：在 `bmi偏高/bmi超重/...` 中选节点；否则进入文本/向量 |
| 文本/向量 | 将 `bmi高` 对齐到 `bmi超重`、`bmi正常` 等 |
| 路径查询 | 从各 BMI 节点沿 `表征风险` 等到 `疾病` 类（若终点含疾病）或默认终点 |
| 展示 | 实体标签 + 推理依据 + 子图 |

（与截图一致：展示多个 BMI 档位到高血脂、冠心病等的路径。）

---

## 8. 与常见图谱 RAG 方案对比

| 维度 | LightRAG 本地搜索 | 本智能查询 |
|------|-------------------|------------|
| 关键词来源 | LLM 抽低/高级关键词 | Schema 约束的实体 + 类 |
| 实体对齐 | 实体向量库 | scope：LLM+描述；非 scope：文本/向量 |
| 图扩展 | 一跳邻居，按度/权重 | 变长路径到**指定终点类型** |
| 可控性 | 依赖抽取质量 | 强依赖本体与实例建设 |
| 成本 | 至少 1 次 LLM + 向量 | 通常 2 次 LLM（粗提+精化）+ 可选向量 |

---

## 9. 调优与排错

| 现象 | 可能原因 | 建议 |
|------|----------|------|
| 实体为空 | LLM 失败或 JSON 解析失败 | 查日志 `LLM粗提取失败`；检查 API Key |
| 数值未映射到档位 | 类未标 `scope` 或候选节点无 description | 补全 Schema 与实例描述 |
| 疾病名匹配错 | 阈值过低/过高 | 文本 0.6、向量 0.85 可按类调整代码常量 |
| 路径为空 | 起点在图中不存在或跳数不够 | 确认实例已审核入库；增大 `maxPathLength` |
| 路径太多太杂 | 粗提 key 与匹配 key 重复查询 | 合并策略结果或提高 `minWeight` |
| 向量无结果 | 索引未建或 namespace 不一致 | 检查 `IndexManagementService` 与命名空间 |

---

## 10. 核心代码索引

| 职责 | 路径 |
|------|------|
| 查询编排 | `biz/.../KnowledgeGraphSmartQueryService.java` |
| Pipeline | `biz/.../EntityExtractionPipeline.java` |
| 策略接口 | `biz/.../EntityExtractionStrategy.java` |
| LLM 粗提 | `biz/.../impl/LLMRoughExtractionStrategy.java` |
| Scoped 精化 | `biz/.../impl/ScopedLLMRefinementStrategy.java` |
| 文本相似度 | `biz/.../impl/TextSimilarityStrategy.java` |
| 向量相似度 | `biz/.../impl/VectorSimilarityStrategy.java` |
| JSON 提取 | `biz/.../impl/JsonDirectExtractionStrategy.java` |
| 文本算法 | `infrastructure/.../TextSimilarityUtils.java` |
| API Facade | `web/.../KnowledgeGraphQueryFacadeImpl.java` |
| 前端 | `web/src/main/frontend/src/components/KnowledgeQuery.vue` |
| Prompt | `agent/src/main/resources/prompt/hmschemegraph/实体*.md` |

---

## 11. 小结

智能查询 = **Schema 感知的实体 Pipeline** + **终点约束的多跳加权图遍历**。

- **LLM** 负责「听懂人话」和「数值进档位」  
- **文本/向量** 负责「实体名对齐图谱」  
- **Cypher** 负责「沿业务关系找答案」  

策略编号 1–4 是在延迟、成本与召回之间的预设组合；理解每一种策略的输入输出与 `scope` 分流，是调优查询效果的关键。
