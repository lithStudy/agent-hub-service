<template>
  <div class="node-editor">
    <div class="editor-header">
      <h3>编辑类：{{ localData.label }}</h3>
      <!-- <div class="header-actions">
        <button @click="handleSave" class="save-btn" :disabled="saving">
          {{ saving ? '保存中...' : '💾 保存到数据库' }}
        </button>
        <button @click="$emit('close')" class="close-btn">✕</button>
      </div> -->
    </div>
    
    <div class="editor-content">
      <!-- 类名 -->
      <!-- <div class="form-group">
        <input disabled ref="classNameInput" v-model="localData.label" @input="emitUpdate" />
      </div> -->

      <!-- Meta 部分 -->
      <div class="section collapsible-section">
        <div class="section-header" @click="toggleMetaCollapse">
          <h4>Meta（类的元数据）</h4>
          <div class="header-right">
            <div class="color-picker-wrapper">
              <input 
                type="color" 
                v-model="localData.classData.meta.color" 
                @input="emitUpdate"
                @click.stop
                class="color-input"
              />
              <!-- <span class="color-value">{{ localData.classData.meta.color || '#0074D9' }}</span> -->
            </div>
            <span class="collapse-icon" :class="{ 'collapsed': isMetaCollapsed }">▼</span>
          </div>
        </div>
        <div class="section-content" :class="{ 'collapsed': isMetaCollapsed }">
        
        <div class="form-group">
          <label>Description</label>
          <textarea v-model="localData.classData.meta.description" @input="emitUpdate" rows="2"></textarea>
        </div>

        <div class="form-group">
          <label>Special Prompt</label>
          <textarea v-model="localData.classData.meta.specialPrompt" @input="emitUpdate" rows="1"></textarea>
        </div>

        <!-- 自定义 Meta 字段 -->
        <div class="custom-fields">
          <h5>自定义 Meta 字段</h5>
          <div v-for="(value, key) in customMetaFields" :key="key" class="custom-field">
            <div class="field-header">
              <input v-model="customMetaFields[key].name" @blur="renameMetaField(key, customMetaFields[key].name)" placeholder="字段名" />
              <select v-model="customMetaFields[key].type" @change="changeMetaFieldType(key)">
                <option value="string">字符串</option>
                <option value="number">数值</option>
                <option value="boolean">布尔型</option>
              </select>
              
              <button @click="deleteMetaField(key)" class="delete-btn">删除</button>
            </div>
            <div class="field-value">
              <input v-if="customMetaFields[key].type === 'string'" 
                     v-model="localData.classData.meta[key]" 
                     @input="emitUpdate" 
                     type="text" />
              <input v-else-if="customMetaFields[key].type === 'number'" 
                     v-model.number="localData.classData.meta[key]" 
                     @input="emitUpdate" 
                     type="number" />
              <input v-else 
                     v-model="localData.classData.meta[key]" 
                     @change="emitUpdate" 
                     type="checkbox" />
            </div>
          </div>
          <button @click="addMetaField" class="add-btn">+ 添加 Meta 字段</button>
        </div>
        </div>
      </div>

      <!-- Prop 部分 -->
      <div class="section collapsible-section">
        <div class="section-header" @click="togglePropCollapse">
          <h4>Prop（实例属性定义）</h4>
          <span class="collapse-icon" :class="{ 'collapsed': isPropCollapsed }">▼</span>
        </div>
        <div class="section-content" :class="{ 'collapsed': isPropCollapsed }">
          <div v-for="(value, key) in localData.classData.prop" :key="key" class="form-group">
            <div class="prop-field">
              <label>{{ key }}</label>
              <textarea v-model="localData.classData.prop[key]" @input="emitUpdate" rows="1"></textarea>
              <button v-if="key !== 'name' && key !== 'description'" 
                      @click="deletePropField(key)" 
                      class="delete-btn-small">×</button>
            </div>
          </div>

          <button @click="addPropField" class="add-btn">+ 添加 Prop 字段</button>
        </div>
      </div>

      <!-- 实例列表 -->
      <div class="section instances-section collapsible-section">
        <div class="section-header" @click="toggleInstancesCollapse">
          <h4>实例-{{ instances.length }}</h4>
          <div class="header-right">
            <div class="header-buttons">
              <button @click.stop="loadInstances" class="refresh-btn" :disabled="loadingInstances">
                {{ loadingInstances ? '加载中...' : '🔄 刷新' }}
              </button>
              <button @click.stop="showNodeBatchReviewDialog" class="batch-review-btn" :disabled="loadingInstances">
                📝 编辑
              </button>
            </div>
            <span class="collapse-icon" :class="{ 'collapsed': isInstancesCollapsed }">▼</span>
          </div>
        </div>
        <div class="section-content" :class="{ 'collapsed': isInstancesCollapsed }">
        
        <div v-if="loadingInstances" class="loading-message">
          正在从后端加载实例数据...
        </div>
        
        <div v-else-if="instances.length === 0" class="empty-message">
          暂无实例数据
        </div>
        
          <div v-else class="instances-list">
            <div v-for="(instance, index) in instances" :key="index" 
                 class="instance-item" 
                 :class="{ 
                   'pending-review': instance.reviewStatus === ReviewStatus.PENDING,
                   'review-approved': instance.reviewStatus === ReviewStatus.APPROVED,
                   'review-rejected': instance.reviewStatus === ReviewStatus.REJECTED
                 }"
                 @mouseenter="handleInstanceMouseEnter(instance, $event)"
                 @mouseleave="handleInstanceMouseLeave"
                 @mousemove="handleInstanceMouseMove($event)">
              <div class="instance-content">
                <div class="instance-name">{{ instance.name }}</div>
                <div v-if="instance.description" class="instance-description">
                  {{ instance.description }}
                </div>
                <!-- 审核信息 -->
                <div v-if="instance.reviewer || instance.reviewComment" class="review-info">
                  <span v-if="instance.reviewer" class="review-reviewer">审核人: {{ instance.reviewer }}</span>
                  <span v-if="instance.reviewComment" class="review-comment">审核意见: {{ instance.reviewComment }}</span>
                </div>
              </div>
              <div class="instance-actions">
                <button @click.stop="handleDeleteInstance(instance)" 
                        class="delete-instance-btn" 
                        title="删除实例">
                  🗑️
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 数据来源 Tooltip -->
    <div v-if="showDataSourceTooltip" 
         class="data-source-tooltip" 
         :style="{ left: tooltipPosition.x + 'px', top: tooltipPosition.y + 'px' }">
      <div class="tooltip-header">
        <strong>数据来源</strong>
      </div>
      <div class="tooltip-content">
        <div v-if="tooltipDataSource.sourceName" class="tooltip-item">
          <span class="tooltip-label">名称:</span>
          <span class="tooltip-value">{{ tooltipDataSource.sourceName }}</span>
        </div>
        <div v-if="tooltipDataSource.sourceType" class="tooltip-item">
          <span class="tooltip-label">类型:</span>
          <span class="tooltip-value">{{ tooltipDataSource.sourceType }}</span>
        </div>
        <div v-if="tooltipDataSource.overview" class="tooltip-item">
          <span class="tooltip-label">概览:</span>
          <span class="tooltip-value">{{ tooltipDataSource.overview }}</span>
        </div>
        <div v-if="tooltipDataSource.url" class="tooltip-item">
          <span class="tooltip-label">链接:</span>
          <a :href="tooltipDataSource.url" target="_blank" class="tooltip-link">{{ tooltipDataSource.url }}</a>
        </div>
      </div>
    </div>
    
    <!-- 批量更新对话框 -->
    <NodeBatchReviewDialog
      :visible="batchReviewDialogVisible"
      :className="localData.label"
      :pendingInstances="instances"
      @close="closeBatchReviewDialog"
      @success="handleBatchReviewSuccess"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { getInstancesByClass, deleteInstance, getDataSourceById } from '../api/index.js'
