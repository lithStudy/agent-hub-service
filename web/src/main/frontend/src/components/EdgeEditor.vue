<template>
  <div class="edge-editor">
    <div class="editor-header">
      <h3>编辑关系</h3>
      <!-- <div class="header-actions">
        <button @click="handleSave" class="save-btn" :disabled="saving">
          {{ saving ? '保存中...' : '💾 保存到数据库' }}
        </button>
        <button @click="$emit('close')" class="close-btn">✕</button>
      </div> -->
    </div>
    
    <div class="editor-content">
      <!-- 关系基本信息 -->
      <div class="section">
        <!-- <div class="form-group"> -->
          <!-- <label>关系方向</label> -->
          <div class="relation-direction">
            <span class="node-label">{{ sourceLabel }}</span>
            <span class="arrow">→</span>
            <span class="node-label">{{ targetLabel }}</span>
          </div>
        <!-- </div> -->
        
      </div>

      <!-- 关系类型信息 -->
      <div class="section collapsible-section">
        <div class="section-header" @click="toggleClassInfoCollapse">
          <h4>关系类型信息</h4>
          <span class="collapse-icon" :class="{ 'collapsed': isClassInfoCollapsed }">▼</span>
        </div>
        <div class="section-content" :class="{ 'collapsed': isClassInfoCollapsed }">
          <!-- Type -->
          <div class="form-group">
            <label>Type（关系类型）</label>
            <input disabled ref="typeInput" v-model="relationshipType.type" @input="emitUpdate" placeholder="例如：表征风险、推荐、避免" />
          </div>

          <!-- Description -->
          <div class="form-group">
            <label>Description（描述）</label>
            <textarea v-model="relationshipType.description" @input="emitUpdate" rows="2" placeholder="描述这种关系的含义"></textarea>
          </div>

          <!-- Prop 属性 -->
          <div class="prop-section">
            <h6>Prop（关系属性）</h6>
            <div v-for="(propValue, propKey) in relationshipType.prop" :key="propKey" class="prop-field">
              <div class="prop-header">
                <input v-model="propNames[propKey]" 
                       @blur="renameProp(propKey, propNames[propKey])" 
                       placeholder="属性名" 
                       class="prop-name-input"
                       :disabled="!isPropertyDeletable(propKey)" />
                <button v-if="isPropertyDeletable(propKey)" 
                        @click="deleteProp(propKey)" 
                        class="delete-btn-small">×</button>
                <span v-else class="protected-badge" title="必需属性，不可删除">🔒</span>
              </div>
              <textarea v-model="relationshipType.prop[propKey]" @input="emitUpdate" placeholder="属性描述" class="prop-value-input" rows="1"></textarea>
            </div>
            <button @click="addProp" class="add-btn-small">+ 添加属性</button>
          </div>
        </div>
      </div>

      <!-- 关系实例列表 -->
      <div class="section instances-section collapsible-section">
        <div class="section-header" @click="toggleInstancesCollapse">
          <h4>实例-{{ relationshipInstances.length }}</h4>
          <div class="header-right">
            <div class="header-buttons">
              <button @click.stop="loadRelationshipInstances" class="refresh-btn" :disabled="loadingInstances">
                {{ loadingInstances ? '加载中...' : '🔄 刷新' }}
              </button>
              <button @click.stop="showBatchReviewDialog = true" class="batch-review-btn" :disabled="loadingInstances">
                📝 编辑
              </button>
            </div>
            <span class="collapse-icon" :class="{ 'collapsed': isInstancesCollapsed }">▼</span>
          </div>
        </div>
        <div class="section-content" :class="{ 'collapsed': isInstancesCollapsed }">
        
        <div v-if="loadingInstances" class="loading-message">
          正在从后端加载关系实例数据...
        </div>
        
        <div v-else-if="relationshipInstances.length === 0" class="empty-message">
          暂无关系实例数据
        </div>
        
          <div v-else class="instances-list">
            <div v-for="(instance, index) in relationshipInstances" :key="index" 
                 class="instance-item" 
                 :class="{ 
                   'pending-review': instance.reviewStatus === ReviewStatus.PENDING,
                   'review-approved': instance.reviewStatus === ReviewStatus.APPROVED,
                   'review-rejected': instance.reviewStatus === ReviewStatus.REJECTED
                 }"
                 @dblclick="handleEditInstanceProperties(instance)">
              <div class="instance-content">
                <div class="relation-pair">
                  <span class="start-name">{{ instance.startName }}</span>
                  <span class="relation-arrow">→</span>
                  <span class="end-name">{{ instance.endName }}</span>
                  <span v-if="instance.hasProvenance" class="provenance-indicator" title="已关联知识来源">
                    📚{{ instance.provenanceCount || '' }}
                  </span>
                </div>
                <div v-if="instance.properties && Object.keys(instance.properties).length > 0" class="instance-props">
                  <div v-for="(value, key) in instance.properties" :key="key" class="instance-prop">
                    <span class="prop-key">{{ key }}:</span>
                    <span class="prop-value">{{ formatValue(value) }}</span>
                  </div>
                </div>
                <!-- 审核信息 -->
                <div v-if="instance.reviewer || instance.reviewComment" class="review-info">
                  <span v-if="instance.reviewer" class="review-reviewer">审核人: {{ instance.reviewer }}</span>
                  <span v-if="instance.reviewComment" class="review-comment">审核意见: {{ instance.reviewComment }}</span>
                </div>
              </div>
              <div class="instance-actions">
                <!-- 审核按钮：待审核和被拒绝的记录可以审核，已通过的不允许重新审核 -->
                <button v-if="instance.reviewStatus === ReviewStatus.PENDING || instance.reviewStatus === ReviewStatus.REJECTED" 
                        @click.stop="handleReviewInstance(instance, ReviewStatus.APPROVED)" 
                        class="approve-instance-btn" 
                        :title="instance.reviewStatus === ReviewStatus.REJECTED ? '重新审核通过并导入到图谱' : '审核通过并导入到图谱'">
                  ✅ 通过
                </button>
                <button v-if="instance.reviewStatus === ReviewStatus.PENDING" 
                        @click.stop="handleReviewInstance(instance, ReviewStatus.REJECTED)" 
                        class="reject-instance-btn" 
                        title="拒绝">
                  ❌ 拒绝
                </button>
                <!-- 编辑和删除按钮：已审核通过（已导入）的记录可编辑 -->
                <button v-if="instance.reviewStatus === ReviewStatus.APPROVED"
                        @click.stop="handleEditInstanceProperties(instance)" 
                        class="edit-instance-btn" 
                        title="编辑关系实例属性">
                  ✏️
                </button>
                <button @click.stop="handleDeleteRelationshipInstance(instance)" 
                        class="delete-instance-btn" 
                        title="删除关系实例">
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
    
    <!-- 编辑关系实例属性对话框 -->
    <div v-if="showEditPropertiesDialog" class="dialog-overlay" @click.self="closeEditPropertiesDialog">
      <div class="dialog-content">
        <div class="dialog-header">
          <h3>{{ editingInstance?.reviewStatus === ReviewStatus.PENDING ? '审核关系实例' : '编辑关系实例属性' }}</h3>
          <button @click="closeEditPropertiesDialog" class="dialog-close-btn">✕</button>
        </div>
        <div class="dialog-body">
          <div class="dialog-info-row">
            <div class="dialog-info-compact">
              <span class="info-label-compact">{{ editingInstance?.startName }} -> {{ editingInstance?.endName }}</span>
            </div>
            <div class="dialog-info-compact">
              <span class="info-label-compact">关系类型：</span>
              <span class="info-value-compact">{{ relationshipType.type }}</span>
            </div>
          </div>
          
          <!-- 审核状态提示 -->
          <div v-if="editingInstance?.reviewStatus === ReviewStatus.PENDING" class="review-status-banner pending">
            <span class="status-icon">⏳</span>
            <span class="status-text">待审核</span>
          </div>
          <div v-else-if="editingInstance?.reviewStatus === ReviewStatus.REJECTED" class="review-status-banner rejected">
            <span class="status-icon">❌</span>
            <span class="status-text">已拒绝</span>
            <span v-if="editingInstance?.reviewComment" class="status-comment">（{{ editingInstance.reviewComment }}）</span>
          </div>
          
          <!-- 属性编辑区域 -->
          <div class="properties-edit-section">
            <h4>关系属性 <span v-if="editingInstance?.reviewStatus === ReviewStatus.PENDING" class="edit-hint">（可在审核时修改）</span></h4>
            <div v-for="(value, key) in editingProperties" :key="key" class="property-field">
              <div class="property-header">
                <input v-model="propertyKeys[key]" 
                       @blur="renameProperty(key, propertyKeys[key])" 
                       placeholder="属性名" 
                       class="property-name-input"
                       :disabled="!isPropertyDeletable(key)" />
                <button v-if="isPropertyDeletable(key)"
                        @click="deleteProperty(key)" 
                        class="delete-btn-small">×</button>
                <span v-else class="protected-badge" title="必需属性，不可删除">🔒</span>
              </div>
              <textarea v-model="editingProperties[key]" 
                        placeholder="属性值" 
                        class="property-value-input" 
                        rows="2"></textarea>
            </div>
            <button @click="addProperty" 
                    class="add-btn-small">+ 添加属性</button>
          </div>
          
          <!-- 审核意见输入（仅待审核时显示） -->
          <div v-if="editingInstance?.reviewStatus === ReviewStatus.PENDING" class="review-section">
            <label for="reviewComment">审核意见（可选）</label>
            <textarea 
              id="reviewComment"
              v-model="reviewComment" 
              placeholder="请输入审核意见..." 
              rows="3"
              class="review-comment-input">
            </textarea>
          </div>
          
          <div v-if="updatingProperties" class="loading-message">
            正在更新属性，请稍候...
          </div>
        </div>
        <div class="dialog-footer">
          <!-- 待审核状态显示审核按钮 -->
          <template v-if="editingInstance?.reviewStatus === ReviewStatus.PENDING">
            <button @click="closeEditPropertiesDialog" class="cancel-btn" :disabled="updatingProperties">
              取消
            </button>
            <button @click="handleReviewInDialog(ReviewStatus.REJECTED)" 
                    class="reject-btn" 
                    :disabled="updatingProperties">
              ❌ 拒绝
            </button>
            <button @click="handleReviewInDialog(ReviewStatus.APPROVED)" 
                    class="approve-btn" 
                    :disabled="updatingProperties">
              ✅ 通过
            </button>
          </template>
          <!-- 已审核通过状态显示更新按钮 -->
          <template v-else>
            <button @click="closeEditPropertiesDialog" class="cancel-btn" :disabled="updatingProperties">
              取消
            </button>
            <button @click="handleUpdateProperties" class="confirm-btn" :disabled="updatingProperties">
              {{ updatingProperties ? '更新中...' : '确认更新' }}
            </button>
          </template>
        </div>
      </div>
    </div>
    
    <!-- 批量更新对话框组件 -->
    <BatchReviewDialog
      :visible="showBatchReviewDialog"
      :start-class="sourceLabel"
      :end-class="targetLabel"
      :relationship-type="relationshipType.type"
      :pending-instances="relationshipInstances"
      @close="showBatchReviewDialog = false"
      @success="handleBatchReviewSuccess"
    />
  </div>
