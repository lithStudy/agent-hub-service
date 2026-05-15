# 使用指南

本文档说明 **Agent Hub Service** 从环境搭建到日常运维的完整操作流程。配套截图位于 [docs/img](img/) 目录。

---

## 1. 系统架构概览

```
┌─────────────────────────────────────────────────────────────┐
│  Vue 前端（图谱编辑 / 智能查询 / 业务验证 / Cypher / 命名空间） │
└───────────────────────────┬─────────────────────────────────┘
                            │ POST /frontendapi/knowledgegraph/*
┌───────────────────────────▼─────────────────────────────────┐
│  web 模块：Controller → Facade → biz 服务                      │
├─────────────────────────────────────────────────────────────┤
│  SQLite/MySQL：Schema 元数据（类、关系定义、布局、生成记录）      │
│  Neo4j：实例节点、关系实例、向量索引（Vector Index）             │
│  DashScope：对话生成、Embedding、审核与评估                      │
└─────────────────────────────────────────────────────────────┘
```

访问根路径：`http://<host>:9966/agent-hub/`（以实际 `server.port` 与 `context-path` 为准）。

---

## 2. 环境准备

### 2.1 依赖服务

| 组件 | 用途 | 说明 |
|------|------|------|
| JDK 17+ | 运行后端 | — |
| Maven 3.6+ | 构建 | 根目录 `mvn clean package` |
| Neo4j 5.x | 图数据 + 向量 | 默认 `bolt://127.0.0.1:7687` |
| SQLite | Schema 元数据 | 开发环境默认 `./data/schema_definition.db` |

### 2.2 环境变量

| 变量 | 用途 |
|------|------|
| `LLM_API_KEY` | 阿里云 DashScope API Key（`spring.ai.dashscope.api-key`） |
| `KNOWLEDGE_PASSWORD` | Neo4j 密码 |

### 2.3 配置文件

主配置：`web/src/main/resources/application.properties`  
开发覆盖：`web/src/main/resources/application-dev.properties`

**必改项（dev）**：

```properties
agenthub.knowledgegraph.uri=bolt://127.0.0.1:7687
agenthub.knowledgegraph.username=neo4j
agenthub.knowledgegraph.password=${KNOWLEDGE_PASSWORD}
spring.ai.dashscope.api-key=${LLM_API_KEY}
```

**向量库（默认已启用）**：

```properties
agenthub.vectordb.enabled=true
agenthub.vectordb.type=neo4j
agenthub.vectordb.default-dimension=128
agenthub.vectordb.default-similarity-threshold=0.9
```

**知识溯源**：

```properties
agenthub.provenance.auto-web-search-enabled=true
agenthub.provenance.relevance-threshold=6.0
agenthub.provenance.max-auto-links=2
agenthub.provenance.reject-without-provenance=true
```

### 2.4 启动

```bash
# 项目根目录
mvn spring-boot:run -pl web
```

浏览器打开前端；**首次必须选择或创建命名空间**，否则无法进入主界面。

---

## 3. 推荐工作流

按系列文章的标准流程，在工具中的对应操作如下：

```
① 定义蓝图（文档/表格，工具外）
    ↓
② 创建命名空间 → 导入或编辑本体 Schema
    ↓
③ 批量生成类实例 → 审核 → 入库
    ↓
④ 按关系类型生成关系实例 → 审核 → 入库
    ↓
⑤ （可选）知识溯源：联网/文件验证
    ↓
⑥ 智能查询验证关键问题清单
    ↓
⑦ 业务验证：生成方案 + 评估 → 根据结果迭代本体/数据
```

---

## 4. 命名空间

**入口**：首次打开 → 命名空间选择器；运行中点击导航栏「命名空间」。

**作用**：

- 隔离不同业务域的 Schema 与 Neo4j 数据视图  
- 支持创建、重命名、删除校验、跨命名空间迁移预览与执行  

**API 前缀**：`POST /frontendapi/knowledgegraph/namespace/*`

