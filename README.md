# Agent Hub Service — 领域知识图谱构建与 RAG 平台

知识图谱（Knowledge Graph）本体设计工程：从蓝图与本体设计，到大模型辅助填充、多策略检索、方案生成与评估迭代。本仓库是公众号【沐风牧草】系列文章《知识图谱构建》的**可运行实现**，用于在 GitHub 上展示完整思路与实践路径。

> 详细方法论与操作说明见 **[本体设计理论](docs/ontology-design-theory.md)** 与 **[使用指南](docs/usage-guide.md)**。

---

## 为什么做这个项目

慢病管理方案涉及医学、营养、社会文化等多维知识，小模型难以稳定给出个性化、可执行且安全的建议。我们通过：

1. **查询驱动**的本体（Ontology）设计 — 只收录能回答「关键问题清单」的知识  
2. **模型生成 + 人工/AI 审核 + 知识溯源** 的数据填充流水线  
3. **多策略实体匹配 + 图路径检索** 为 RAG 提供精炼上下文  
4. **方案生成与 LLM-as-Judge 评估** 形成闭环迭代  

将「静态图谱」做成可自我完善的「活」知识系统。

---

## 核心能力一览

| 模块 | 说明 |
|------|------|
| 图谱编辑器 | 可视化维护类（Class）、关系（Relationship）、Meta/Prop 定义与布局 |
| 实例/关系生成 | 按本体分批调用大模型生成，支持去重、中间文件审核后入库 |
| 知识溯源 | 联网/文件检索依据，支撑审核与可信度管理 |
| 智能查询 | 自然语言 → 实体提取（多策略）→ 多跳路径 → 图/列表可视化 |
| 业务验证 | 基于图谱上下文生成健康管理方案，并支持自动评估 |
| 命名空间 | 多业务域图谱隔离与迁移 |

界面预览见 [docs/img](docs/img/)（图谱节点、实例关系、智能查询、审核与溯源等）。

---

## 技术栈

- **后端**：Java 17、Spring Boot 3.4、Spring AI（DashScope 通义）
- **图库**：Neo4j（实例存储 + 向量索引 Vector Index）
- **Schema 元数据**：SQLite / MySQL（类与关系定义）
- **前端**：Vue 3 + Vite + Cytoscape.js

---

## 快速开始

### 环境要求

- JDK 17+、Maven 3.6+
- Neo4j 5.x（启用向量索引能力）
- 环境变量：`LLM_API_KEY`（大模型）、`KNOWLEDGE_PASSWORD`（Neo4j 密码）

### 配置与启动

```bash
# 克隆后进入项目根目录
mvn clean package -DskipTests

# 配置 web/src/main/resources/application-dev.properties 中的 Neo4j 地址
# 设置环境变量后启动
mvn spring-boot:run -pl web
```

默认访问：`http://localhost:9966/agent-hub/`（端口与 context-path 以 `application.properties` 为准）。

首次进入需在界面中**创建或选择命名空间**；内置示例 Schema 位于 `agent/src/main/resources/graphschema/`（如 `hmschemeschema_class.json`）。

### 前端开发（可选）

```bash
cd web/src/main/frontend
npm install
npm run dev
```

生产构建：`npm run build`，产物由 Maven 打入 `web/src/main/resources/static/`。

---

## 项目结构

```
agent-hub-service/
├── agent/           # Prompt 模板、默认图谱 Schema JSON
├── biz/             # 本体/实例/查询/溯源/方案评估等业务逻辑
├── infrastructure/  # Neo4j、向量库等基础设施适配
├── web/             # API、Vue 前端、Spring Boot 启动入口
├── tool/            # 工具模块（预留）
└── docs/            # 设计理论、使用指南、界面截图
    ├── ontology-design-theory.md
    ├── usage-guide.md
    └── img/
```

---

## 文档导航

| 文档 | 内容 |
|------|------|
| [docs/ontology-design-theory.md](docs/ontology-design-theory.md) | 蓝图→本体方法论、慢病场景实践、与 GraphRAG/LightRAG 等对比、设计原则 |
| [docs/smart-query.md](docs/smart-query.md) | **智能查询专题**：实体提取 Pipeline、五种策略、路径检索与调优 |
| [docs/data-insertion.md](docs/data-insertion.md) | **数据插入专题**：生成/审核/入库、向量与权重等查询前置处理 |
| [docs/usage-guide.md](docs/usage-guide.md) | 命名空间、编辑器、生成/审核/溯源、智能查询、方案验证、配置与 API 索引 |

【沐风牧草】公众号《知识图谱构建》系列文章覆盖理论到评估全生命周期，与本仓库互为补充。

---

## 许可证

企业内部使用；开源发布时请按实际许可证替换本段说明。