</template>

<script setup>
import { ref, watch, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { getRelationshipInstances, deleteRelationshipInstance, getAllRelationships, updateRelationshipInstanceProperties, getDataSourceById, reviewRelationshipInstances, updateGenerationRecordProperties } from '../api/index.js'
import BatchReviewDialog from './BatchReviewDialog.vue'

// 审核状态枚举
const ReviewStatus = {
  PENDING: 0,    // 待审核
  APPROVED: 1,   // 审核通过（已导入）
  REJECTED: 2    // 审核拒绝
}

const props = defineProps({
  edgeData: {
    type: Object,
    required: true
  },
  sourceLabel: {
    type: String,
    required: true
  },
  targetLabel: {
    type: String,
    required: true
  }
})

const emit = defineEmits(['update', 'close'])

const localData = ref(JSON.parse(JSON.stringify(props.edgeData)))
const typeInput = ref(null)
const allRelationshipDefinitions = ref([]) // 存储所有关系定义

// 关系实例相关状态
const relationshipInstances = ref([])
const loadingInstances = ref(false)
const saving = ref(false)

// 编辑关系实例属性相关状态
const showEditPropertiesDialog = ref(false)
const editingInstance = ref(null)
const editingProperties = ref({})
const propertyKeys = ref({})
const updatingProperties = ref(false)
const reviewComment = ref('') // 审核意见

// 批量更新相关状态
const showBatchReviewDialog = ref(false)


// Tooltip 相关状态
const showDataSourceTooltip = ref(false)
const tooltipPosition = ref({ x: 0, y: 0 })
const tooltipDataSource = ref({})
const tooltipTimeout = ref(null)

// 折叠状态管理
const isClassInfoCollapsed = ref(true) // 默认折叠类信息维护区域
const isInstancesCollapsed = ref(false) // 默认展开实例展示区域

// 自动保存相关
let autoSaveTimer = null
const autoSaveDelay = 1500 // 1.5秒延迟

// 自动聚焦关系类型输入框（已禁用，避免影响快捷键删除功能）
const focusTypeInput = () => {
  nextTick(() => {
    if (typeInput.value) {
      typeInput.value.focus()
      typeInput.value.select()
    }
  })
}

onMounted(() => {
  // focusTypeInput() // 已禁用自动聚焦
  // 调试：验证函数已定义
  console.log('EdgeEditor mounted, handleReviewInstance type:', typeof handleReviewInstance)
})

// 确保数据结构完整 - 一条边只有一个关系类型
if (!localData.value.relationshipType) {
  localData.value.relationshipType = {
    type: '新关系',
    description: '',
    prop: {}
  }
}

// 获取关系类型对象
const relationshipType = computed(() => localData.value.relationshipType)

// 判断是否有待审核的实例
const hasPendingReviewInstances = computed(() => {
  return relationshipInstances.value.some(instance => instance.reviewStatus === ReviewStatus.PENDING)
})

// 获取待审核的实例列表
const pendingReviewInstances = computed(() => {
  return relationshipInstances.value.filter(instance => instance.reviewStatus === ReviewStatus.PENDING)
})

// 用于存储属性名的临时对象
const propNames = ref({})
initPropNames()

function initPropNames() {
  propNames.value = {}
  Object.keys(relationshipType.value.prop || {}).forEach(key => {
    propNames.value[key] = key
  })
}

// 监听边切换，当切换到不同边时更新数据
watch(() => props.edgeData.id, (newId, oldId) => {
  if (newId !== oldId) {
    localData.value = JSON.parse(JSON.stringify(props.edgeData))
    initPropNames()
    loadRelationshipPropertiesFromDefinition() // 加载属性定义
    loadRelationshipInstances() // 自动加载新边的实例
    // focusTypeInput() // 已禁用自动聚焦
  }
})

// 监听边数据更新（不触发聚焦）
watch(() => props.edgeData, (newVal) => {
  // 只有当 id 没变时才更新数据（id 变化时已经在上面的 watch 中处理了）
  if (newVal.id === localData.value.id) {
    localData.value = JSON.parse(JSON.stringify(newVal))
    initPropNames()
  }
}, { deep: true })

// 监听关系类型变化，当关系类型改变时重新加载属性定义
watch(() => relationshipType.value?.type, (newType, oldType) => {
  if (newType && newType !== oldType && allRelationshipDefinitions.value.length > 0) {
    console.log('关系类型改变，重新加载属性定义:', newType)
    loadRelationshipPropertiesFromDefinition()
  }
})

// 加载所有关系定义
const loadAllRelationshipDefinitions = async () => {
  try {
    const data = await getAllRelationships()
    allRelationshipDefinitions.value = data || []
    console.log('加载关系定义成功，数量:', allRelationshipDefinitions.value.length)
  } catch (error) {
    console.error('加载关系定义失败:', error)
    allRelationshipDefinitions.value = []
  }
}

// 默认关系属性定义（属性描述）
const DEFAULT_RELATIONSHIP_PROPERTIES = {
  weight: '关系权重，表示两个实例间当前关系的重要程度，取值0-1',
  reason: '建立关系的原因说明'
}

// 不可删除的属性列表
const PROTECTED_PROPERTIES = ['weight', 'reason']

// 检查属性是否可删除
const isPropertyDeletable = (propKey) => {
  return !PROTECTED_PROPERTIES.includes(propKey)
}

// 确保默认属性存在
const ensureDefaultProperties = () => {
  if (!relationshipType.value.prop) {
    relationshipType.value.prop = {}
  }
  
  let addedCount = 0
  for (const [propKey, propValue] of Object.entries(DEFAULT_RELATIONSHIP_PROPERTIES)) {
    if (!relationshipType.value.prop.hasOwnProperty(propKey)) {
      relationshipType.value.prop[propKey] = propValue
      propNames.value[propKey] = propKey
      addedCount++
      console.log(`添加默认属性: ${propKey}`)
    }
  }
  
  return addedCount
}

// 从关系定义中加载属性信息并合并到当前关系类型
const loadRelationshipPropertiesFromDefinition = () => {
  if (!props.sourceLabel || !props.targetLabel || !relationshipType.value.type) {
    console.log('关系信息不完整，跳过加载属性定义')
    // 即使信息不完整，也确保默认属性存在
    ensureDefaultProperties()
    return
  }
  
  // 查找匹配的关系定义
  const matchingDefinition = allRelationshipDefinitions.value.find(def => {
    // 检查起始类和目标类是否匹配（后端返回的字段是 start 和 end）
    if (def.start !== props.sourceLabel || def.end !== props.targetLabel) {
      return false
    }
    
    // 检查是否有匹配的关系类型（后端返回的字段是 types）
    if (def.types && Array.isArray(def.types)) {
      return def.types.some(rt => rt.type === relationshipType.value.type)
    }
    
    return false
  })
  
  if (!matchingDefinition) {
    console.log('未找到匹配的关系定义，起始类:', props.sourceLabel, '目标类:', props.targetLabel)
    // 未找到定义时，也确保默认属性存在
    const addedCount = ensureDefaultProperties()
    if (addedCount > 0) {
      emit('update', localData.value, false)
    }
    return
  }
  
  // 找到匹配的关系类型（后端返回的字段是 types）
  const matchingRelType = matchingDefinition.types.find(
    rt => rt.type === relationshipType.value.type
  )
  
  if (!matchingRelType) {
    console.log('未找到匹配的关系类型:', relationshipType.value.type)
    // 未找到类型时，也确保默认属性存在
    const addedCount = ensureDefaultProperties()
    if (addedCount > 0) {
      emit('update', localData.value, false)
    }
    return
  }
  
  // 后端返回的属性字段是 properties
  if (!matchingRelType.properties || Object.keys(matchingRelType.properties).length === 0) {
    console.log('关系类型中没有属性定义，添加默认属性')
    // 没有属性定义时，也确保默认属性存在
    const addedCount = ensureDefaultProperties()
    if (addedCount > 0) {
      emit('update', localData.value, false)
    }
    return
  }
  
  console.log('找到关系定义的属性:', matchingRelType.properties)
  
  // 合并属性：将关系定义中的属性添加到当前关系类型（如果当前没有的话）
  if (!relationshipType.value.prop) {
    relationshipType.value.prop = {}
  }
  
  let addedCount = 0
  for (const [propKey, propValue] of Object.entries(matchingRelType.properties)) {
    if (!relationshipType.value.prop.hasOwnProperty(propKey)) {
      relationshipType.value.prop[propKey] = propValue
      propNames.value[propKey] = propKey
      addedCount++
    }
  }
  
  // 添加默认属性：weight 和 reason（如果不存在）
  addedCount += ensureDefaultProperties()
  
  if (addedCount > 0) {
    console.log(`从关系定义中加载了 ${addedCount} 个属性`)
    // 触发更新但不保存到数据库
    emit('update', localData.value, false)
  }
}

// 组件挂载时加载数据
onMounted(async () => {
  await loadAllRelationshipDefinitions()
  loadRelationshipPropertiesFromDefinition()
  loadRelationshipInstances()
})

// 组件卸载时清理定时器
onUnmounted(() => {
  if (autoSaveTimer) {
    clearTimeout(autoSaveTimer)
  }
})

const emitUpdate = () => {
  // 确保关系类型作为边的标签
  if (relationshipType.value && relationshipType.value.type) {
    localData.value.label = relationshipType.value.type
  }
  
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
    // 确保关系类型作为边的标签
    if (relationshipType.value && relationshipType.value.type) {
      localData.value.label = relationshipType.value.type
    }
    emit('update', localData.value, true)
    console.log('关系定义已自动保存')
  } catch (error) {
    console.error('自动保存失败:', error)
  } finally {
    saving.value = false
  }
}

