<template>
  <div class="namespace-selector-overlay">
    <div class="namespace-selector-modal">
      <div class="modal-header">
        <h2>🧠 选择命名空间</h2>
        <p class="modal-subtitle">请选择或创建一个命名空间来开始使用知识图谱管理系统</p>
      </div>
      
      <div class="modal-content">
        <!-- 加载状态 -->
        <div v-if="isLoading" class="loading-state">
          <div class="spinner"></div>
          <p>加载命名空间列表中...</p>
        </div>
        
        <!-- 错误提示 -->
        <div v-if="errorMessage" class="error-state">
          <p>⚠️ {{ errorMessage }}</p>
          <button @click="loadNamespaces" class="btn btn-primary">重试</button>
        </div>
        
        <!-- 正常显示 -->
        <div v-if="!isLoading && !errorMessage">
          <!-- 现有命名空间列表 -->
          <div v-if="namespaces.length > 0" class="namespace-list">
            <h3>现有命名空间</h3>
            <div class="namespace-items">
              <div 
                v-for="ns in namespaces" 
                :key="ns.id"
                @click="selectNamespace(ns)"
                :class="{ selected: selectedNamespace?.id === ns.id }"
                class="namespace-item"
              >
                <div class="namespace-name">{{ ns.namespaceName }}</div>
                <div class="namespace-description">{{ ns.description || '暂无描述' }}</div>
              </div>
            </div>
          </div>
          
          <div class="divider">或</div>
          
          <!-- 创建新命名空间 -->
          <div class="create-namespace">
            <h3>创建新命名空间</h3>
            <input 
              v-model="newNamespaceName"
              type="text"
              placeholder="输入命名空间名称"
              class="input-field"
              @keyup.enter="createNewNamespace"
            />
            <textarea 
              v-model="newNamespaceDescription"
              placeholder="输入命名空间描述（可选）"
              class="textarea-field"
            ></textarea>
            <button 
              @click="createNewNamespace"
              :disabled="!newNamespaceName.trim() || isCreating"
              class="btn btn-success"
            >
              {{ isCreating ? '创建中...' : '创建命名空间' }}
            </button>
          </div>
        </div>
      </div>
      
      <div class="modal-footer">
        <button 
          @click="confirmSelection"
          :disabled="!selectedNamespace"
          class="btn btn-primary btn-lg"
        >
          确认选择
        </button>
        <p v-if="selectedNamespace" class="selected-info">
          已选择: <strong>{{ selectedNamespace.namespaceName }}</strong>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import * as namespaceApi from '../api/namespace.js'
import { useNamespaceStore } from '../stores/index.js'

const namespaceStore = useNamespaceStore()

const namespaces = ref([])
const selectedNamespace = ref(null)
const newNamespaceName = ref('')
const newNamespaceDescription = ref('')
const isLoading = ref(false)
const isCreating = ref(false)
const errorMessage = ref('')

const emit = defineEmits(['selected'])

onMounted(async () => {
  await loadNamespaces()
})

async function loadNamespaces() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const list = await namespaceApi.getNamespaceList()
    namespaces.value = list
    if (list.length > 0) {
      selectedNamespace.value = list[0]
    }
  } catch (error) {
    errorMessage.value = error.message || '加载命名空间列表失败'
    console.error('加载命名空间失败:', error)
  } finally {
    isLoading.value = false
  }
}

function selectNamespace(namespace) {
  selectedNamespace.value = namespace
}

async function createNewNamespace() {
  if (!newNamespaceName.value.trim()) {
    alert('请输入命名空间名称')
    return
  }
  
  isCreating.value = true
  try {
    const newNs = await namespaceApi.createNamespace(
      newNamespaceName.value.trim(),
      newNamespaceDescription.value.trim()
    )
    namespaces.value.push(newNs)
    selectedNamespace.value = newNs
    newNamespaceName.value = ''
    newNamespaceDescription.value = ''
  } catch (error) {
    alert('创建命名空间失败: ' + (error.message || '未知错误'))
    console.error('创建命名空间失败:', error)
  } finally {
    isCreating.value = false
  }
}

function confirmSelection() {
  if (!selectedNamespace.value) {
    alert('请先选择一个命名空间')
    return
  }
  
  // 更新全局状态
  namespaceStore.setCurrentNamespace(selectedNamespace.value.namespaceName)
  
  // 发送事件给父组件
  emit('selected', selectedNamespace.value)
}
</script>

<style scoped>
.namespace-selector-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 9999;
}

.namespace-selector-modal {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  overflow-y: auto;
}

.modal-header {
  padding: 30px 30px 20px;
  border-bottom: 1px solid #eee;
  text-align: center;
}

.modal-header h2 {
  margin: 0 0 10px 0;
  font-size: 24px;
  color: #333;
}

.modal-subtitle {
  margin: 0;
  color: #666;
  font-size: 14px;
  line-height: 1.5;
}

.modal-content {
  padding: 30px;
  min-height: 300px;
}

.loading-state,
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  text-align: center;
}

.spinner {
  border: 4px solid #f3f3f3;
  border-top: 4px solid #667eea;
  border-radius: 50%;
  width: 40px;
  height: 40px;
  animation: spin 1s linear infinite;
  margin-bottom: 20px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.error-state p {
  color: #d32f2f;
  margin-bottom: 20px;
}

.namespace-list,
.create-namespace {
  margin-bottom: 30px;
}

.namespace-list h3,
.create-namespace h3 {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin-bottom: 15px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.namespace-items {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 20px;
}

.namespace-item {
  padding: 15px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.namespace-item:hover {
  border-color: #667eea;
  background-color: #f5f5f5;
}

.namespace-item.selected {
  border-color: #667eea;
  background-color: #f0f4ff;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.namespace-name {
  font-weight: 600;
  color: #333;
  margin-bottom: 5px;
}

.namespace-description {
  font-size: 12px;
  color: #999;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.divider {
  text-align: center;
  color: #ccc;
  margin: 25px 0;
  font-size: 14px;
  font-weight: 500;
}

.input-field,
.textarea-field {
  width: 100%;
  padding: 12px;
  margin-bottom: 12px;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  font-size: 14px;
  font-family: inherit;
}

.input-field:focus,
.textarea-field:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.textarea-field {
  resize: vertical;
  min-height: 80px;
}

.modal-footer {
  padding: 20px 30px;
  border-top: 1px solid #eee;
  background-color: #f9f9f9;
  text-align: center;
}

.selected-info {
  margin-top: 15px;
  color: #667eea;
  font-size: 14px;
}

.btn {
  padding: 12px 24px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-primary {
  background-color: #667eea;
  color: white;
}

.btn-primary:hover:not(:disabled) {
  background-color: #5568d3;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.btn-success {
  background-color: #4caf50;
  color: white;
}

.btn-success:hover:not(:disabled) {
  background-color: #45a049;
}

.btn-lg {
  width: 100%;
  padding: 14px;
  font-size: 16px;
  font-weight: 600;
}
</style>
