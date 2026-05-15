# Agent Hub Service

## 项目简介

Agent Hub Service 是一个基于 Spring AI Alibaba 构建的智能体应用服务平台，专注于医疗健康领域的智能对话和诊断辅助功能。该服务通过图形化工作流（Graph）架构，提供了灵活的智能体编排能力，支持多种疾病类型的智能问答和诊疗建议。

## 核心特性

- **🤖 智能体编排**: 基于 Spring AI Alibaba Graph 的工作流引擎
- **🏥 医疗专业**: 专注于糖尿病、高血压等慢性病管理
- **🔄 流式输出**: 支持实时流式响应，提升用户体验
- **🔧 模块化设计**: 清晰的多模块架构，易于扩展和维护
- **📝 自定义节点**: 支持自定义业务节点和边的扩展

## 技术栈

- **框架**: Spring Boot 3.4.5
- **AI引擎**: Spring AI Alibaba 1.0.0.3
- **构建工具**: Maven
- **Java版本**: Java 17+
infrastructure
## 项目结构

```
agent-hub-service/
├── agent/          # 智能体核心模块
│   ├── graph/      # 图形化工作流实现
│   ├── node/       # 自定义节点实现
│   └── tools/      # 工具类和提示词管理
├── biz/            # 业务逻辑模块
├── infrastructure/ # 基础设施模块
├── tool/           # 工具模块
├── web/            # Web接口模块
│   └── controller/ # REST API控制器
└── pom.xml         # 主项目配置
```

## 快速开始

### 环境要求

- Java 17 或更高版本
- Maven 3.6+
- Spring Boot 3.x

### 启动应用

1. 克隆项目到本地
```bash
git clone <repository-url>
cd agent-hub-service
```

2. 编译项目
```bash
mvn clean compile
```

3. 启动应用
```bash
mvn spring-boot:run -pl web
```

4. 应用将在 `http://localhost:8090` 启动

## API 接口

### 流式查询接口
```
POST /demo/query4Stream
```
支持实时流式输出的智能对话接口

### 同步查询接口
```
POST /demo/query4Default
```
传统的同步响应接口

### 请求格式
```json
{
  "userQuery": "我血压有点高，该怎么办？"
}
```

## 智能体工作流

### 支持的疾病类型
- 糖尿病 (Diabetes)
- 高血压 (Hypertension)

### 工作流类型
- **流式工作流**: 实时输出处理结果
- **同步工作流**: 批量处理后返回结果

### 自定义节点规范

1. **命名规范**: 自定义节点必须以 `Ctm` 开头
2. **接口实现**: 节点实现 `NodeAction`，边实现 `EdgeAction`
3. **建造者模式**: 通过建造者模式传递参数
4. **静态常量**: 使用静态常量定义节点ID

## 内置节点说明

| 节点类型 | 使用场景 | 说明 |
|---------|---------|------|
| QuestionClassifierNode | 意图识别 | 通过大模型进行用户意图分析 |
| LlmNode | 大模型调用 | 直接调用大语言模型 |
| ToolNode | 工具调用 | 调用外部工具和API |
| HttpNode | HTTP请求 | 发起HTTP请求调用 |
| HumanNode | 人工干预 | 需要人工审核的场景 |
| TemplateTransformNode | 模板转换 | 替换模板中的占位符 |
| AssignerNode | 状态管理 | 动态设置全局状态 |
| AnswerNode | 格式化回答 | 格式化最终回答内容 |

## 开发指南

### 添加新疾病支持

1. 在 `resources/prompt/` 目录下添加对应的系统提示词和用户提示词
2. 创建相应的自定义节点（如需要）
3. 在工厂类中注册新的疾病类型

### 扩展自定义节点

参考 `agent/src/main/java/com/mufeng/agenthub/agent/graph/node/demo/` 目录下的示例实现。

## 配置说明

主要配置文件位于 `web/src/main/resources/application.yml`：

```yaml
server:
  port: 8090
  name: agent-hub-service
```

## 版本信息

- **当前版本**: 1.0.0-SNAPSHOT
- **Spring Boot**: 3.4.5
- **Spring AI Alibaba**: 1.0.0.3

## 贡献指南

1. Fork 项目
2. 创建功能分支
3. 提交代码变更
4. 发起 Pull Request

## 许可证

本项目采用企业内部许可证，仅供微医内部使用。