import NodeBatchReviewDialog from './NodeBatchReviewDialog.vue'

const props = defineProps({
  nodeData: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['update', 'close'])

const localData = ref(JSON.parse(JSON.stringify(props.nodeData)))
const classNameInput = ref(null)

// 审核状态常量
const ReviewStatus = {
  PENDING: 0,    // 待审核
  APPROVED: 1,   // 审核通过（已导入）
  REJECTED: 2    // 审核拒绝
}

// 实例相关状态
const instances = ref([])
const loadingInstances = ref(false)
const saving = ref(false)

// Tooltip 相关状态
const showDataSourceTooltip = ref(false)
const tooltipPosition = ref({ x: 0, y: 0 })
const tooltipDataSource = ref({})
const tooltipTimeout = ref(null)

// 折叠状态管理
const isMetaCollapsed = ref(true) // 默认折叠Meta区域
const isPropCollapsed = ref(true) // 默认折叠Prop区域
const isInstancesCollapsed = ref(false) // 默认展开实例列表区域

// 批量更新对话框状态
const batchReviewDialogVisible = ref(false)

// 自动保存相关
let autoSaveTimer = null
const autoSaveDelay = 1500 // 1.5秒延迟

// 提取自定义 meta 字段
const customMetaFields = computed(() => {
  const fields = {}
  const meta = localData.value.classData.meta
  const reservedKeys = ['description', 'specialPrompt', 'color']
  
  for (const key in meta) {
    if (!reservedKeys.includes(key)) {
      fields[key] = {
        name: key,
        type: typeof meta[key] === 'boolean' ? 'boolean' : 
              typeof meta[key] === 'number' ? 'number' : 'string'
      }
    }
  }
  return fields
})

// 监听节点切换
watch(() => props.nodeData.id, (newId, oldId) => {
  if (newId !== oldId) {
    localData.value = JSON.parse(JSON.stringify(props.nodeData))
    loadInstances() // 自动加载新节点的实例
  }
})

// 监听节点数据更新
watch(() => props.nodeData, (newVal) => {
  // 只有当 id 没变时才更新数据（id 变化时已经在上面的 watch 中处理了）
  if (newVal.id === localData.value.id) {
    localData.value = JSON.parse(JSON.stringify(newVal))
  }
}, { deep: true })

// 组件挂载时加载实例
onMounted(() => {
  loadInstances()
})

// 处理实例鼠标进入事件
const handleInstanceMouseEnter = async (instance, event) => {
  if (!instance.dataSourceId) {
    return
  }
  
  // 清除之前的定时器
  if (tooltipTimeout.value) {
    clearTimeout(tooltipTimeout.value)
  }
  
  // 延迟显示 tooltip，避免鼠标快速移动时频繁显示
  tooltipTimeout.value = setTimeout(async () => {
    try {
      const dataSource = await getDataSourceById(instance.dataSourceId)
      if (dataSource) {
        tooltipDataSource.value = dataSource
        // 计算 tooltip 位置（使用鼠标位置）
        tooltipPosition.value = {
          x: event.clientX,
          y: event.clientY - 10
        }
        showDataSourceTooltip.value = true
      }
    } catch (error) {
      console.error('获取数据来源详情失败:', error)
    }
  }, 300) // 300ms 延迟
}

// 处理实例鼠标移动事件（更新 tooltip 位置）
const handleInstanceMouseMove = (event) => {
  if (showDataSourceTooltip.value) {
    tooltipPosition.value = {
      x: event.clientX,
      y: event.clientY - 10
    }
  }
}

// 处理实例鼠标离开事件
const handleInstanceMouseLeave = () => {
  if (tooltipTimeout.value) {
    clearTimeout(tooltipTimeout.value)
    tooltipTimeout.value = null
  }
  showDataSourceTooltip.value = false
  tooltipDataSource.value = {}
}

// 组件卸载时清理定时器
onUnmounted(() => {
  if (autoSaveTimer) {
    clearTimeout(autoSaveTimer)
  }
})

const emitUpdate = () => {
  // 先立即更新视图
  emit('update', localData.value, false)
  
  // 清除之前的自动保存定时器
  if (autoSaveTimer) {
    clearTimeout(autoSaveTimer)
  }
  
  // 设置新的自动保存定时器
  autoSaveTimer = setTimeout(() => {
    autoSave()
  }, autoSaveDelay)
}

// 自动保存函数
const autoSave = async () => {
  if (saving.value) {
    return // 如果正在保存，跳过
  }
  
  saving.value = true
  try {
    emit('update', localData.value, true)
    console.log('类定义已自动保存')
  } catch (error) {
    console.error('自动保存失败:', error)
  } finally {
    saving.value = false
  }
}

const handleSave = async () => {
  // 清除自动保存定时器
  if (autoSaveTimer) {
    clearTimeout(autoSaveTimer)
  }
  
  saving.value = true
  try {
    // 触发保存事件，传入第二个参数为true表示需要保存到数据库
    emit('update', localData.value, true)
  } catch (error) {
    alert('保存失败: ' + error.message)
  } finally {
    saving.value = false
  }
}

const addMetaField = () => {
  const fieldName = prompt('请输入新字段名：')
  if (fieldName && !localData.value.classData.meta.hasOwnProperty(fieldName)) {
    localData.value.classData.meta[fieldName] = ''
    emitUpdate()
  }
}

const renameMetaField = (oldKey, newKey) => {
  if (oldKey !== newKey && newKey && !localData.value.classData.meta.hasOwnProperty(newKey)) {
    const value = localData.value.classData.meta[oldKey]
    delete localData.value.classData.meta[oldKey]
    localData.value.classData.meta[newKey] = value
    emitUpdate()
  }
}

const changeMetaFieldType = (key) => {
  const type = customMetaFields.value[key].type
  if (type === 'boolean') {
    localData.value.classData.meta[key] = false
  } else if (type === 'number') {
    localData.value.classData.meta[key] = 0
  } else {
    localData.value.classData.meta[key] = ''
  }
  emitUpdate()
}

const deleteMetaField = (key) => {
  delete localData.value.classData.meta[key]
  emitUpdate()
}

const addPropField = () => {
  const fieldName = prompt('请输入新属性名：')
  if (fieldName && !localData.value.classData.prop.hasOwnProperty(fieldName)) {
    localData.value.classData.prop[fieldName] = ''
    emitUpdate()
  }
}

const deletePropField = (key) => {
  delete localData.value.classData.prop[key]
  emitUpdate()
}

// 加载实例列表
const loadInstances = async () => {
  const className = localData.value.label
  if (!className) {
    return
  }
  
  loadingInstances.value = true
  try {
    const data = await getInstancesByClass(className)
    instances.value = data || []
  } catch (error) {
    console.error('加载实例失败:', error)
    instances.value = []
  } finally {
    loadingInstances.value = false
  }
}

// 格式化值显示
const formatValue = (value) => {
  if (value === null || value === undefined) {
    return ''
  }
  if (typeof value === 'object') {
    return JSON.stringify(value)
  }
  return String(value)
}

// 处理删除实例
const handleDeleteInstance = async (instance) => {
  const className = localData.value.label
  const instanceName = instance.name
  
  if (!className) {
    alert('类名不能为空')
    return
  }
  
  if (!instanceName) {
    alert('实例名称不能为空')
    return
  }
  
  // 确认删除
  const confirmDelete = confirm(
    `确定要删除实例 "${instanceName}" 吗？\n\n` +
    `删除后将同时删除该实例的所有关系实例。\n\n` +
    `此操作不可撤销！`
  )
  
  if (!confirmDelete) {
    return
  }
  
  try {
    // 调用API删除实例
    const result = await deleteInstance(className, instanceName, true)
    
    // 成功提示
    alert(`实例删除成功！\n\n删除的实例数量: ${result.deletedInstances || 1}\n删除的关系数量: ${result.deletedRelationships || 0}`)
    
    // 刷新实例列表
    await loadInstances()
  } catch (error) {
    alert(`删除实例失败：${error.message}`)
  }
}

// 折叠/展开方法
const toggleMetaCollapse = () => {
  isMetaCollapsed.value = !isMetaCollapsed.value
}

const togglePropCollapse = () => {
  isPropCollapsed.value = !isPropCollapsed.value
}

const toggleInstancesCollapse = () => {
  isInstancesCollapsed.value = !isInstancesCollapsed.value
}

// 批量更新相关方法
const showNodeBatchReviewDialog = () => {
  batchReviewDialogVisible.value = true
}

const closeBatchReviewDialog = () => {
  batchReviewDialogVisible.value = false
}

const handleBatchReviewSuccess = async () => {
  // 批量更新成功后，重新加载实例列表
  await loadInstances()
  closeBatchReviewDialog()
}
</script>

<style scoped>
.node-editor {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0; /* 确保flex子元素可以收缩 */
}

.editor-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: #3498db;
  color: white;
  min-height: 40px;
}

