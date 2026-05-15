# 知识图谱维护系统

基于 Vue 3 和 Cytoscape.js 的知识图谱构建与维护前端工程。

## 功能特性

### 1. 图谱可视化与编辑
- 使用圆形节点表示类（Class）cd 
- 通过拖拽方式创建类之间的关系
- 支持节点和关系的选择、移动、删除

### 2. 类（节点）维护
- **Meta（元数据）**：
  - 固定字段：`description`、`specialPrompt`
  - 支持动态添加自定义字段
  - 自定义字段支持三种类型：字符串、数值、布尔型
- **Prop（实例属性）**：
  - 默认字段：`name`、`description`
  - 支持添加自定义属性字段

### 3. 关系维护
- 一条边可以包含多种关系类型
- **固定字段**：
  - `type`：关系类型
  - `description`：关系描述
- **Prop（关系属性）**：
  - 支持为每种关系类型定义自定义属性
  - 例如：`medical_reliability`、`prevalence`、`reason` 等

### 4. 数据导入导出
- 支持导出为 JSON 格式
- 支持从 JSON 文件导入图谱数据
- 数据格式兼容 `hmschemeschema_class.json` 和 `hmschemeschema_relationships.json`

## 快速开始

### 安装依赖
```bash
npm install
```

### 启动开发服务器
```bash
npm run dev
```

### 构建
```bash
npm run build:dev
npm run build:staging
```

## 使用说明

### 基本操作
1. **添加类节点**：点击工具栏的"添加类节点"按钮
2. **创建关系**：
   - 点击"创建关系模式"按钮进入关系创建模式
   - 从源节点拖拽到目标节点即可创建关系
   - 完成后点击"退出关系模式"
3. **编辑节点/关系**：点击节点或关系边，右侧会显示编辑面板
4. **删除元素**：选中节点或关系后，点击"删除选中"按钮

### 节点编辑
- 修改类名
- 编辑 Meta 中的 description 和 specialPrompt
- 添加自定义 Meta 字段（可选择类型）
- 管理 Prop 属性定义

### 关系编辑
- 修改关系显示名称
- 添加/删除关系类型
- 为每种关系类型设置 type 和 description
- 为每种关系类型添加自定义属性

### 数据导入导出
- **导出**：点击"导出数据"按钮，下载 JSON 文件
- **导入**：点击"导入数据"按钮，选择 JSON 文件导入

## 技术栈

- **Vue 3**：最新版本的 Vue 框架
- **Cytoscape.js**：图形可视化库
- **cytoscape-edgehandles**：支持拖拽创建边的插件
- **Vite**：快速的前端构建工具

## 项目结构

```
knowledge-graph-app/
├── src/
│   ├── components/
│   │   ├── GraphEditor.vue      # 主图谱编辑器
│   │   ├── NodeEditor.vue       # 节点编辑面板
│   │   └── EdgeEditor.vue       # 关系编辑面板
│   ├── App.vue                  # 根组件
│   └── main.js                  # 入口文件
├── public/
│   └── sample-data.json         # 示例数据
└── package.json
```

## 数据格式

### 类数据格式（Classes）
```json
{
  "类名": {
    "meta": {
      "description": "类的描述",
      "specialPrompt": "特殊提示",
      "自定义字段": "值"
    },
    "prop": {
      "name": "名称",
      "description": "描述",
      "自定义属性": "属性描述"
    }
  }
}
```

### 关系数据格式（Relationships）
```json
{
  "start": "起始类名",
  "end": "目标类名",
  "rel": [
    {
      "type": "关系类型",
      "description": "关系描述",
      "prop": {
        "属性名": "属性描述"
      }
    }
  ]
}
```

## 参考

- [Cytoscape.js 官方文档](https://js.cytoscape.org/)
- [Neo4j 图谱可视化](https://neo4j.com/)
- [Edgehandles 扩展](https://github.com/cytoscape/cytoscape.js-edgehandles)