// 保存到数据库
const handleSave = async () => {
  // 清除自动保存定时器
  if (autoSaveTimer) {
    clearTimeout(autoSaveTimer)
  }
  
  saving.value = true
  try {
    // 确保关系类型作为边的标签
    if (relationshipType.value && relationshipType.value.type) {
      localData.value.label = relationshipType.value.type
    }
    // 触发保存事件，传入第二个参数为true表示需要保存到数据库
    emit('update', localData.value, true)
    alert('关系定义保存成功！')
  } catch (error) {
    alert('保存失败: ' + error.message)
  } finally {
    saving.value = false
  }
}

const addProp = () => {
  const propName = prompt('请输入属性名：')
  if (propName && propName.trim()) {
    if (!relationshipType.value.prop) {
      relationshipType.value.prop = {}
    }
    if (!relationshipType.value.prop.hasOwnProperty(propName)) {
      relationshipType.value.prop[propName] = ''
      propNames.value[propName] = propName
      emitUpdate()
    } else {
      alert('属性名已存在')
    }
  }
}

const renameProp = (oldKey, newKey) => {
  if (oldKey !== newKey && newKey && newKey.trim()) {
    if (!relationshipType.value.prop.hasOwnProperty(newKey)) {
      const value = relationshipType.value.prop[oldKey]
      delete relationshipType.value.prop[oldKey]
      relationshipType.value.prop[newKey] = value
      
      const oldPropNames = { ...propNames.value }
      propNames.value = {}
      Object.keys(oldPropNames).forEach(key => {
        if (key === oldKey) {
          propNames.value[newKey] = newKey
        } else {
          propNames.value[key] = oldPropNames[key]
        }
      })
      emitUpdate()
    } else {
      // 恢复原名称
      propNames.value[oldKey] = oldKey
      alert('属性名已存在')
    }
  } else {
    // 恢复原名称
    propNames.value[oldKey] = oldKey
  }
}