.editor-header h3 {
  margin: 0;
  font-size: 18px;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.save-btn {
  padding: 6px 12px;
  background: #27ae60;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
  transition: background 0.3s;
  font-weight: 500;
}

.save-btn:hover:not(:disabled) {
  background: #229954;
}

.save-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
  opacity: 0.7;
}

.close-btn {
  background: none;
  border: none;
  color: white;
  font-size: 24px;
  cursor: pointer;
  padding: 0;
  width: 30px;
  height: 30px;
}

.editor-content {
  flex: 1;
  padding: 8px;
  overflow-y: auto;
  min-height: 0; /* 确保flex子元素可以收缩 */
}

.section {
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid #eee;
}

/* 可折叠区域样式 */
.collapsible-section {
  border: 1px solid #dee2e6;
  border-radius: 6px;
  margin-bottom: 12px;
  background: #f8f9fa;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: #e9ecef;
  border-bottom: 1px solid #dee2e6;
  cursor: pointer;
  user-select: none;
  transition: background 0.2s;
}

.section-header:hover {
  background: #dee2e6;
}

.section-header h4 {
  margin: 0;
  color: #2c3e50;
  font-size: 15px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.collapse-icon {
  font-size: 12px;
  color: #6c757d;
  transition: transform 0.3s ease;
  cursor: pointer;
  padding: 4px;
  border-radius: 3px;
}

.collapse-icon:hover {
  background: rgba(0, 0, 0, 0.1);
}

.collapse-icon.collapsed {
  transform: rotate(-90deg);
}

.section-content {
  padding: 5px;
  transition: all 0.3s ease;
  overflow: hidden;
}

.section-content.collapsed {
  max-height: 0;
  padding: 0 12px;
  opacity: 0;
}

.section h4 {
  /* margin: 0 0 8px 0; */
  color: #2c3e50;
  font-size: 15px;
  font-weight: 600;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  /* margin-bottom: 8px; */
}

.section h5 {
  margin: 4px 0 6px 0;
  color: #34495e;
  font-size: 13px;
  font-weight: 500;
}

.form-group {
  margin-bottom: 8px;
}

.form-group label {
  display: block;
  margin-bottom: 4px;
  font-weight: 500;
  color: #555;
  font-size: 13px;
}

.form-group input,
.form-group textarea,
.form-group select {
  width: 100%;
  padding: 6px 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 13px;
  box-sizing: border-box;
  line-height: 1.4;
}

.form-group select {
  cursor: pointer;
  background: white;
}

.form-group select:focus {
  outline: none;
  border-color: #3498db;
}

.form-group textarea {
  resize: vertical;
  font-family: inherit;
}

.color-picker-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
}