| 路径 | 说明 |
|------|------|
| `/create` | 创建命名空间 |
| `/list` | 列表 |
| `/getById`、`/getByName` | 查询 |
| `/update` | 更新 |
| `/validate-deletion`、`/delete` | 删除校验与删除 |
| `/migration/preview`、`/migration/execute` | 迁移 |

---

## 5. 图谱编辑器

**导航**：「图谱编辑器」

![本体结构总览](img/图谱节点.png)

### 5.1 工具栏功能

| 按钮 | 功能 |
|------|------|
| 添加类节点 | 新建本体类 |
| 删除选中 | 删除类或关系（删除前校验是否存在实例） |
| 适配视图 / 智能布局 / 重置布局 / 保存布局 | 图可视化与布局持久化 |
| 清空画布 | 清空编辑区（谨慎） |
| 导出数据 / 导入数据 | Cypher 或数据交换 |
| 使用提示 | 快捷键与操作说明 |

**交互**：

- 点击节点：右侧编辑类 Meta、Prop、实例列表  
- 点击边：编辑关系类型及关系实例列表  
- 拖拽连线：创建类间关系类型  

![编辑类：Meta、Prop 与实例](img/图谱本体属性与实例.png)

![编辑关系：BMI → 疾病的表征风险实例](img/实例关系.png)

### 5.2 类（Class）维护

| 字段 | 说明 |
|------|------|
| **Meta** | 类的自然语言定义，写入 Prompt，供生成与审核理解语义 |
| **Prop** | 实例级属性 schema（如评分、来源），生成时可填入 |
| **scope** | 在 JSON 中标记为 `true` 的类参与智能查询的「范围映射」（如年龄、BMI） |

保存类：`POST .../schema/classes/save`  
查询类：`POST .../schema/classes/query`

### 5.3 关系（Relationship）维护

- 定义起点类、终点类、关系类型名、描述  
- Prop 常见：`weight`（重要度 0–1）、`reason`（建边原因）  

保存：`POST .../schema/relationships/save`  
查询：`POST .../schema/relationships/query`

### 5.4 从默认 Schema 加载

内置示例：

- `agent/src/main/resources/graphschema/hmschemeschema_class.json`  
- `agent/src/main/resources/graphschema/hmschemeschema_relationships.json`  

可在命名空间创建后通过「导入」或 Facade `reload` 类接口加载（`POST .../schema/reload`）。

---

## 6. 实例与关系生成

> **技术细节**（双层存储、向量去重、scope/description 与查询契约、关系 weight/reason 等）请参阅：**[数据插入技术方案](data-insertion.md)**。与查询的衔接见 **[智能查询技术方案](smart-query.md)**。

### 6.1 批量生成类实例

**入口**：选中类 → 实例列表「编辑」→「批量更新节点实例」对话框。

![待审核的新实例](img/新建实例审核.png)

**操作**：

1. **生成**：按当前类 Meta/Prop 调用大模型批量生成  
2. **添加**：手工新增记录  
3. 每条记录可编辑名称、描述、属性  
4. **AI 审核 / 直接通过 / 直接拒绝**  
5. **确认更新**：将审核通过项写入 Neo4j，并生成向量  

**API**：`POST /frontendapi/knowledgegraph/schema/instances/batchgenerate`

**建议**：

- 一次专注一个类，实例名要**具体可查询**（如 `bmi超重` 而非笼统 `BMI异常`）  
- 对 `scope: true` 的类，保证实例覆盖业务上所有离散档位  

### 6.2 生成关系实例

**入口**：选中关系边 → 右侧关系实例列表 → 生成。

**机制**（与文章第三版 Prompt 一致）：

- **单主体 × 多客体** 分批，避免上下文过长  
- 可指定 `subjectInstances` 仅为部分主体生成  
- 参数：`batchSize`、`maxObjectsPerSubject` 控制批大小  

**API**：`POST .../schema/relationships/generate`

生成前可将已有实例注入 Prompt，减少重复别名节点。

### 6.3 审核与批量审核

| 能力 | API 示例路径 |
|------|----------------|
| 单实例 AI 审核 | `.../instances/single-review-by-ai` |
| 实例审核提交 | `.../instances/review` |
| 关系 AI 审核 | `.../relationships/instances/single-review-by-ai` |
| 关系审核 | `.../relationships/instances/review` |

