# 快速开始指南

## 🚀 5分钟快速启动

### 前置条件
- Java 17+
- Maven 3.6+

### 构建
```bash
cd agent-hub-service
mvn clean package -DskipTests
```

### 运行
```bash
java -jar web/target/com.mufeng.agenthub.web-*.jar
```

### 访问
- 🌐 前端: http://localhost:8090/knowledge-graph
- 📚 API Docs: http://localhost:8090/swagger-ui.html

---

## 📁 项目结构

```
agent-hub-service/
├── web/                           # Web 模块
│   ├── src/main/frontend/         # ✅ 前端项目
│   │   ├── src/
│   │   ├── package.json
│   │   └── vite.config.js
│   ├── src/main/java/            # 后端代码
│   │   └── config/WebConfig.java  # ✅ SPA 路由配置
│   └── pom.xml                    # ✅ 已更新
├── agent/                         # 智能体模块
├── biz/                          # 业务逻辑模块
├── infrastructure/               # 基础设施模块
└── IMPLEMENTATION_COMPLETE.md    # 📋 完整报告
```

---

## ✅ 验证清单

| 项目 | 状态 | 备注 |
|------|------|------|
| 前端项目复制 | ✅ | `web/src/main/frontend` |
| vite.config.js 配置 | ✅ | base: `/knowledge-graph/` |
| pom.xml 构建配置 | ✅ | frontend-maven-plugin + maven-resources-plugin |
| WebConfig.java 创建 | ✅ | SPA 路由转发 |
| API 配置 | ✅ | http://localhost:8090 |
| 路由模式修复 | ✅ | 已解决 ** 模式冲突 |

---

## 🔧 常用命令

### 清除构建缓存
```bash
mvn clean
```

### 仅构建 Web 模块
```bash
mvn clean package -DskipTests -pl web
```

### 独立开发前端
```bash
cd web/src/main/frontend
npm install
npm run dev
# 访问 http://localhost:5173
```

### 仅构建前端
```bash
cd web/src/main/frontend
npm run build
```

---

## 📖 详细文档

- **完整实现报告**: `IMPLEMENTATION_COMPLETE.md`
- **集成指南**: `FRONTEND_INTEGRATION_GUIDE.md`
- **问题排查**: `INTEGRATION_TROUBLESHOOTING.md`

---

## ⚠️ 如果遇到问题

### 问题：NoResourceFoundException - 前端资源无法加载
```
org.springframework.web.servlet.resource.NoResourceFoundException: No static resource index.html.
```
**解决方案**: 已在 WebConfig.java 中修复，使用 ResponseEntity 直接返回资源
```bash
mvn clean
mvn clean package -DskipTests
java -jar web/target/com.mufeng.agenthub.web-*.jar
```
详见: `RESOURCE_SERVING_FIX.md`

### 问题：StackOverflowError 无限递归
```
java.lang.StackOverflowError
	at org.apache.catalina.connector.Request.getSession
```
**解决方案**: 已在 WebConfig.java 中修复，使用 Controller 替代 ViewControllerRegistry
```bash
mvn clean
mvn clean package -DskipTests
java -jar web/target/com.mufeng.agenthub.web-*.jar
```
详见: `STACKOVERFLOWERROR_FIX.md`

### 问题：应用启动失败
```
❌ Invalid mapping pattern detected
```
**解决方案**: 已在 WebConfig.java 中修复，清除缓存重试
```bash
mvn clean
mvn clean package -DskipTests
```

### 问题：前端页面无法加载
**检查清单**:
1. ✅ 访问的 URL 是否为 `http://localhost:8090/knowledge-graph`
2. ✅ 检查浏览器控制台是否有错误
3. ✅ 检查构建日志中 npm build 是否成功

### 问题：API 调用失败
**检查清单**:
1. ✅ 后端是否启动（日志显示端口 8090）
2. ✅ 前端 API URL 是否为 `http://localhost:8090/api`
3. ✅ 浏览器开发者工具 Network 标签查看请求

---

## 🌐 访问地址

| 功能 | URL |
|------|-----|
| 知识图谱编辑 | http://localhost:8090/knowledge-graph |
| API 文档 | http://localhost:8090/swagger-ui.html |
| 后端服务 | http://localhost:8090 |

---

## 📝 配置修改

### 修改前端访问路径
1. `web/src/main/frontend/vite.config.js` → `base`
2. `web/src/main/java/com/mufeng/agenthub/web/config/WebConfig.java` → 路由规则
3. `web/pom.xml` → 资源复制路径

### 修改后端 API 地址
编辑 `web/src/main/frontend/src/api/index.js`:
```javascript
const API_BASE_URL = 'http://新地址'
```

### 修改 Node.js 版本
编辑 `web/pom.xml`:
```xml
<node.version>v18.16.0</node.version>
<npm.version>9.6.7</npm.version>
```

---

## 🎯 集成特性

✅ **单一 JAR 文件** - 前后端一起打包
✅ **自动构建** - Maven 自动处理前端构建
✅ **SPA 路由** - 前端路由正确转发
✅ **API 集成** - 前后端 HTTP 通信
✅ **跨域支持** - CORS 已配置

---

## 📞 支持资源

- Spring Boot: https://spring.io/projects/spring-boot
- Vue 3: https://vuejs.org/
- Vite: https://vitejs.dev/
- frontend-maven-plugin: https://github.com/eirslett/frontend-maven-plugin

---

**状态**: ✅ 生产就绪 | **版本**: 1.0.0 | **更新**: 2025-10-21