.color-input {
  width: 50px;
  height: 32px;
  padding: 2px;
  border: 1px solid #ddd;
  border-radius: 4px;
  cursor: pointer;
}

.color-value {
  font-family: monospace;
  font-size: 14px;
  color: #555;
  font-weight: 500;
}

.custom-fields {
  margin-top: 5px;
}

.custom-field {
  margin-bottom: 8px;
  padding: 8px;
  background: #f8f9fa;
  border-radius: 4px;
}

.field-header {
  display: flex;
  gap: 6px;
  margin-bottom: 6px;
}

.field-header input {
  flex: 2;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
}

.field-header select {
  flex: 1;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
}

.field-value input[type="text"],
.field-value input[type="number"] {
  width: 100%;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
}

.field-value input[type="checkbox"] {
  width: 18px;
  height: 18px;
  cursor: pointer;
}

.prop-field {
  display: flex;
  align-items: center;
  gap: 8px;
}

.prop-field label {
  min-width: 80px;
  margin: 0;
  font-size: 12px;
}

.prop-field input,
.prop-field textarea {
  flex: 1;
}

.prop-field textarea {
  resize: vertical;
  font-family: inherit;
}

.add-btn {
  width: 100%;
  padding: 6px 8px;
  background: #27ae60;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  margin-top: 6px;
}

