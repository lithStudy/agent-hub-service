<template>
  <div class="namespace-manager-overlay" @click="closeDialog">
    <div class="namespace-manager-modal" @click.stop>
      <div class="modal-header">
        <h3>命名空间管理</h3>
        <button class="close-btn" @click="closeDialog">✕</button>
      </div>
      
      <div class="modal-content">
        <div class="toolbar">
          <button @click="openCreateDialog" class="btn btn-success">
            ➕ 新增命名空间
          </button>
        </div>

        <div class="namespace-list">
          <h4>可用命名空间</h4>
          <div class="namespace-items">
            <div 
              v-for="ns in namespaces" 
              :key="ns.id"
              :class="{ active: ns.namespaceName === currentNamespace }"
              class="namespace-item"
            >
              <div class="namespace-info">
                <div class="namespace-name">{{ ns.namespaceName }}</div>
                <div class="namespace-desc">{{ ns.description || '暂无描述' }}</div>
              </div>
              <div class="namespace-actions">
                <button 
                  v-if="ns.namespaceName !== currentNamespace"
                  @click="switchNamespace(ns)"
                  class="btn-switch"
                >
                  切换
                </button>
                <span v-else class="badge-active">当前</span>
                <button 
                  @click="openEditDialog(ns)"
                  class="btn-edit"
                >
                  编辑
                </button>
                <button 
                  v-if="ns.namespaceName !== 'default'"
                  @click="deleteNamespace(ns.id)"
                  class="btn-delete"
                >
                  删除
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
      
      <div class="modal-footer">
        <button @click="closeDialog" class="btn btn-primary">关闭</button>
      </div>

      <!-- 新增/编辑命名空间对话框 -->
      <div v-if="showFormDialog" class="form-dialog-overlay" @click="closeFormDialog">
        <div class="form-dialog" @click.stop>
          <div class="form-header">
            <h4>{{ editingNamespace ? '编辑命名空间' : '新增命名空间' }}</h4>
            <button class="close-btn" @click="closeFormDialog">✕</button>
          </div>
          
          <div class="form-body">
            <div class="form-group">
              <label>命名空间名称 <span class="required">*</span></label>
              <input 
                v-model="formData.namespaceName"
                type="text"
                placeholder="输入命名空间名称"
                class="form-input"
                :disabled="editingNamespace !== null"
              />
            </div>
            
            <div class="form-group">
              <label>描述</label>
              <textarea 
                v-model="formData.description"
                placeholder="输入命名空间描述（可选）"
                class="form-textarea"
                rows="4"
              ></textarea>
            </div>
          </div>
          
          <div class="form-footer">
            <button @click="closeFormDialog" class="btn btn-secondary">取消</button>
            <button 
              @click="saveNamespace" 
              :disabled="isSaving || !formData.namespaceName.trim()"
              class="btn btn-primary"
            >
              {{ isSaving ? '保存中...' : '保存' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import * as namespaceApi from '../api/namespace.js'
import { useNamespaceStore } from '../stores/index.js'

const namespaceStore = useNamespaceStore()

const namespaces = ref([])
const currentNamespace = computed(() => namespaceStore.currentNamespace)

// 表单对话框状态
const showFormDialog = ref(false)
const editingNamespace = ref(null)
const formData = ref({
  namespaceName: '',
  description: ''
})
const isSaving = ref(false)

const emit = defineEmits(['close', 'namespace-switched'])

onMounted(async () => {
  await loadNamespaces()
})

async function loadNamespaces() {
  try {
    const list = await namespaceApi.getNamespaceList()
    namespaces.value = list
  } catch (error) {
    console.error('加载命名空间列表失败:', error)
    alert('加载命名空间列表失败')
  }
}

function switchNamespace(namespace) {
  currentNamespace.value = namespace.namespaceName
  emit('namespace-switched', namespace)
}

async function deleteNamespace(id) {
  try {
    const validation = await namespaceApi.validateNamespaceDeletion(id)
    if (!validation.canDelete) {
      alert(`无法删除此命名空间，包含 ${validation.classCount} 个类定义和 ${validation.relationshipCount} 个关系定义`)
      return
    }
    
    if (confirm('确定要删除此命名空间吗？')) {
      await namespaceApi.deleteNamespace(id)
      await loadNamespaces()
    }
  } catch (error) {
    console.error('删除命名空间失败:', error)
    alert('删除命名空间失败: ' + error.message)
  }
}

function openCreateDialog() {
  editingNamespace.value = null
  formData.value = {
    namespaceName: '',
    description: ''
  }
  showFormDialog.value = true
}

function openEditDialog(namespace) {
  editingNamespace.value = namespace.id
  formData.value = {
    namespaceName: namespace.namespaceName,
    description: namespace.description || ''
  }
  showFormDialog.value = true
}

async function saveNamespace() {
  if (!formData.value.namespaceName.trim()) {
    alert('请输入命名空间名称')
    return
  }

  isSaving.value = true
  try {
    if (editingNamespace.value) {
      // 编辑
      await namespaceApi.updateNamespace(
        editingNamespace.value,
        formData.value.namespaceName,
        formData.value.description
      )
    } else {
      // 新增
      await namespaceApi.createNamespace(
        formData.value.namespaceName,
        formData.value.description
      )
    }
    await loadNamespaces()
    closeFormDialog()
  } catch (error) {
    console.error('保存命名空间失败:', error)
    alert('保存命名空间失败: ' + error.message)
  } finally {
    isSaving.value = false
  }
}

function closeFormDialog() {
  showFormDialog.value = false
  editingNamespace.value = null
  formData.value = {
    namespaceName: '',
    description: ''
  }
}

function closeDialog() {
  emit('close')
}
</script>

<style scoped>
.namespace-manager-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 2000;
}

.namespace-manager-modal {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  width: 90%;
  max-width: 600px;
  max-height: 70vh;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.modal-header {
  padding: 20px;
  border-bottom: 1px solid #eee;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.modal-header h3 {
  margin: 0;
  font-size: 18px;
  color: #333;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #999;
}

.modal-content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}

.toolbar {
  margin-bottom: 20px;
}

.namespace-list h4 {
  margin-top: 0;
  margin-bottom: 15px;
  font-size: 14px;
  color: #666;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.namespace-items {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}

.namespace-item {
  padding: 15px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: all 0.3s ease;
}

.namespace-item:hover {
  border-color: #667eea;
  background-color: #f9f9f9;
}

.namespace-item.active {
  border-color: #667eea;
  background-color: #f0f4ff;
}

.namespace-info {
  flex: 1;
}

.namespace-name {
  font-weight: 600;
  color: #333;
  margin-bottom: 5px;
}

.namespace-desc {
  font-size: 12px;
  color: #999;
}

.namespace-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.btn-switch,
.btn-edit,
.btn-delete {
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.btn-switch {
  background-color: #667eea;
  color: white;
}

.btn-switch:hover {
  background-color: #5568d3;
}

.btn-edit {
  background-color: #ff9800;
  color: white;
}

.btn-edit:hover {
  background-color: #e68900;
}

.btn-delete {
  background-color: #f44336;
  color: white;
}

.btn-delete:hover {
  background-color: #da190b;
}

.badge-active {
  background-color: #4caf50;
  color: white;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.modal-footer {
  padding: 15px 20px;
  border-top: 1px solid #eee;
  background-color: #f9f9f9;
  text-align: right;
}

.btn {
  padding: 8px 16px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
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
}

.btn-secondary {
  background-color: #999;
  color: white;
}

.btn-secondary:hover {
  background-color: #777;
}

.btn-success {
  background-color: #4caf50;
  color: white;
  margin-bottom: 15px;
}

.btn-success:hover {
  background-color: #45a049;
}

/* 表单对话框样式 */
.form-dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 3000;
}

.form-dialog {
  background: white;
  border-radius: 12px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  width: 90%;
  max-width: 500px;
}

.form-header {
  padding: 20px;
  border-bottom: 1px solid #eee;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.form-header h4 {
  margin: 0;
  font-size: 16px;
  color: #333;
}

.form-body {
  padding: 20px;
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.required {
  color: #f44336;
}

.form-input,
.form-textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  font-size: 14px;
  font-family: inherit;
  transition: all 0.3s ease;
}

.form-input:focus,
.form-textarea:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.form-textarea {
  resize: vertical;
}

.form-footer {
  padding: 15px 20px;
  border-top: 1px solid #eee;
  background-color: #f9f9f9;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  border-radius: 0 0 12px 12px;
}
</style>
