<template>
  <div id="app">
    <!-- 命名空间选择器（首次进入或未选择时显示） -->
    <NamespaceSelector 
      v-if="!namespaceSelected"
      @selected="onNamespaceSelected"
    />
    
    <!-- 主应用（已选择命名空间后显示） -->
    <div v-else>
      <!-- 导航栏 -->
      <nav class="main-nav">
        <div class="nav-brand">
          <span class="brand-icon">🧠</span>
          <span class="brand-text">知识图谱管理系统</span>
          <span class="namespace-badge">{{ currentNamespace }}</span>
        </div>
        <div class="nav-menu">
          <button 
            @click="currentView = 'editor'" 
            :class="{ active: currentView === 'editor' }"
            class="nav-btn"
          >
            📊 图谱编辑器
          </button>
          <button 
            @click="currentView = 'query'" 
            :class="{ active: currentView === 'query' }"
            class="nav-btn"
          >
            🔍 智能查询
          </button>
          <button 
            @click="currentView = 'solution'" 
            :class="{ active: currentView === 'solution' }"
            class="nav-btn"
          >
            💡 业务验证
          </button>
          <button 
            @click="currentView = 'cypher'" 
            :class="{ active: currentView === 'cypher' }"
            class="nav-btn"
          >
            🔧 Neo4j查询
          </button>
<!--          <button -->
<!--            @click="openAgentAssistant"-->
<!--            class="nav-btn"-->
<!--          >-->
<!--            🤖 智能助手-->
<!--          </button>-->
          <button 
            @click="showNamespaceManager = true"
            class="nav-btn"
            title="管理命名空间"
          >
            ⚙️ 命名空间
          </button>
        </div>
      </nav>

      <!-- 内容区域 -->
      <div class="main-content">
        <keep-alive>
          <component :is="currentComponent" />
        </keep-alive>
      </div>
      
      <!-- 命名空间管理对话框 -->
      <NamespaceManager 
        v-if="showNamespaceManager"
        @close="showNamespaceManager = false"
        @namespace-switched="onNamespaceSwitched"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import GraphEditor from './components/GraphEditor.vue'
import KnowledgeQuery from './components/KnowledgeQuery.vue'
import SolutionGenerator from './components/SolutionGenerator.vue'
import CypherQuery from './components/CypherQuery.vue'
import NamespaceSelector from './components/NamespaceSelector.vue'
import NamespaceManager from './components/NamespaceManager.vue'
import { useNamespaceStore } from './stores/index.js'
import * as StorageUtils from './utils/StorageUtils.js'

// 当前视图
const currentView = ref('query') // 默认显示查询页面

// 命名空间选择状态
const namespaceSelected = ref(false)

// 命名空间管理器显示状态
const showNamespaceManager = ref(false)

// 使用 Pinia store
const namespaceStore = useNamespaceStore()

// 获取当前命名空间
const currentNamespace = computed(() => {
  return namespaceStore.currentNamespace
})

// 根据当前视图返回对应的组件
const currentComponent = computed(() => {
  if (currentView.value === 'editor') return GraphEditor
  if (currentView.value === 'solution') return SolutionGenerator
  if (currentView.value === 'cypher') return CypherQuery
  return KnowledgeQuery
})

function openAgentAssistant() {
  const url = `${import.meta.env.BASE_URL}assistant.html`
  window.open(url, '_blank', 'noopener,noreferrer')
}

// 应用初始化
onMounted(() => {
  initializeNamespace()
})

// 初始化命名空间
function initializeNamespace() {
  const savedNamespace = StorageUtils.getCurrentNamespace()
  if (savedNamespace) {
    // 如果已经保存了命名空间，直接使用
    namespaceStore.setCurrentNamespace(savedNamespace)
    namespaceSelected.value = true
  } else {
    // 否则显示选择器
    namespaceSelected.value = false
  }
}

// 命名空间选择完成
function onNamespaceSelected(namespace) {
  if (namespace && namespace.namespaceName) {
    namespaceStore.setCurrentNamespace(namespace.namespaceName)
    StorageUtils.setCurrentNamespace(namespace.namespaceName)
    namespaceSelected.value = true
    console.log('已选择命名空间:', namespace.namespaceName)
  }
}

// 命名空间切换
function onNamespaceSwitched(namespace) {
  if (namespace && namespace.namespaceName) {
    namespaceStore.switchNamespace(namespace.namespaceName)
    StorageUtils.setCurrentNamespace(namespace.namespaceName)
    showNamespaceManager.value = false
    console.log('已切换命名空间:', namespace.namespaceName)
    // 刷新页面以加载新命名空间的数据
    window.location.reload()
  }
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html, body {
  width: 100%;
  height: 100%;
  margin: 0;
  padding: 0;
  overflow: hidden;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, 'Microsoft YaHei', sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

#app {
  width: 100%;
  height: 100%;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* 导航栏样式 */
.main-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  z-index: 1000;
  padding: 0 20px;
}

.nav-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-icon {
  font-size: 28px;
}

.brand-text {
  font-size: 20px;
  font-weight: 600;
  color: white;
  letter-spacing: 0.5px;
}

.namespace-badge {
  background: rgba(255, 255, 255, 0.3);
  color: white;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  margin-left: 10px;
}

.nav-menu {
  display: flex;
  gap: 15px;
}

.nav-btn {
  background: rgba(255, 255, 255, 0.2);
  color: white;
  border: 2px solid transparent;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(10px);
  padding: 10px 16px;
}

.nav-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.nav-btn.active {
  background: white;
  color: #667eea;
  border-color: white;
  font-weight: 600;
}

/* 内容区域 */
.main-content {
  flex: 1;
  overflow: hidden;
  position: relative;
  min-height: 0;
  display: flex;
}

.main-content > * {
  flex: 1;
  min-height: 0;
}
</style>