.add-btn:hover {
  background: #229954;
}

.delete-btn {
  padding: 3px 8px;
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 11px;
}

.delete-btn:hover {
  background: #c0392b;
}

.delete-btn-small {
  padding: 2px 6px;
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 3px;
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
}

.delete-btn-small:hover {
  background: #c0392b;
}

/* 实例列表样式 */
.instances-section {
  border-top: 2px solid #3498db;
  background: #f8f9fa;
  display: flex;
  flex-direction: column;
  min-height: 300px;
  max-height: 500px;
  height: 500px; /* 固定高度确保滚动条正常工作 */
}

.instances-section .section-header {
  background: #e8f4f8;
  border-bottom: 1px solid #3498db;
}

.instances-section .section-header:hover {
  background: #d1ecf1;
}

.instances-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  flex-shrink: 0;
  padding: 4px 0;
}

.instances-header h4 {
  margin: 0;
}

.header-buttons {
  display: flex;
  gap: 6px;
}

.generate-btn {
  padding: 4px 8px;
  background: #27ae60;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 11px;
  transition: background 0.3s;
  font-weight: 500;
}

.generate-btn:hover:not(:disabled) {
  background: #229954;
}

.generate-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

.refresh-btn {
  padding: 4px 8px;
  background: #3498db;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 11px;
  transition: background 0.3s;
}