![AI 审核通过后的实例](img/ai审核实例.png)

### 6.4 手工增删改

| 操作 | API |
|------|-----|
| 手工添加节点实例 | `.../instances/manual-add` |
| 手工添加关系实例 | `.../relationships/instances/manual-add` |
| 更新实例/关系属性 | `.../instances/update-properties` 等 |
| 删除前校验 | `.../nodes/validate-deletion`、`.../relationships/validate-deletion` |
| 删除 | `.../nodes/delete`、`.../instances/delete` 等 |

### 6.5 向量相似查询（去重辅助）

`POST .../schema/vector/query-similar` — 用于发现近似重复实例，配合生成策略减少冗余。

---

## 7. 知识溯源

**入口**：实例编辑对话框 →「知识溯源」

![联网搜索依据](img/实例联网搜索依据.png)

| 方式 | 说明 |
|------|------|
| 文件上传 | 上传本地资料，检索支持当前实例的段落 |
| 联网搜索 | AI 检索权威来源，关联 URL/摘要 |

**API**：

- `POST .../schema/provenance/search-from-web`  
- `POST .../schema/provenance/search-from-file`  
- `POST .../schema/provenance/save`、`/query`、`/delete`  
- `POST .../schema/provenance/batch`  

与配置 `agenthub.provenance.reject-without-provenance` 联动：开启后，无依据的审核可自动拒绝。

---

## 8. 智能查询

**导航**：「智能查询」（默认首页）

> **技术细节**（实体提取五种策略、Pipeline 责任链、Cypher 路径权重等）请参阅专题文档：**[智能查询技术方案](smart-query.md)**。

![自然语言查询与路径可视化](img/图谱智能查询.png)

### 8.1 使用步骤

1. 输入自然语言（或结构化 JSON，视高级设置而定）  
2. 可选「高级设置」调整实体提取策略链  
3. 点击「查询」  
4. 查看：**提取的实体** → **推理依据**（三元组文本）→ **图/列表视图**  

### 8.2 背后策略（简要）

1. 按策略链提取并匹配图谱节点（LLM 粗提 → 范围精化 → 文本/向量相似度）  
2. 从匹配节点沿 Schema 允许的关系类型做多跳扩展  
3. 聚合终点类（运动、食材、禁忌等）作为 RAG 上下文  

**API**：

- 前端：`POST /frontendapi/knowledgegraph/query/paths`  
- 内部集成：`POST /internal/knowledgegraph/query/paths`（返回字符串，供其它服务调用）  

### 8.3 验证关键问题清单

将蓝图中的问题逐条输入，检查：

- 实体是否匹配到预期节点（如「高血压」而非泛化「血压高」未匹配）  
- 推理路径是否包含禁忌/推荐类关系  
- 图可视化是否出现无关枢纽节点（若有，需回头改本体或限制跳数）  

---

## 9. 业务验证（方案生成与评估）

**导航**：「业务验证」

用于端到端验证：**患者信息 → 图谱检索 → 方案生成 → LLM 评分**。

### 9.1 生成方案

填写患者健康信息（自然语言或结构化），系统检索图谱知识后调用大模型生成运动/饮食等建议。

**API**：`POST /frontendapi/knowledgegraph/solution/generate`

### 9.2 评估方案

使用 **LLM-as-Judge** 按安全性、个性化、科学性等维度打分（参见设计理论文档中的 Rubric）。

**API**：`POST .../solution/evaluate`

### 9.3 批量生成与评估

`POST .../solution/batch-generate-and-evaluate` — 适合回归测试关键问题与 A/B 对比。

### 9.4 历史记录查询

- `.../solution/generation/query`  
- `.../solution/evaluation/query`  
- `.../solution/generations/query-all`  

---

## 10. Neo4j 查询与数据管理

**导航**：「Neo4j 查询」— 直接执行 Cypher，用于调试、统计、人工修正。