const deleteProp = (propKey) => {
  // 不允许删除受保护的属性
  if (!isPropertyDeletable(propKey)) {
    alert(`属性 "${propKey}" 是必需的，不能删除`)
    return
  }
  delete relationshipType.value.prop[propKey]
  delete propNames.value[propKey]
  emitUpdate()
}

// 加载关系实例列表
const loadRelationshipInstances = async () => {
  if (!props.sourceLabel || !props.targetLabel || !relationshipType.value.type) {
    return
  }
  
  loadingInstances.value = true
  try {
    const data = await getRelationshipInstances(
      props.sourceLabel,
      props.targetLabel,
      relationshipType.value.type
    )
    relationshipInstances.value = data || []
  } catch (error) {
    console.error('加载关系实例失败:', error)
    relationshipInstances.value = []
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

// 获取关系实例的提示信息
const getRelationshipTooltip = (instance) => {
  if (!instance.properties || Object.keys(instance.properties).length === 0) {
    return '暂无关系属性'
  }
  
  const props = Object.entries(instance.properties)
    .map(([key, value]) => `${key}: ${formatValue(value)}`)
    .join('\n')
  
  return `关系属性：\n${props}`
}

// 处理删除关系实例
const handleDeleteRelationshipInstance = async (instance) => {
  const startClass = props.sourceLabel
  const endClass = props.targetLabel
  const relationshipTypeName = relationshipType.value.type
  const startInstanceName = instance.startName
  const endInstanceName = instance.endName
  
  if (!startClass || !endClass || !relationshipTypeName) {
    alert('关系信息不完整，无法删除')
    return
  }
  
  if (!startInstanceName || !endInstanceName) {
    alert('实例信息不完整，无法删除')
    return
  }
  
  // 确认删除
  const confirmDelete = confirm(
    `确定要删除关系实例吗？\n\n` +
    `起始实例: ${startInstanceName}\n` +
    `目标实例: ${endInstanceName}\n` +
    `关系类型: ${relationshipTypeName}\n\n` +
    `此操作不可撤销！`
  )
  
  if (!confirmDelete) {
    return
  }
  
  try {
    // 调用API删除关系实例
    const result = await deleteRelationshipInstance(
      startClass, 
      endClass, 
      relationshipTypeName, 
      startInstanceName, 
      endInstanceName
    )
    
    // 成功提示
    alert(`关系实例删除成功！\n\n删除的关系数量: ${result.deletedRelationships || 1}`)
    
    // 刷新关系实例列表
    await loadRelationshipInstances()
  } catch (error) {
    alert(`删除关系实例失败：${error.message}`)
  }
}

// 审核关系实例（列表中直接点击）
const handleReviewInstance = async (instance, reviewStatus) => {
  console.log('handleReviewInstance called', instance, reviewStatus)
  if (!instance.recordId) {
    alert('该实例没有审核记录ID，无法审核')
    return
  }
  
  const statusText = reviewStatus === ReviewStatus.APPROVED ? '通过' : '拒绝'
  let comment = ''
  
  // 如果是拒绝，要求输入拒绝理由
  if (reviewStatus === ReviewStatus.REJECTED) {
    comment = prompt(`请输入拒绝理由：`, '')
    if (comment === null) {
      // 用户取消了
      return
    }
    if (!comment.trim()) {
      alert('拒绝操作必须填写拒绝理由')
      return
    }
  }
  // 审核通过时不需要确认，直接执行
  
  try {
    // 调用API进行审核（审核通过会自动导入到图谱）
    await reviewRelationshipInstances({
      recordIds: [instance.recordId],
      reviewStatus: reviewStatus,
      reviewComment: comment.trim(),
      reviewer: '管理员' // 可以从登录信息中获取
    })
    
    // 刷新关系实例列表
    await loadRelationshipInstances()
  } catch (error) {
    alert(`审核${statusText}失败：${error.message}`)
  }
}

// 在编辑弹窗中审核关系实例
const handleReviewInDialog = async (reviewStatus) => {
  if (!editingInstance.value || !editingInstance.value.recordId) {
    alert('该实例没有审核记录ID，无法审核')
    return
  }
  
  const statusText = reviewStatus === ReviewStatus.APPROVED ? '通过' : '拒绝'
  
  // 如果是拒绝，检查是否填写了拒绝理由
  if (reviewStatus === ReviewStatus.REJECTED && !reviewComment.value.trim()) {
    alert('拒绝操作必须填写拒绝理由')
    return
  }
  
  updatingProperties.value = true
  try {
    // 如果审核通过且属性被修改了，先更新属性到generation_record表
    if (reviewStatus === ReviewStatus.APPROVED) {
      // 检查属性是否有修改
      const originalProps = editingInstance.value.properties || {}
      const currentProps = editingProperties.value
      
      const hasChanges = JSON.stringify(originalProps) !== JSON.stringify(currentProps)
      
      if (hasChanges) {
        // 先更新generation_record中的属性
        await updateRecordProperties(
          editingInstance.value.recordId,
          currentProps
        )
      }
    }
    
    // 调用API进行审核（审核通过会自动导入到图谱，使用更新后的属性）
    await reviewRelationshipInstances({
      recordIds: [editingInstance.value.recordId],
      reviewStatus: reviewStatus,
      reviewComment: reviewComment.value.trim(),
      reviewer: '管理员' // 可以从登录信息中获取
    })
    
    // 关闭对话框
    closeEditPropertiesDialog()
    
    // 刷新关系实例列表
    await loadRelationshipInstances()
  } catch (error) {
    alert(`审核${statusText}失败：${error.message}`)
  } finally {
    updatingProperties.value = false
  }
}

// 更新generation_record中的属性
const updateRecordProperties = async (recordId, properties) => {
  try {
    await updateGenerationRecordProperties({
      recordId: recordId,
      properties: properties
    })
    console.log('成功更新记录属性:', recordId)
  } catch (error) {
    console.error('更新记录属性失败:', error)
    throw error
  }
}

// 折叠/展开方法
const toggleClassInfoCollapse = () => {
  isClassInfoCollapsed.value = !isClassInfoCollapsed.value
}

const toggleInstancesCollapse = () => {
  isInstancesCollapsed.value = !isInstancesCollapsed.value
}

// 默认属性值
const DEFAULT_PROPERTY_VALUES = {
  weight: '1',
  reason: ''
}

// 确保编辑属性中包含必需属性
const ensureRequiredPropertiesInEdit = () => {
  for (const propKey of PROTECTED_PROPERTIES) {
    if (!editingProperties.value.hasOwnProperty(propKey)) {
      editingProperties.value[propKey] = DEFAULT_PROPERTY_VALUES[propKey] || ''
      propertyKeys.value[propKey] = propKey
    }
  }
}

// 处理编辑关系实例属性
const handleEditInstanceProperties = (instance) => {
  editingInstance.value = instance
  // 深拷贝属性对象，避免直接修改原对象
  editingProperties.value = JSON.parse(JSON.stringify(instance.properties || {}))
  // 初始化属性键名
  propertyKeys.value = {}
  Object.keys(editingProperties.value).forEach(key => {
    propertyKeys.value[key] = key
  })
  // 确保必需属性存在
  ensureRequiredPropertiesInEdit()
  showEditPropertiesDialog.value = true
}

// 关闭编辑属性对话框
const closeEditPropertiesDialog = () => {
  if (!updatingProperties.value) {
    showEditPropertiesDialog.value = false
    editingInstance.value = null
    editingProperties.value = {}
    propertyKeys.value = {}
    reviewComment.value = '' // 清空审核意见
  }
}

// 添加属性
const addProperty = () => {
  const propName = prompt('请输入属性名：')
  if (propName && propName.trim()) {
    if (!editingProperties.value.hasOwnProperty(propName)) {
      editingProperties.value[propName] = ''
      propertyKeys.value[propName] = propName
    } else {
      alert('属性名已存在')
    }
  }
}

// 重命名属性
const renameProperty = (oldKey, newKey) => {
  if (oldKey !== newKey && newKey && newKey.trim()) {
    if (!editingProperties.value.hasOwnProperty(newKey)) {
      const value = editingProperties.value[oldKey]
      delete editingProperties.value[oldKey]
      delete propertyKeys.value[oldKey]
      editingProperties.value[newKey] = value
      propertyKeys.value[newKey] = newKey
    } else {
      // 恢复原名称
      propertyKeys.value[oldKey] = oldKey
      alert('属性名已存在')
    }
  } else {
    // 恢复原名称
    propertyKeys.value[oldKey] = oldKey
  }
}

// 删除属性
const deleteProperty = (propKey) => {
  // 不允许删除受保护的属性
  if (!isPropertyDeletable(propKey)) {
    alert(`属性 "${propKey}" 是必需的，不能删除`)
    return
  }
  delete editingProperties.value[propKey]
  delete propertyKeys.value[propKey]
}

// 处理更新属性
const handleUpdateProperties = async () => {
  if (!editingInstance.value) {
    alert('实例信息不完整')
    return
  }
  
  if (!props.sourceLabel || !props.targetLabel || !relationshipType.value.type) {
    alert('关系信息不完整')
    return
  }
  
  updatingProperties.value = true
  try {
    const result = await updateRelationshipInstanceProperties(
      props.sourceLabel,
      props.targetLabel,
      relationshipType.value.type,
      editingInstance.value.startName,
      editingInstance.value.endName,
      editingProperties.value
    )
    
    // 成功提示
    alert(`关系实例属性更新成功！\n\n更新的属性数量: ${Object.keys(editingProperties.value).length}`)
    
    // 关闭对话框
    closeEditPropertiesDialog()
    
    // 刷新关系实例列表
    await loadRelationshipInstances()
  } catch (error) {
    alert(`更新关系实例属性失败：${error.message}`)
  } finally {
    updatingProperties.value = false
  }
}

// 批量更新成功后的处理
const handleBatchReviewSuccess = async () => {
  // 刷新关系实例列表
  await loadRelationshipInstances()
}
</script>

<style scoped>
.edge-editor {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.editor-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: #9b59b6;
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
  min-height: 0;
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
  padding: 4px 6px;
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
  padding: 12px;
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

.hint-text {
  margin: 5px 0 0 0;
  color: #7f8c8d;
  font-size: 12px;
  font-style: italic;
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
.form-group textarea {
  width: 100%;
  padding: 6px 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 13px;
  box-sizing: border-box;
  line-height: 1.4;
}

.form-group textarea {
  resize: vertical;
  font-family: inherit;
}

.prop-section {
  margin-top: 6px;
  padding-top: 6px;
  border-top: 1px solid #dee2e6;
}

.prop-section h6 {
  /* margin: 0 0 8px 0; */
  color: #555;
  font-size: 13px;
  font-weight: 500;
}

.prop-field {
  margin-bottom: 8px;
}

.prop-header {
  display: flex;
  gap: 6px;
  margin-bottom: 6px;
}

.prop-name-input {
  flex: 1;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.prop-value-input {
  width: 100%;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
  box-sizing: border-box;
  resize: vertical;
  font-family: inherit;
}

.add-btn-small {
  width: 100%;
  padding: 5px 6px;
  background: #3498db;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 11px;
  margin-top: 6px;
}

.add-btn-small:hover {
  background: #2980b9;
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

.protected-badge {
  font-size: 12px;
  opacity: 0.6;
  cursor: help;
}

/* 关系方向显示 */
.relation-direction {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  background: #f8f9fa;
  border-radius: 4px;
  border: 1px solid #dee2e6;
}

.node-label {
  padding: 4px 8px;
  background: #3498db;
  color: white;
  border-radius: 4px;
  font-weight: 500;
  font-size: 12px;
}

.arrow {
  font-size: 16px;
  color: #7f8c8d;
  font-weight: bold;
}

/* 实例列表样式 */
.instances-section {
  border-top: 2px solid #9b59b6;
  background: #f8f9fa;
}

.instances-section .section-header {
  background: #e8f4f8;
  border-bottom: 1px solid #9b59b6;
}

.instances-section .section-header:hover {
  background: #d1ecf1;
}

.instances-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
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
  background: #9b59b6;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 11px;
  transition: background 0.3s;
}

.refresh-btn:hover:not(:disabled) {
  background: #8e44ad;
}

.refresh-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

.loading-message, .empty-message {
  padding: 10px;
  text-align: center;
  color: #7f8c8d;
  font-style: italic;
  font-size: 12px;
}

.instances-list {
  max-height: 300px;
  overflow-y: auto;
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
  border-color: #9b59b6;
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

.edit-instance-btn {
  background: #3498db;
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
  margin-right: 4px;
}

.edit-instance-btn:hover {
  background: #2980b9;
}

.relation-pair {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 0;
  padding-bottom: 0;
  border-bottom: none;
}

.start-name, .end-name {
  padding: 3px 8px;
  background: #e8f4f8;
  color: #2c3e50;
  border-radius: 3px;
  font-weight: 500;
  font-size: 12px;
}

.relation-arrow {
  font-size: 14px;
  color: #9b59b6;
  font-weight: bold;
}

.instance-props {
  padding-left: 10px;
  border-left: 3px solid #9b59b6;
  opacity: 0;
  max-height: 0;
  overflow: hidden;
  transition: all 0.3s ease;
}

.instance-item:hover .instance-props {
  opacity: 1;
  max-height: 80px;
}

.instance-prop {
  margin: 3px 0;
  font-size: 11px;
  color: #555;
}

.instance-prop .prop-key {
  font-weight: 500;
  color: #34495e;
  margin-right: 5px;
}

.instance-prop .prop-value {
  color: #7f8c8d;
}

/* 添加关系按钮样式 */
.add-btn {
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

.add-btn:hover:not(:disabled) {
  background: #2980b9;
}

.add-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
  opacity: 0.7;
}

/* 审核状态相关样式 */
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

.review-badge {
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  margin-left: 8px;
}

.review-badge.pending {
  background: #f39c12;
  color: white;
}

.review-badge.approved {
  background: #27ae60;
  color: white;
}

.review-badge.rejected {
  background: #e74c3c;
  color: white;
}

.review-badge.imported {
  background: #3498db;
  color: white;
}

.review-info {
  margin-top: 6px;
  padding: 4px 8px;
  background: #f8f9fa;
  border-radius: 4px;
  font-size: 11px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.review-reviewer,
.review-comment {
  color: #555;
}

.review-reviewer {
  font-weight: 500;
}

.approve-instance-btn {
  background: #27ae60;
  color: white;
  border: none;
  border-radius: 4px;
  padding: 4px 8px;
  cursor: pointer;
  font-size: 11px;
  transition: background 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  margin-right: 4px;
  white-space: nowrap;
}

.approve-instance-btn:hover {
  background: #229954;
}

.reject-instance-btn {
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 4px;
  padding: 4px 8px;
  cursor: pointer;
  font-size: 11px;
  transition: background 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  margin-right: 4px;
  white-space: nowrap;
}

.reject-instance-btn:hover {
  background: #c0392b;
}

/* 审核状态横幅 */
.review-status-banner {
  padding: 8px 12px;
  border-radius: 6px;
  margin: 12px 0;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 500;
}

.review-status-banner.pending {
  background: #fff3cd;
  border: 1px solid #ffc107;
  color: #856404;
}

.review-status-banner.rejected {
  background: #f8d7da;
  border: 1px solid #f5c6cb;
  color: #721c24;
}

.review-status-banner .status-icon {
  font-size: 18px;
}

.review-status-banner .status-comment {
  color: #666;
  font-weight: normal;
  font-size: 13px;
}

/* 审核区域 */
.review-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #dee2e6;
}

.review-section label {
  display: block;
  margin-bottom: 8px;
  color: #495057;
  font-weight: 500;
  font-size: 14px;
}

.review-comment-input {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid #ced4da;
  border-radius: 4px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
  transition: border-color 0.2s;
}

.review-comment-input:focus {
  outline: none;
  border-color: #80bdff;
  box-shadow: 0 0 0 0.2rem rgba(0, 123, 255, 0.25);
}

.review-comment-input:disabled {
  background-color: #e9ecef;
  cursor: not-allowed;
}

/* 对话框底部审核按钮 */
.approve-btn {
  padding: 8px 16px;
  background: #27ae60;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: background 0.2s;
}

.approve-btn:hover:not(:disabled) {
  background: #229954;
}

.approve-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
  opacity: 0.6;
}

.reject-btn {
  padding: 8px 16px;
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: background 0.2s;
}

.reject-btn:hover:not(:disabled) {
  background: #c0392b;
}

.reject-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
  opacity: 0.6;
}

/* 编辑提示 */
.edit-hint {
  font-size: 12px;
  color: #6c757d;
  font-weight: normal;
  font-style: italic;
}

/* 对话框样式 */
.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}

.dialog-content {
  background: white;
  border-radius: 6px;
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
}

.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 8px;
  background: #9b59b6;
  color: white;
  border-radius: 6px 6px 0 0;
}

.dialog-header h3 {
  margin: 0;
  font-size: 16px;
}

.dialog-close-btn {
  background: none;
  border: none;
  color: white;
  font-size: 24px;
  cursor: pointer;
  padding: 0;
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.dialog-close-btn:hover {
  background: rgba(255, 255, 255, 0.2);
  border-radius: 4px;
}

.dialog-body {
  padding: 16px;
  overflow-y: auto;
  flex: 1;
}

.dialog-info {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
  padding: 6px 10px;
  background: #f8f9fa;
  border-radius: 4px;
  border-left: 3px solid #9b59b6;
}

.info-label {
  font-weight: 500;
  color: #555;
  margin-right: 10px;
}

.info-value {
  color: #2c3e50;
  font-weight: 600;
}

.dialog-info-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  padding: 4px 8px;
  background: #f8f9fa;
  border-radius: 4px;
  border-left: 3px solid #9b59b6;
  flex-wrap: wrap;
}

.dialog-info-compact {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  min-width: 0;
}

.info-label-compact {
  font-weight: 500;
  color: #555;
  font-size: 14px;
  white-space: nowrap;
}

.info-value-compact {
  color: #2c3e50;
  font-weight: 500;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.search-box {
  position: relative;
  margin-bottom: 10px;
}

.search-input {
  width: 100%;
  padding: 8px;
  border: 2px solid #ddd;
  border-radius: 4px;
  font-size: 13px;
  box-sizing: border-box;
  transition: border-color 0.3s;
}

.search-input:focus {
  outline: none;
  border-color: #9b59b6;
}

.instance-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  max-height: 200px;
  overflow-y: auto;
  background: white;
  border: 2px solid #9b59b6;
  border-radius: 4px;
  margin-top: 5px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  z-index: 100;
}

.dropdown-loading,
.dropdown-empty {
  padding: 12px;
  text-align: center;
  color: #7f8c8d;
  font-style: italic;
}

.dropdown-item {
  padding: 8px 10px;
  cursor: pointer;
  border-bottom: 1px solid #eee;
  transition: background 0.2s;
}

.dropdown-item:last-child {
  border-bottom: none;
}

.dropdown-item:hover {
  background: #f8f9fa;
}

.dropdown-item.selected {
  background: #e8f4f8;
  border-left: 3px solid #9b59b6;
}

.instance-name {
  font-weight: 500;
  color: #2c3e50;
  margin-bottom: 2px;
  font-size: 13px;
}

.instance-desc {
  font-size: 11px;
  color: #7f8c8d;
}

.selected-instance {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 10px;
  background: #e8f4f8;
  border-radius: 4px;
  border: 1px solid #9b59b6;
  margin-top: 6px;
}

.selected-instance strong {
  color: #2c3e50;
}

.clear-btn {
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 50%;
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
  transition: background 0.2s;
}

.clear-btn:hover {
  background: #c0392b;
}

.dialog-hint {
  padding: 8px 10px;
  background: #fff3cd;
  border-left: 3px solid #ffc107;
  border-radius: 4px;
  margin-top: 10px;
  font-size: 12px;
  color: #856404;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 12px 16px;
  border-top: 1px solid #eee;
}

.cancel-btn,
.confirm-btn {
  padding: 6px 12px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.3s;
}

.cancel-btn {
  background: #ecf0f1;
  color: #555;
}

.cancel-btn:hover {
  background: #bdc3c7;
}

.confirm-btn {
  background: #27ae60;
  color: white;
}

.confirm-btn:hover:not(:disabled) {
  background: #229954;
}

.confirm-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
  opacity: 0.7;
}

/* 编辑属性对话框样式 */
.properties-edit-section {
  margin-top: 6px;
  padding-top: 6px;
  border-top: 1px solid #eee;
}

.properties-edit-section h4 {
  margin: 0 0 12px 0;
  color: #2c3e50;
  font-size: 14px;
  font-weight: 600;
}

.property-field {
  margin-bottom: 12px;
  padding: 4px;
  background: #f8f9fa;
  border-radius: 4px;
  border: 1px solid #dee2e6;
}

.property-header {
  display: flex;
  gap: 6px;
  margin-bottom: 6px;
}

.property-name-input {
  flex: 1;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.property-value-input {
  width: 100%;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
  box-sizing: border-box;
  resize: vertical;
  font-family: inherit;
}

/* 数据来源显示样式 */
.instance-data-source {
  margin-top: 6px;
  padding: 4px 6px;
  background: #f0f8ff;
  border-left: 3px solid #3498db;
  border-radius: 3px;
  font-size: 11px;
}

.data-source-label {
  font-weight: 500;
  color: #34495e;
  margin-right: 5px;
}

.data-source-value {
  color: #7f8c8d;
}

/* 表单选择器样式 */
.form-select {
  width: 100%;
  padding: 6px 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 13px;
  box-sizing: border-box;
  background: white;
  cursor: pointer;
}

.form-select:focus {
  outline: none;
  border-color: #9b59b6;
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

/* 批量更新按钮样式 */
.batch-review-btn {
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

.batch-review-btn:hover:not(:disabled) {
  background: #2980b9;
}

.batch-review-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

/* 知识关联标识 */
.provenance-indicator {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  margin-left: 6px;
  padding: 2px 6px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 500;
}
</style>