.refresh-btn:hover:not(:disabled) {
  background: #2980b9;
}

.refresh-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

.batch-review-btn {
  padding: 4px 8px;
  background: #ff9800;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 11px;
  transition: background 0.3s;
  font-weight: 500;
}

.batch-review-btn:hover:not(:disabled) {
  background: #f57c00;
}

.batch-review-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

.loading-message, .empty-message {
  padding: 10px;
  text-align: center;
  color: #7f8c8d;
  font-style: italic;
  flex-shrink: 0;
  font-size: 12px;
}

.instances-list {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  min-height: 200px;
  max-height: 400px; /* 限制最大高度，确保滚动条出现 */
  padding-right: 4px; /* 为滚动条留出空间 */
}

/* 自定义滚动条样式 */
.instances-list::-webkit-scrollbar {
  width: 8px;
}

.instances-list::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 4px;
}

.instances-list::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 4px;
}

.instances-list::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

.instance-item {
  padding: 6px 8px;
  margin-bottom: 4px;
  background: white;
  border: 1px solid #ddd;
  border-radius: 4px;
  transition: all 0.2s;
  cursor: pointer;
  position: relative;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.instance-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  border-color: #3498db;
  transform: translateY(-1px);
}

.instance-content {
  flex: 1;
  min-width: 0;
}

.instance-actions {
  display: flex;
  align-items: center;
  margin-left: 10px;
  opacity: 0;
  transition: opacity 0.2s;
}

.instance-item:hover .instance-actions {
  opacity: 1;
}

.delete-instance-btn {
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 4px;
  padding: 4px 8px;
  cursor: pointer;
  font-size: 12px;
  transition: background 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 24px;
}

.delete-instance-btn:hover {
  background: #c0392b;
}

.instance-name {
  font-weight: 600;
  color: #2c3e50;
  font-size: 13px;
  line-height: 1.3;
}

.instance-description {
  font-size: 11px;
  color: #7f8c8d;
  margin-top: 3px;
  line-height: 1.2;
  opacity: 0;
  max-height: 0;
  overflow: hidden;
  transition: all 0.3s ease;
}

.instance-item:hover .instance-description {
  opacity: 1;
  max-height: 40px;
}