**数据导入导出 API**（前缀 `/frontendapi/knowledgegraph/data`）：

| 路径 | 说明 |
|------|------|
| `/cypher/query` | 执行查询 |
| `/cypher/import` | 导入 Cypher |
| `/mysql/import` | 从 MySQL 导入（特定场景） |

**清理**：`POST .../schema/cleanup` — 按规则清理图谱数据（操作前确认命名空间）。

**统计**：`POST .../schema/stats/query`

---

## 11. 前端构建与联调

```bash
cd web/src/main/frontend
npm install
npm run dev      # 开发，需配置代理到后端
npm run build    # 生产构建到 ../resources/static/
```

技术栈：Vue 3、Pinia、Axios、Cytoscape.js。

---

## 12. API 约定

- **全部使用 POST**（项目规范）  
- 请求体使用 `*Param` 对象包装，不使用裸 Map  
- 统一前缀：`/agent-hub/frontendapi/knowledgegraph/...`（含 context-path）  
- 响应包装：`Result<T>`  

### 12.1 模块索引

| 模块 | Controller | 前缀 |
|------|------------|------|
| Schema / 实例 / 溯源 | `KgSchemaController` | `/frontendapi/knowledgegraph/schema` |
| 智能查询 | `KgQueryController` | `/frontendapi/knowledgegraph/query` |
| 命名空间 | `KgNamespaceController` | `/frontendapi/knowledgegraph/namespace` |
| 方案 | `KgSolutionController` | `/frontendapi/knowledgegraph/solution` |
| 数据导入导出 | `KgDataExportImportController` | `/frontendapi/knowledgegraph/data` |
| 数据源 | `DataSourceController` | `/frontendapi/knowledgegraph/datasource` |
| 内部查询 | `internal.KgQueryController` | `/internal/knowledgegraph/query` |

Swagger：启动后访问 SpringDoc 文档（若已启用）查看完整 Param/VO 定义。

---

## 13. 常见问题

### Q1：启动后页面空白或 404？

确认访问 URL 包含 `context-path`：`/agent-hub/`。静态资源由 `FrontendSpaController` 转发。

### Q2：生成实例一直失败？

检查 `LLM_API_KEY`、DashScope 配额与网络；查看日志中 Prompt 长度是否超限 — 可减小单批生成数量。

### Q3：Neo4j 连接失败？

确认 Bolt 地址、防火墙、`KNOWLEDGE_PASSWORD`；Neo4j 5.x 需支持向量索引。

### Q4：智能查询实体匹配不准？

1. 检查该类是否有足够离散实例  
2. 类是否标记 `scope` 并配置精化候选  
3. 调高/调低向量阈值 `agenthub.vectordb.default-similarity-threshold`  
4. 在高级设置中调整策略链组合  

### Q5：如何切换 MySQL 存 Schema？

注释 `application-dev.properties` 中 SQLite 段，启用 MySQL 配置，并执行 `biz` 模块下 `sql/init_mysql.sql`。

---

## 14. 相关文档

- [智能查询技术方案](smart-query.md) — 查询 Pipeline、策略与路径检索  
- [数据插入技术方案](data-insertion.md) — 生成、审核、入库与查询前置契约  
- [本体设计理论](ontology-design-theory.md) — 方法论、原则与迭代案例  
- [README](../README.md) — 项目概览与快速开始  
- 系列文章 01–06（Obsidian）— 理论原文与更多细节  

---

## 15. 截图索引

| 文件 | 内容 |
|------|------|
| [图谱节点.png](img/图谱节点.png) | 本体类与关系总览 |
| [图谱本体属性与实例.png](img/图谱本体属性与实例.png) | 编辑类与实例列表 |
| [实例关系.png](img/实例关系.png) | 关系类型与关系实例 |
| [新建实例审核.png](img/新建实例审核.png) | 生成实例待审核 |
| [ai审核实例.png](img/ai审核实例.png) | AI 审核通过 |
| [实例联网搜索依据.png](img/实例联网搜索依据.png) | 知识溯源 |
| [图谱智能查询.png](img/图谱智能查询.png) | 智能查询结果 |