/* 审核状态样式 */
.instance-item.pending-review {
  border-left: 4px solid #f39c12;
  background: #fef9e7;
}

.instance-item.review-approved {
  border-left: 4px solid #27ae60;
  background: #eafaf1;
}

.instance-item.review-rejected {
  border-left: 4px solid #e74c3c;
  background: #fadbd8;
}

.review-info {
  margin-top: 6px;
  padding: 4px 8px;
  background: #f8f9fa;
  border-radius: 4px;
  font-size: 11px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.review-reviewer,
.review-comment {
  color: #555;
}

.review-reviewer {
  font-weight: 500;
}

/* 手动添加实例相关样式 */
.add-btn-small {
  padding: 4px 8px;
  background: #3498db;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 11px;
  transition: background 0.3s;
  font-weight: 500;
}

.add-btn-small:hover {
  background: #2980b9;
}

.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.dialog-content {
  background: white;
  border-radius: 6px;
  width: 90%;
  max-width: 400px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
}

.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  border-bottom: 1px solid #eee;
}

.dialog-header h3 {
  margin: 0;
  font-size: 14px;
  color: #2c3e50;
}

.dialog-header .close-btn {
  background: none;
  border: none;
  font-size: 20px;
  cursor: pointer;
  color: #7f8c8d;
  padding: 0;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.dialog-header .close-btn:hover {
  color: #2c3e50;
}

.dialog-body {
  padding: 12px;
}

.dialog-body .form-group {
  margin-bottom: 10px;
}

.dialog-body .form-group:last-child {
  margin-bottom: 0;
}

.dialog-body .required {
  color: #e74c3c;
  font-weight: bold;
}

.dialog-body .hint {
  display: block;
  margin-top: 3px;
  font-size: 11px;
  color: #7f8c8d;
  font-style: italic;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 6px;
  padding: 8px 12px;
  border-top: 1px solid #eee;
}

.cancel-btn {
  padding: 5px 12px;
  background: #95a5a6;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
}

.cancel-btn:hover:not(:disabled) {
  background: #7f8c8d;
}

.cancel-btn:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.confirm-btn {
  padding: 5px 12px;
  background: #27ae60;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
}

.confirm-btn:hover:not(:disabled) {
  background: #229954;
}

.confirm-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

/* 响应式设计：在小屏幕上调整样式 */
@media (max-width: 1200px) {
  .editor-content {
    padding: 6px;
  }
  
  .section {
    margin-bottom: 12px;
    padding-bottom: 8px;
  }
  
  .form-group {
    margin-bottom: 8px;
  }
}

@media (max-width: 768px) {
  .editor-content {
    padding: 6px;
  }
  
  .section {
    margin-bottom: 10px;
    padding-bottom: 6px;
  }
  
  .form-group {
    margin-bottom: 6px;
  }
  
  .instances-section {
    min-height: 250px;
    max-height: 400px;
  }
  
  .instances-list {
    min-height: 150px; /* 在小屏幕上减少最小高度 */
  }
  
  .dialog-content {
    width: 95%;
  }
}

/* 数据来源 Tooltip 样式 */
.data-source-tooltip {
  position: fixed;
  z-index: 10000;
  background: white;
  border: 1px solid #ddd;
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  padding: 12px;
  min-width: 250px;
  max-width: 400px;
  transform: translate(-50%, -100%);
  margin-top: -8px;
  pointer-events: none;
  white-space: normal;
  word-wrap: break-word;
}

.tooltip-header {
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px solid #eee;
  font-size: 14px;
  color: #2c3e50;
}

.tooltip-content {
  font-size: 12px;
}

.tooltip-item {
  margin-bottom: 6px;
  line-height: 1.5;
}

.tooltip-item:last-child {
  margin-bottom: 0;
}

.tooltip-label {
  font-weight: 500;
  color: #555;
  margin-right: 6px;
}

.tooltip-value {
  color: #777;
  word-break: break-word;
}

.tooltip-link {
  color: #3498db;
  text-decoration: none;
}

.tooltip-link:hover {
  text-decoration: underline;
}
</style>
