<template>
  <div v-if="visible" class="dialog-overlay" @click.self="handleClose">
    <div class="dialog-content batch-review-dialog">
      <div class="dialog-header">
        <h3>批量更新节点实例</h3>
        <div class="header-actions">
          <button @click="showAddInstanceDialogFn" class="header-action-btn add-btn" :disabled="isReviewingAll">
            ➕ 添加
          </button>
          <button @click="handleGenerateInstances" class="header-action-btn generate-btn" :disabled="generatingInstances || isReviewingAll">
            {{ generatingInstances ? '生成中...' : '✨ 生成' }}
          </button>
          <button @click="handleRefreshInstances" class="header-action-btn refresh-btn" :disabled="refreshingInstances || isReviewingAll">
            {{ refreshingInstances ? '刷新中...' : '🔄 刷新' }}
          </button>
        </div>
        <button @click="handleClose" class="dialog-close-btn">✕</button>
      </div>

      <!-- 主内容区：左右分栏 -->
      <div class="batch-review-main-content">
        <!-- 左侧：记录列表 -->
        <div class="review-suggestions-list">
          <div class="list-header">
            <h4>记录列表 ({{ filteredSuggestions.length }}/{{ aiReviewSuggestions.length }})</h4>
            <div class="batch-review-actions">
              <button 
                v-if="!isReviewingAll && !canContinueReview"
                @click="showBatchReviewPromptDialog" 
                class="batch-review-btn"
                :disabled="!hasPendingReviews">
                🚀 批量审核
              </button>
              <button 
                v-if="isReviewingAll"
                @click="handleStopBatchReview" 
                class="stop-review-btn">
                ⏸️ 停止审核
              </button>
              <button 
                v-if="canContinueReview"
                @click="handleContinueBatchReview" 
                class="continue-review-btn">
                ▶️ 继续审核
              </button>
            </div>
          </div>
          <div v-if="isReviewingAll" class="review-progress-bar">
            <span class="progress-text">
              审核进度: {{ currentBatchReviewCount }}/{{ totalPendingReviewCount }}
            </span>
            <div class="progress-bar-container">
              <div class="progress-bar-fill" :style="{ width: batchReviewProgressPercentage + '%' }"></div>
            </div>
          </div>
          <!-- 搜索框 -->
          <div class="search-box">
            <input 
              v-model="searchKeyword" 
              type="text" 
              placeholder="🔍 搜索实例名称..." 
              class="search-input"
              @input="handleSearchInput"
            />
            <button v-if="searchKeyword" @click="clearSearch" class="clear-search-btn">✕</button>
          </div>
          <div class="suggestions-container">
            <div
              v-for="item in filteredSuggestions"
              :key="item.suggestion.recordId"
              class="suggestion-item"
              :class="{ 
                'selected': selectedReviewIndex === item.originalIndex,
                'pending': item.suggestion.status === 'pending',
                'reviewing': item.suggestion.status === 'reviewing',
                'completed': item.suggestion.status === 'completed',
                'error': item.suggestion.status === 'error'
              }"
              @click="selectedReviewIndex = item.originalIndex">
              <div class="suggestion-header">
                <span class="suggestion-index">
                  <div class="suggestion-name-container">
                    <span class="suggestion-name">{{ item.suggestion.instanceName }}</span>
                  </div>
                </span>
                <span class="suggestion-status-badge" :class="getSuggestionStatusClass(item.suggestion)">
                  {{ getSuggestionStatusText(item.suggestion) }}
                </span>
              </div>
             
              <div v-if="item.suggestion.status === 'reviewing'" class="suggestion-loading">
                <span class="loading-spinner">⏳</span> AI审核中...
              </div>
              <div v-else-if="item.suggestion.status === 'error'" class="suggestion-error">
                ❌ {{ item.suggestion.errorMessage || '审核失败' }}
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧：选中记录的详细信息 -->
        <div class="review-detail-panel">
          <div v-if="selectedSuggestion" class="review-detail-content">
            <div class="detail-header">
              <h4>记录详情</h4>
              <div class="header-actions-group">
                <button 
                  @click="showProvenanceDialog" 
                  class="provenance-btn"
                  title="知识溯源 - 查找支持当前实例的依据">
                  📚 知识溯源
                </button>
                <button 
                  @click="handleDeleteInstance" 
                  class="delete-graph-instance-btn"
                  :title="getDeleteButtonTitle">
                  🗑️ 删除
                </button>
              </div>
            </div>

            <!-- 实例信息 -->
            <div class="detail-section instance-info-section">
              <h5>实例信息</h5>
              <div class="detail-row">
                <div class="detail-label">实例名称:</div>
                <div class="detail-value">{{ selectedSuggestion.instanceName }}</div>
              </div>
              <div v-if="selectedSuggestion.description" class="detail-row">
                <div class="detail-label">描述:</div>
                <div class="detail-value">{{ selectedSuggestion.description }}</div>
              </div>
            </div>

            <!-- 审核结果 -->
            <div v-if="selectedSuggestion.status === 'completed'" class="detail-section ai-review-section">
              <h5>审核信息</h5>
              <!-- 已导入实例的验证性审核 -->
              <div v-if="isImportedToGraph || isFromGraphQuery" class="verification-review-section">
                <div class="verification-review-tip" style="margin-bottom: 12px;">
                  <span class="tip-icon">🔍</span>
                  <span class="tip-text">该实例已在图谱中，可使用AI验证数据是否合理。如验证不通过，请使用删除按钮移除数据</span>
                </div>
                <div class="manual-review-actions" style="margin-bottom: 12px;">
                  <button @click="reReviewByAI(selectedReviewIndex)" class="ai-review-btn-small" :disabled="isCurrentTaskProcessing">
                    🤖 AI验证
                  </button>
                  <span v-if="isCurrentTaskProcessing" class="processing-tip-inline">🔄 正在AI验证中...</span>
                </div>
              </div>
              <div class="ai-review-status">
                <label>审核状态:
                  <span class="status-display" :class="getReviewStatusClass(selectedSuggestion.suggestedStatus)">
                  {{ getReviewStatusText(selectedSuggestion.suggestedStatus) }}
                  </span>
                </label>

              </div>
              <div class="ai-review-comment">
                <label>审核意见:</label>
                <div class="comment-text">{{ selectedSuggestion.suggestedComment || '无' }}</div>
              </div>
              <div v-if="selectedSuggestion.reviewReason" class="ai-review-reason">
                <label>审核理由:</label>
                <div class="reason-text">{{ selectedSuggestion.reviewReason }}</div>
              </div>
            </div>

            <!-- 手动审核按钮（用于未审核或审核失败的记录） -->
            <div v-else-if="selectedSuggestion.status === 'pending' || selectedSuggestion.status === 'error'" class="manual-review-section">
              <!-- 如果是从图谱查询的实例或已导入的实例，只显示AI验证按钮 -->
              <div v-if="isFromGraphQuery || canVerificationReview" class="verification-review-section">
                <div class="verification-review-tip" style="margin-bottom: 12px;">
                  <span class="tip-icon">🔍</span>
                  <span class="tip-text">该实例已在图谱中，可使用AI验证数据是否合理。如验证不通过，请使用删除按钮移除数据</span>
                </div>
                <div class="manual-review-actions">
                  <button @click="reviewSingleRecord(selectedReviewIndex)" class="ai-review-btn-small" :disabled="isCurrentTaskProcessing">
                    🤖 AI验证
                  </button>
                  <span v-if="isCurrentTaskProcessing" class="processing-tip-inline">🔄 正在AI验证中...</span>
                </div>
              </div>
              <!-- 否则显示完整的审核按钮（待导入的实例） -->
              <div v-else class="manual-review-actions">
                <button @click="reviewSingleRecord(selectedReviewIndex)" class="ai-review-btn-small" :disabled="isCurrentTaskProcessing">
                  🤖 AI审核
                </button>
                <button @click="manualReviewRecord(selectedReviewIndex, ReviewStatus.APPROVED)" class="approve-btn-small" :disabled="isCurrentTaskProcessing">
                  ✅ 直接通过
                </button>
                <button @click="manualReviewRecord(selectedReviewIndex, ReviewStatus.REJECTED)" class="reject-btn-small" :disabled="isCurrentTaskProcessing">
                  ❌ 直接拒绝
                </button>
                <span v-if="isCurrentTaskProcessing" class="processing-tip-inline">🔄 正在AI审核中，请稍候...</span>
              </div>
            </div>

            <!-- 节点属性编辑区域 -->
            <div class="properties-edit-section">
              <div class="properties-header">
                <h4>节点属性</h4>
              </div>
              
              <!-- 未审核通过时的提示 -->
              <div v-if="selectedSuggestion && selectedSuggestion.suggestedStatus !== ReviewStatus.APPROVED" class="property-edit-tip">
                <span class="tip-icon">💡</span>
                <span class="tip-text">可以先编辑属性，审核通过后属性将一起导入图谱</span>
              </div>
              
              <div v-if="editingPropertiesData && Object.keys(editingPropertiesData).length > 0" class="properties-list">
                <div v-for="(value, key) in editingPropertiesData" :key="key" class="property-field">
                  <div class="property-label">{{ key }}:</div>
                  <div class="property-value-wrapper">
                    <textarea 
                      v-model="editingPropertiesData[key]" 
                      placeholder="属性值" 
                      class="property-value-input" 
                      :rows="key === 'description' ? 3 : 1"
                      :disabled="!canEditProperties"></textarea>
                    <button 
                      @click="deleteProperty(key)" 
                      class="delete-btn-small" 
                      title="删除属性"
                      :disabled="!canEditProperties">×</button>
                  </div>
                </div>
              </div>
              <div v-else class="empty-properties-message">
                暂无属性
              </div>
              <button 
                @click="addNewProperty" 
                class="add-property-btn"
                :disabled="!canEditProperties">
                ➕ 添加属性
              </button>
            </div>
          </div>
          <div v-else class="no-selection-message">
            请从左侧列表中选择一条记录查看详情
          </div>
        </div>
      </div>

      <!-- 底部操作按钮 -->
      <div class="dialog-footer">
        <button @click="handleClose" class="cancel-btn" :disabled="submittingBatchReview">
          取消
        </button>
        <button @click="handleSubmitBatchUpdate" class="confirm-btn" :disabled="submittingBatchReview || isReviewingAll">
          {{ submittingBatchReview ? '更新中...' : '✅ 确认更新' }}
        </button>
      </div>
    </div>

    <!-- 批量审核提示词输入对话框 -->
    <div v-if="showBatchReviewPromptInput" class="dialog-overlay" @click.self="closeBatchReviewPromptDialog">
      <div class="dialog-content batch-review-prompt-dialog">
        <div class="dialog-header">
          <h3>批量AI审核</h3>
          <button @click="closeBatchReviewPromptDialog" class="dialog-close-btn">✕</button>
        </div>
        <div class="dialog-body">
          <label>审核提示词补充（可选）</label>
          <textarea
            v-model="batchReviewPrompt"
            placeholder="在此输入补充的审核要求或关注点..."
            rows="6"
            class="batch-review-prompt-textarea"
            autofocus>
          </textarea>
          <div class="prompt-hint">
            💡 可以输入额外的审核标准或关注点，AI将根据这些要求进行审核
          </div>
        </div>
        <div class="dialog-footer">
          <button @click="closeBatchReviewPromptDialog" class="cancel-btn">
            取消
          </button>
          <button @click="confirmBatchReview" class="confirm-btn">
            🚀 开始审核
          </button>
        </div>
      </div>
    </div>

    <!-- 拒绝原因输入对话框 -->
    <div v-if="showRejectReasonDialog" class="dialog-overlay" @click.self="closeRejectReasonDialog">
      <div class="dialog-content reject-reason-dialog">
        <div class="dialog-header">
          <h3>请输入拒绝原因</h3>
          <button @click="closeRejectReasonDialog" class="dialog-close-btn">✕</button>
        </div>
        <div class="dialog-body">
          <textarea
            v-model="rejectReasonInput"
            placeholder="请详细说明拒绝原因..."
            rows="6"
            class="reject-reason-textarea"
            autofocus>
          </textarea>
          <div class="reject-reason-hint">
            💡 请尽量详细说明拒绝的原因，有助于后续改进
          </div>
        </div>
        <div class="dialog-footer">
          <button @click="closeRejectReasonDialog" class="cancel-btn">
            取消
          </button>
          <button @click="confirmRejectReason" class="confirm-btn reject-confirm-btn">
            确认拒绝
          </button>
        </div>
      </div>
    </div>

    <!-- 添加实例对话框 -->
    <div v-if="showAddInstanceDialog" class="dialog-overlay" @click.self="closeAddInstanceDialog">
      <div class="dialog-content add-instance-dialog">
        <div class="dialog-header">
          <h3>添加节点实例</h3>
          <button @click="closeAddInstanceDialog" class="dialog-close-btn">✕</button>
        </div>
        <div class="dialog-body">
          <div class="form-group">
            <label>类名</label>
            <input type="text" :value="className" disabled class="form-input disabled" />
          </div>
          <div class="form-group">
            <label>实例名称 <span class="required">*</span></label>
            <input 
              type="text" 
              v-model="newInstanceName" 
              placeholder="请输入实例名称"
              class="form-input"
              autofocus
            />
          </div>
          <div class="add-instance-hint">
            💡 添加后将自动调用AI生成属性并导入图谱
          </div>
        </div>
        <div class="dialog-footer">
          <button @click="closeAddInstanceDialog" class="cancel-btn">
            取消
          </button>
          <button @click="handleAddInstance" class="confirm-btn" :disabled="addingInstance || !newInstanceName.trim()">
            {{ addingInstance ? '添加中...' : '确认添加' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 知识溯源对话框 -->
    <KnowledgeProvenanceDialog
      :visible="showProvenanceDialogVisible"
      instance-type="node"
      :class-name="className"
      :instance-name="selectedSuggestion?.instanceName"
      @close="closeProvenanceDialog"
      @saved="onProvenanceSaved"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { singleNodeReviewByAI, reviewNodeInstances, updateNodeInstanceProperties, deleteGenerationRecord, deleteInstance, getInstancesByClass, batchGenerateInstances, manualAddInstance } from '../api/index.js'
import KnowledgeProvenanceDialog from './KnowledgeProvenanceDialog.vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  className: {
    type: String,
    required: true
  },
  pendingInstances: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['close', 'success'])

// 审核状态枚举
const ReviewStatus = {
  PENDING: 0,
  APPROVED: 1,
  REJECTED: 2
}

// 批量更新相关状态
const batchReviewPrompt = ref('')
const aiReviewSuggestions = ref([])
const isReviewingAll = ref(false)
const submittingBatchReview = ref(false)
const selectedReviewIndex = ref(0)
const editingPropertiesData = ref({})
const searchKeyword = ref('')

// 添加、生成、刷新相关状态
const showAddInstanceDialog = ref(false)
const newInstanceName = ref('')
const addingInstance = ref(false)
const generatingInstances = ref(false)
const refreshingInstances = ref(false)

// 批量审核控制相关
const processingTaskIndices = ref(new Set()) // 正在处理中的任务索引
const stopBatchReview = ref(false) // 停止批量审核标志
const canContinueReview = ref(false) // 是否可以继续审核

// 批量审核提示词输入对话框
const showBatchReviewPromptInput = ref(false)

// 拒绝原因输入对话框
const showRejectReasonDialog = ref(false)
const rejectReasonInput = ref('')
const rejectReasonCallback = ref(null)

// 知识溯源对话框
const showProvenanceDialogVisible = ref(false)

// 计算属性
const selectedSuggestion = computed(() => {
  return aiReviewSuggestions.value[selectedReviewIndex.value] || null
})

// 过滤后的建议列表（支持模糊搜索）
const filteredSuggestions = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    // 无搜索关键词时返回全部，保留原始索引
    return aiReviewSuggestions.value.map((suggestion, index) => ({
      suggestion,
      originalIndex: index
    }))
  }
  
  // 模糊搜索：匹配实例名称
  return aiReviewSuggestions.value
    .map((suggestion, index) => ({
      suggestion,
      originalIndex: index
    }))
    .filter(item => {
      const name = (item.suggestion.instanceName || '').toLowerCase()
      const description = (item.suggestion.description || '').toLowerCase()
      return name.includes(keyword) || description.includes(keyword)
    })
})

const completedReviewCount = computed(() => {
  return aiReviewSuggestions.value.filter(s => s.status === 'completed' || s.status === 'error').length
})

const hasCompletedReviews = computed(() => {
  return aiReviewSuggestions.value.some(s => s.status === 'completed')
})

const progressPercentage = computed(() => {
  if (aiReviewSuggestions.value.length === 0) return 0
  return Math.round((completedReviewCount.value / aiReviewSuggestions.value.length) * 100)
})

const hasPendingReviews = computed(() => {
  return aiReviewSuggestions.value.some(s => s.status === 'pending')
})

// 判断当前选中的记录是否允许编辑属性
// 允许所有记录编辑属性，方便用户在审核前调整属性值
const canEditProperties = computed(() => {
  if (!selectedSuggestion.value) return false
  // 所有记录都允许编辑属性，编辑后审核通过时会一起导入图谱
  return true
})

// 判断当前选中的任务是否正在被AI处理
const isCurrentTaskProcessing = computed(() => {
  return processingTaskIndices.value.has(selectedReviewIndex.value)
})

// 判断是否是从图谱查询来的实例（没有recordId）
const isFromGraphQuery = computed(() => {
  if (!selectedSuggestion.value) return false
  return !selectedSuggestion.value.recordId || selectedSuggestion.value.recordId === ''
})

// 判断是否是已导入图谱的实例（审核通过）
const isImportedToGraph = computed(() => {
  if (!selectedSuggestion.value) return false
  return selectedSuggestion.value.imported === 1 || selectedSuggestion.value.isFromGraph
})

// 判断是否是可以进行验证性审核的已导入实例
// 条件：有recordId（来自审核系统） + 已导入图谱
const canVerificationReview = computed(() => {
  if (!selectedSuggestion.value) return false
  const hasRecordId = selectedSuggestion.value.recordId != null && selectedSuggestion.value.recordId !== ''
  const imported = selectedSuggestion.value.imported === 1
  return hasRecordId && imported
})

// 删除按钮的提示文字
const getDeleteButtonTitle = computed(() => {
  if (!selectedSuggestion.value) return '删除'
  if (isFromGraphQuery.value) {
    return '从图谱中删除此实例'
  }
  if (isImportedToGraph.value) {
    return '删除此实例（同时从图谱和审核记录中删除）'
  }
  return '删除此审核记录'
})

// 批量审核进度相关计算属性
const totalPendingReviewCount = computed(() => {
  return aiReviewSuggestions.value.filter(s => s.originalReviewStatus === undefined || s.originalReviewStatus === ReviewStatus.PENDING).length
})

const currentBatchReviewCount = computed(() => {
  return aiReviewSuggestions.value.filter(s => {
    const wasPending = s.originalReviewStatus === undefined || s.originalReviewStatus === ReviewStatus.PENDING
    return wasPending && (s.status === 'completed' || s.status === 'error')
  }).length
})

const batchReviewProgressPercentage = computed(() => {
  if (totalPendingReviewCount.value === 0) return 0
  return Math.round((currentBatchReviewCount.value / totalPendingReviewCount.value) * 100)
})

// 监听选中项变化，更新编辑属性数据
watch(selectedSuggestion, (newVal) => {
  if (newVal && newVal.properties) {
    editingPropertiesData.value = { ...newVal.properties }
  } else {
    editingPropertiesData.value = {}
  }
}, { immediate: true })

// 监听visible变化，初始化对话框
watch(() => props.visible, (newVal) => {
  if (newVal) {
    initBatchReviewDialog()
  } else {
    resetDialogState()
  }
})

// 初始化批量更新对话框
const initBatchReviewDialog = () => {
  console.log('初始化批量更新对话框，实例列表:', props.pendingInstances)
  
  // 将实例转换为审核建议列表
  aiReviewSuggestions.value = props.pendingInstances.map(instance => {
    // 如果实例已经有审核状态，则标记为completed
    const hasReviewStatus = instance.reviewStatus !== undefined && instance.reviewStatus !== ReviewStatus.PENDING
    
    // 深拷贝原始属性
    const originalProperties = JSON.parse(JSON.stringify(instance.properties || {}))
    
    return {
      recordId: instance.recordId || instance.id,
      instanceName: instance.name || instance.instanceName,
      description: instance.description,
      properties: JSON.parse(JSON.stringify(instance.properties || {})), // 深拷贝当前属性
      originalProperties: originalProperties, // 保存原始属性用于对比
      originalPropertiesJson: JSON.stringify(originalProperties), // 保存序列化后的字符串，提高对比性能
      status: hasReviewStatus ? 'completed' : 'pending', // pending/reviewing/completed/error
      originalStatus: hasReviewStatus ? 'completed' : 'pending', // 保存原始status，用于判断是否在当前会话中完成审核
      suggestedStatus: hasReviewStatus ? instance.reviewStatus : null,
      suggestedComment: instance.reviewComment || '',
      reviewReason: hasReviewStatus ? '已审核' : '',
      errorMessage: '',
      originalReviewStatus: instance.reviewStatus // 保存原始审核状态
    }
  })

  selectedReviewIndex.value = 0
  batchReviewPrompt.value = ''
}

// 重置对话框状态
const resetDialogState = () => {
  batchReviewPrompt.value = ''
  aiReviewSuggestions.value = []
  isReviewingAll.value = false
  selectedReviewIndex.value = 0
  editingPropertiesData.value = {}
  showBatchReviewPromptInput.value = false
  closeRejectReasonDialog()
  processingTaskIndices.value.clear()
  stopBatchReview.value = false
  canContinueReview.value = false
  searchKeyword.value = ''
}

// 处理搜索输入
const handleSearchInput = () => {
  // 当搜索结果变化时，如果当前选中的项不在过滤结果中，自动选中第一个
  const filtered = filteredSuggestions.value
  if (filtered.length > 0) {
    const isCurrentInFiltered = filtered.some(item => item.originalIndex === selectedReviewIndex.value)
    if (!isCurrentInFiltered) {
      selectedReviewIndex.value = filtered[0].originalIndex
    }
  }
}

// 清空搜索
const clearSearch = () => {
  searchKeyword.value = ''
}

// 键盘导航：处理上下键选择列表项
const handleKeyboardNavigation = (event) => {
  // 如果弹框不可见，不处理
  if (!props.visible) return
  
  // 如果当前焦点在输入框或文本域中，不处理上下键导航
  const activeElement = document.activeElement
  const tagName = activeElement?.tagName?.toLowerCase()
  if (tagName === 'input' || tagName === 'textarea') {
    return
  }
  
  // 如果没有过滤后的列表项，不处理
  if (filteredSuggestions.value.length === 0) return
  
  if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
    event.preventDefault()
    
    // 找到当前选中项在过滤列表中的位置
    const currentFilteredIndex = filteredSuggestions.value.findIndex(
      item => item.originalIndex === selectedReviewIndex.value
    )
    
    let newFilteredIndex
    if (event.key === 'ArrowUp') {
      // 上键：选择上一个，如果已经是第一个则循环到最后一个
      newFilteredIndex = currentFilteredIndex <= 0 
        ? filteredSuggestions.value.length - 1 
        : currentFilteredIndex - 1
    } else {
      // 下键：选择下一个，如果已经是最后一个则循环到第一个
      newFilteredIndex = currentFilteredIndex >= filteredSuggestions.value.length - 1 
        ? 0 
        : currentFilteredIndex + 1
    }
    
    // 更新选中的原始索引
    selectedReviewIndex.value = filteredSuggestions.value[newFilteredIndex].originalIndex
    
    // 滚动到选中项可见
    scrollToSelectedItem()
  }
}

// 滚动到选中的列表项
const scrollToSelectedItem = () => {
  setTimeout(() => {
    const container = document.querySelector('.suggestions-container')
    const selectedItem = document.querySelector('.suggestion-item.selected')
    if (container && selectedItem) {
      const containerRect = container.getBoundingClientRect()
      const itemRect = selectedItem.getBoundingClientRect()
      
      // 如果选中项在容器上方
      if (itemRect.top < containerRect.top) {
        selectedItem.scrollIntoView({ block: 'start', behavior: 'smooth' })
      }
      // 如果选中项在容器下方
      else if (itemRect.bottom > containerRect.bottom) {
        selectedItem.scrollIntoView({ block: 'end', behavior: 'smooth' })
      }
    }
  }, 0)
}

// 组件挂载时添加键盘事件监听
onMounted(() => {
  document.addEventListener('keydown', handleKeyboardNavigation)
})

// 组件卸载时移除键盘事件监听
onUnmounted(() => {
  document.removeEventListener('keydown', handleKeyboardNavigation)
})

// ========== 添加、生成、刷新功能 ==========

// 显示添加实例对话框
const showAddInstanceDialogFn = () => {
  newInstanceName.value = ''
  showAddInstanceDialog.value = true
}

// 关闭添加实例对话框
const closeAddInstanceDialog = () => {
  showAddInstanceDialog.value = false
  newInstanceName.value = ''
}

// 处理添加实例
const handleAddInstance = async () => {
  const name = newInstanceName.value.trim()
  
  if (!props.className) {
    alert('类名不能为空')
    return
  }
  
  if (!name) {
    alert('实例名称不能为空')
    return
  }
  
  addingInstance.value = true
  try {
    const result = await manualAddInstance(props.className, name, null, true, null)
    
    alert(`实例添加成功！\n\n实例名称: ${result.name}\n描述: ${result.description || '无'}`)
    
    closeAddInstanceDialog()
    
    // 刷新列表
    await handleRefreshInstances()
  } catch (error) {
    alert(`添加实例失败：${error.message}`)
  } finally {
    addingInstance.value = false
  }
}

// 处理生成实例
const handleGenerateInstances = async () => {
  if (!props.className) {
    alert('类名不能为空')
    return
  }
  
  const targetCountStr = prompt('请输入要生成的实例数量：', '10')
  
  if (targetCountStr === null) {
    return
  }
  
  const targetCount = parseInt(targetCountStr)
  if (isNaN(targetCount) || targetCount < 1) {
    alert('请输入有效的数量（至少为1）')
    return
  }
  
  generatingInstances.value = true
  try {
    const result = await batchGenerateInstances(
      [props.className],
      targetCount,
      true,  // incremental
      false, // autoImport
      null   // dataSourceId
    )
    
    if (result && result.length > 0) {
      const generationResult = result[0]
      let message = `实例生成成功！\n\n`
      message += `类名: ${props.className}\n`
      message += `生成数量: ${generationResult.generatedCount || 0}\n`
      if (generationResult.outputFile) {
        message += `批次号: ${generationResult.outputFile}\n`
      }
      message += `\n生成的实例已进入审核状态。`
      alert(message)
      
      // 刷新列表
      await handleRefreshInstances()
    } else {
      alert('生成实例完成，但未返回详细结果')
    }
  } catch (error) {
    alert(`生成实例失败：${error.message}`)
  } finally {
    generatingInstances.value = false
  }
}

// 处理刷新实例列表
const handleRefreshInstances = async () => {
  if (!props.className) {
    return
  }
  
  refreshingInstances.value = true
  try {
    const data = await getInstancesByClass(props.className)
    const instances = data || []
    
    // 重新初始化审核建议列表
    aiReviewSuggestions.value = instances.map(instance => {
      const hasReviewStatus = instance.reviewStatus !== undefined && instance.reviewStatus !== ReviewStatus.PENDING
      const originalProperties = JSON.parse(JSON.stringify(instance.properties || {}))
      
      return {
        recordId: instance.recordId || instance.id,
        instanceName: instance.name || instance.instanceName,
        description: instance.description,
        properties: JSON.parse(JSON.stringify(instance.properties || {})),
        originalProperties: originalProperties,
        originalPropertiesJson: JSON.stringify(originalProperties),
        status: hasReviewStatus ? 'completed' : 'pending',
        originalStatus: hasReviewStatus ? 'completed' : 'pending',
        suggestedStatus: hasReviewStatus ? instance.reviewStatus : null,
        suggestedComment: instance.reviewComment || '',
        reviewReason: hasReviewStatus ? '已审核' : '',
        errorMessage: '',
        originalReviewStatus: instance.reviewStatus,
        imported: instance.imported
      }
    })
    
    // 重置选中索引
    if (aiReviewSuggestions.value.length > 0) {
      selectedReviewIndex.value = 0
    }
    
    // 清空搜索
    searchKeyword.value = ''
  } catch (error) {
    console.error('刷新实例列表失败:', error)
    alert('刷新实例列表失败: ' + error.message)
  } finally {
    refreshingInstances.value = false
  }
}

// 显示批量审核提示词对话框
const showBatchReviewPromptDialog = () => {
  showBatchReviewPromptInput.value = true
}

// 关闭批量审核提示词对话框
const closeBatchReviewPromptDialog = () => {
  showBatchReviewPromptInput.value = false
}

// 确认并开始批量审核
const confirmBatchReview = () => {
  closeBatchReviewPromptDialog()
  startBatchReview()
}

// 停止批量审核
const handleStopBatchReview = () => {
  stopBatchReview.value = true
  canContinueReview.value = true
  console.log('批量审核已停止')
}

// 继续批量审核
const handleContinueBatchReview = () => {
  stopBatchReview.value = false
  canContinueReview.value = false
  startBatchReview()
}

// 开始批量审核（使用线程池模式，每完成一个任务追加一个新任务）
const startBatchReview = async () => {
  // 只对待审核状态的记录进行AI审核
  const pendingSuggestions = aiReviewSuggestions.value
    .map((suggestion, index) => ({ suggestion, index }))
    .filter(({ suggestion }) => suggestion.status === 'pending')

  if (pendingSuggestions.length === 0) {
    alert('没有待审核的记录')
    return
  }

  isReviewingAll.value = true
  stopBatchReview.value = false

  try {
    // 线程池配置：最大并发数
    const concurrencyLimit = 5
    
    // 待处理队列（使用索引队列）
    const pendingQueue = [...pendingSuggestions]
    let queueIndex = 0
    
    // 已完成计数
    let completedCount = 0
    const totalCount = pendingQueue.length
    
    // 工作线程函数：处理一个任务，完成后自动获取下一个任务
    const worker = async () => {
      while (queueIndex < pendingQueue.length && !stopBatchReview.value) {
        // 获取下一个待处理的任务
        const currentTask = pendingQueue[queueIndex]
        queueIndex++
        
        const { suggestion, index } = currentTask
        
        // 检查是否被停止
        if (stopBatchReview.value) {
          console.log('检测到停止信号，工作线程退出')
          break
        }
        
        // 实时检测：如果该记录已经被手工审核（状态不再是pending），则跳过
        if (aiReviewSuggestions.value[index].status !== 'pending') {
          console.log(`跳过索引 ${index}：已被手工审核，当前状态为 ${aiReviewSuggestions.value[index].status}`)
          completedCount++
          continue
        }
        
        // 标记为正在处理
        processingTaskIndices.value.add(index)
        
        try {
          // 执行审核
          await reviewSingleRecord(index)
          completedCount++
          console.log(`进度：${completedCount}/${totalCount} - 索引 ${index} 审核完成`)
        } catch (error) {
          completedCount++
          console.error(`索引 ${index} 审核失败:`, error)
        } finally {
          // 移除处理中标记
          processingTaskIndices.value.delete(index)
        }
      }
    }
    
    // 启动线程池：创建 concurrencyLimit 个并发工作线程
    const workers = []
    const actualConcurrency = Math.min(concurrencyLimit, pendingQueue.length)
    
    for (let i = 0; i < actualConcurrency; i++) {
      workers.push(worker())
    }
    
    // 等待所有工作线程完成
    await Promise.all(workers)
    
    if (stopBatchReview.value) {
      console.log('批量AI审核已停止')
    } else {
      console.log('批量AI审核完成')
      canContinueReview.value = false
    }
  } catch (error) {
    console.error('批量AI审核失败:', error)
    alert('批量AI审核过程中发生错误')
  } finally {
    if (!stopBatchReview.value) {
      isReviewingAll.value = false
    }
    processingTaskIndices.value.clear()
  }
}

// 审核单个记录
const reviewSingleRecord = async (index) => {
  const suggestion = aiReviewSuggestions.value[index]
  if (!suggestion) {
    return
  }

  // 如果正在审核中，跳过
  if (suggestion.status === 'reviewing') {
    return
  }

  // 设置为审核中状态
  suggestion.status = 'reviewing'
  suggestion.errorMessage = ''

  try {
    // 响应拦截器已经处理过，直接返回的就是data部分
    // 支持两种模式：有recordId从审核记录查询，无recordId从图谱直接查询
    const result = await singleNodeReviewByAI({
      className: props.className,
      recordId: suggestion.recordId || '',
      instanceName: suggestion.instanceName,
      additionalPrompt: batchReviewPrompt.value
    })

    if (result) {
      // 审核成功，更新建议
      suggestion.status = 'completed'
      suggestion.suggestedStatus = result.suggestedStatus
      suggestion.suggestedComment = result.suggestedComment || ''
      suggestion.reviewReason = result.reviewReason || ''
    } else {
      // 审核失败
      suggestion.status = 'error'
      suggestion.errorMessage = '审核失败，未返回结果'
    }
  } catch (error) {
    console.error(`审核记录 ${suggestion.recordId} 失败:`, error)
    suggestion.status = 'error'
    suggestion.errorMessage = error.message || '网络错误'
  }
}

// 重新使用AI审核（针对已完成审核的记录）
const reReviewByAI = async (index) => {
  const suggestion = aiReviewSuggestions.value[index]
  if (!suggestion) {
    return
  }

  // 如果该记录正在被AI处理，不允许重新审核
  if (processingTaskIndices.value.has(index)) {
    alert('该任务正在被AI审核中，请等待处理完成')
    return
  }

  // 重置状态为pending，然后调用AI审核
  suggestion.status = 'pending'
  suggestion.suggestedStatus = null
  suggestion.suggestedComment = ''
  suggestion.reviewReason = ''
  suggestion.errorMessage = ''
  
  // 调用AI审核
  await reviewSingleRecord(index)
}

// 手动审核记录
const manualReviewRecord = (index, status) => {
  const suggestion = aiReviewSuggestions.value[index]
  if (!suggestion) {
    return
  }

  if (status === ReviewStatus.REJECTED) {
    showRejectReasonInput((reason) => {
      suggestion.status = 'completed'
      suggestion.suggestedStatus = ReviewStatus.REJECTED
      suggestion.suggestedComment = reason
      suggestion.reviewReason = '用户手动审核拒绝'
    })
  } else {
    suggestion.status = 'completed'
    suggestion.suggestedStatus = ReviewStatus.APPROVED
    suggestion.suggestedComment = '手动审核通过'
    suggestion.reviewReason = '用户手动审核，未使用AI辅助'
  }
}

// 切换审核状态
const toggleReviewStatus = (suggestion) => {
  // 如果任务正在被AI处理，不允许手动修改
  if (isCurrentTaskProcessing.value) {
    alert('该任务正在被AI审核中，请等待处理完成后再手动修改')
    return
  }
  
  if (suggestion.suggestedStatus === ReviewStatus.APPROVED) {
    showRejectReasonInput((reason) => {
      suggestion.suggestedStatus = ReviewStatus.REJECTED
      suggestion.suggestedComment = reason
    }, suggestion.suggestedComment || '')
  } else {
    suggestion.suggestedStatus = ReviewStatus.APPROVED
    if (suggestion.suggestedComment === '手动审核拒绝' || suggestion.reviewReason === '用户手动审核拒绝') {
      suggestion.suggestedComment = '手动审核通过'
    }
  }
}

// 提交批量更新
const handleSubmitBatchUpdate = async () => {
  // 1. 收集需要更新属性的记录 - 使用保存的原始属性进行对比
  const propertyChangedSuggestions = []
  const pendingPropertyChangedSuggestions = [] // 有属性变更但未审核通过的记录
  
  for (const suggestion of aiReviewSuggestions.value) {
    const currentPropsJson = JSON.stringify(suggestion.properties || {})
    
    // 检查属性是否有变化
    if (currentPropsJson !== suggestion.originalPropertiesJson) {
      // 只有审核通过的记录才能更新属性到图谱
      if (suggestion.suggestedStatus !== ReviewStatus.APPROVED) {
        console.warn(`记录 ${suggestion.recordId} 的属性有变化，但未审核通过，跳过属性更新`)
        pendingPropertyChangedSuggestions.push(suggestion)
        continue
      }
      
      console.log(`检测到记录 ${suggestion.recordId} 的属性有变化（已审核通过）`)
      console.log('原始:', suggestion.originalPropertiesJson)
      console.log('当前:', currentPropsJson)
      propertyChangedSuggestions.push(suggestion)
    }
  }
  
  // 2. 收集审核状态发生变化的记录
  const reviewChangedSuggestions = aiReviewSuggestions.value.filter(s => {
    // 情况1：原本是待审核(pending)，在当前会话中完成了审核(completed)
    if (s.originalStatus === 'pending' && s.status === 'completed') {
      console.log(`检测到记录 ${s.recordId} 在当前会话中完成审核: ${s.suggestedStatus}`)
      return true
    }
    
    // 情况2：原本已审核(completed)，用户修改了审核状态
    if (s.originalStatus === 'completed' && s.suggestedStatus !== s.originalReviewStatus) {
      console.log(`检测到记录 ${s.recordId} 的审核状态被修改: ${s.originalReviewStatus} -> ${s.suggestedStatus}`)
      return true
    }
    
    // 其他情况：原本已审核且未修改，或原本待审核但未完成审核
    return false
  })
  
  // 3. 检查是否有任何变更
  console.log(`属性变更记录数: ${propertyChangedSuggestions.length}`)
  console.log(`审核变更记录数: ${reviewChangedSuggestions.length}`)
  console.log(`未审核但有属性变更记录数: ${pendingPropertyChangedSuggestions.length}`)
  
  if (propertyChangedSuggestions.length === 0 && reviewChangedSuggestions.length === 0) {
    if (pendingPropertyChangedSuggestions.length > 0) {
      alert(`有 ${pendingPropertyChangedSuggestions.length} 条记录的属性已编辑但未审核通过，请先审核通过后再提交更新。`)
    } else {
      alert('没有需要更新的内容')
    }
    return
  }
  
  // 4. 构建确认消息
  let confirmMsg = `即将更新记录`
  
  if (propertyChangedSuggestions.length > 0) {
    confirmMsg += `\n属性修改: ${propertyChangedSuggestions.length} 条`
  }
  
  if (reviewChangedSuggestions.length > 0) {
    confirmMsg += `\n审核变更: ${reviewChangedSuggestions.length} 条（通过: ${reviewChangedSuggestions.filter(s => s.suggestedStatus === ReviewStatus.APPROVED).length}，拒绝: ${reviewChangedSuggestions.filter(s => s.suggestedStatus === ReviewStatus.REJECTED).length}）`
  }
  
  // 提示用户有未审核的属性变更
  if (pendingPropertyChangedSuggestions.length > 0) {
    confirmMsg += `\n\n⚠️ 注意：有 ${pendingPropertyChangedSuggestions.length} 条记录的属性已编辑但未审核通过，这些属性变更不会被保存。`
  }
  
  confirmMsg += `\n\n是否确认更新？`

  if (!confirm(confirmMsg)) {
    return
  }

  submittingBatchReview.value = true

  try {
    console.log('===== 开始批量更新 =====')
    console.log(`总记录数: ${aiReviewSuggestions.value.length}`)
    console.log(`需要更新属性的记录:`, propertyChangedSuggestions.map(s => s.recordId))
    console.log(`需要更新审核状态的记录:`, reviewChangedSuggestions.map(s => s.recordId))
    
    // 5. 先提交审核状态变化（确保数据先导入图谱数据库）
    for (const suggestion of reviewChangedSuggestions) {
      console.log(`正在提交记录 ${suggestion.recordId} 的审核结果: ${suggestion.suggestedStatus}...`)
      await reviewNodeInstances({
        recordIds: [suggestion.recordId],
        reviewStatus: suggestion.suggestedStatus,
        reviewComment: suggestion.suggestedComment,
        reviewer: '管理员'
      })
      console.log(`✓ 记录 ${suggestion.recordId} 的审核状态提交完成`)
    }

    // 6. 再更新属性（此时数据已在图谱中）
    for (const suggestion of propertyChangedSuggestions) {
      console.log(`正在更新记录 ${suggestion.recordId} 的属性...`)
      await updateNodeInstanceProperties(
        props.className,
        suggestion.instanceName,
        suggestion.properties
      )
      console.log(`✓ 记录 ${suggestion.recordId} 的属性更新完成`)
    }
    
    console.log('===== 批量更新完成 =====')

    // 7. 成功提示
    let successMsg = `批量更新成功！`
    if (propertyChangedSuggestions.length > 0) {
      successMsg += `\n属性修改: ${propertyChangedSuggestions.length} 条`
    }
    if (reviewChangedSuggestions.length > 0) {
      successMsg += `\n审核变更: ${reviewChangedSuggestions.length} 条（通过: ${reviewChangedSuggestions.filter(s => s.suggestedStatus === ReviewStatus.APPROVED).length}，拒绝: ${reviewChangedSuggestions.filter(s => s.suggestedStatus === ReviewStatus.REJECTED).length}）`
    }
    
    alert(successMsg)
    emit('success')
    handleClose()
  } catch (error) {
    console.error('批量更新失败:', error)
    alert('批量更新失败: ' + error.message)
  } finally {
    submittingBatchReview.value = false
  }
}

// 关闭对话框
const handleClose = () => {
  if (isReviewingAll.value) {
    if (!confirm('AI审核正在进行中，确定要关闭吗？')) {
      return
    }
  }
  emit('close')
}

// 拒绝原因相关方法
const showRejectReasonInput = (callback, defaultValue = '') => {
  rejectReasonInput.value = defaultValue
  rejectReasonCallback.value = callback
  showRejectReasonDialog.value = true
}

const confirmRejectReason = () => {
  if (!rejectReasonInput.value.trim()) {
    alert('拒绝审核必须填写原因')
    return
  }

  if (rejectReasonCallback.value) {
    rejectReasonCallback.value(rejectReasonInput.value.trim())
  }

  closeRejectReasonDialog()
}

const closeRejectReasonDialog = () => {
  showRejectReasonDialog.value = false
  rejectReasonInput.value = ''
  rejectReasonCallback.value = null
}

// 属性编辑相关方法
const addNewProperty = () => {
  // 检查是否有选中的记录
  if (!canEditProperties.value) {
    alert('请先选中一条记录')
    return
  }
  
  const newKey = prompt('请输入新属性名称:')
  if (newKey && newKey.trim()) {
    const trimmedKey = newKey.trim()
    if (editingPropertiesData.value[trimmedKey] !== undefined) {
      alert('该属性已存在')
      return
    }
    editingPropertiesData.value[trimmedKey] = ''
    // 同步更新到suggestion
    if (selectedSuggestion.value) {
      selectedSuggestion.value.properties = { ...editingPropertiesData.value }
    }
  }
}

const deleteProperty = (key) => {
  // 检查是否有选中的记录
  if (!canEditProperties.value) {
    alert('请先选中一条记录')
    return
  }
  
  if (confirm(`确定要删除属性 "${key}" 吗？`)) {
    delete editingPropertiesData.value[key]
    // 同步更新到suggestion
    if (selectedSuggestion.value) {
      selectedSuggestion.value.properties = { ...editingPropertiesData.value }
    }
  }
}

// 监听属性编辑变化，同步到suggestion
watch(editingPropertiesData, (newVal) => {
  if (selectedSuggestion.value) {
    selectedSuggestion.value.properties = { ...newVal }
  }
}, { deep: true })

// 删除实例（区分审核通过和未审核通过的不同删除逻辑）
const handleDeleteInstance = async () => {
  if (!selectedSuggestion.value) {
    return
  }
  
  const suggestion = selectedSuggestion.value
  const hasRecordId = suggestion.recordId && suggestion.recordId !== ''
  const isImported = suggestion.imported === 1 || suggestion.isFromGraph
  
  // 构建确认消息
  let confirmMsg = ''
  if (!hasRecordId) {
    // 情况1：直接从图谱查询的实例（没有recordId），只删除图谱数据
    confirmMsg = `确定要从图谱中删除该实例吗？\n\n实例名称: ${suggestion.instanceName}\n\n此操作不可恢复！`
  } else if (isImported) {
    // 情况2：已审核通过的实例（有recordId且已导入），删除图谱数据和审核记录
    confirmMsg = `确定要删除该实例吗？\n\n实例名称: ${suggestion.instanceName}\n\n该实例已审核通过并导入图谱，删除后将同时从图谱数据库和审核记录中移除。\n\n此操作不可恢复！`
  } else {
    // 情况3：未审核通过的实例（有recordId但未导入），只删除审核记录
    confirmMsg = `确定要删除该审核记录吗？\n\n实例名称: ${suggestion.instanceName}\n\n该记录尚未审核通过，删除后仅从审核记录中移除。\n\n此操作不可恢复！`
  }
  
  if (!confirm(confirmMsg)) {
    return
  }
  
  try {
    if (!hasRecordId) {
      // 情况1：直接从图谱查询的实例，调用删除图谱API
      await deleteInstance(props.className, suggestion.instanceName, true)
    } else {
      // 情况2和3：有recordId的实例，调用删除生成记录API
      await deleteGenerationRecord({
        recordId: suggestion.recordId,
        recordType: 'node',
        deleteFromGraph: isImported // 只有已导入的才需要从图谱删除
      })
    }
    
    // 删除成功，从列表中移除
    const deletedIndex = selectedReviewIndex.value
    aiReviewSuggestions.value.splice(deletedIndex, 1)
    
    // 调整选中索引
    if (aiReviewSuggestions.value.length > 0) {
      if (deletedIndex >= aiReviewSuggestions.value.length) {
        selectedReviewIndex.value = aiReviewSuggestions.value.length - 1
      }
      // 否则保持当前索引，会自动选中下一个
    } else {
      selectedReviewIndex.value = 0
    }
    
    // alert('删除成功！')
  } catch (error) {
    console.error('删除实例失败:', error)
    alert('删除失败: ' + (error.message || '未知错误'))
  }
}

// 工具方法
const getSuggestionStatusClass = (suggestion) => {
  if (suggestion.status === 'pending') return 'status-pending'
  if (suggestion.status === 'reviewing') return 'status-reviewing'
  if (suggestion.status === 'error') return 'status-error'
  if (suggestion.status === 'completed') {
    return suggestion.suggestedStatus === ReviewStatus.APPROVED ? 'status-approved' : 'status-rejected'
  }
  return ''
}

const getSuggestionStatusText = (suggestion) => {
  if (suggestion.status === 'pending') return '待审核'
  if (suggestion.status === 'reviewing') return '审核中'
  if (suggestion.status === 'error') return '失败'
  if (suggestion.status === 'completed') {
    return suggestion.suggestedStatus === ReviewStatus.APPROVED ? '通过' : '拒绝'
  }
  return ''
}

const getReviewStatusClass = (status) => {
  if (status === ReviewStatus.APPROVED) return 'status-approved'
  if (status === ReviewStatus.REJECTED) return 'status-rejected'
  return 'status-pending'
}

const getReviewStatusText = (status) => {
  if (status === ReviewStatus.APPROVED) return '✅ 通过'
  if (status === ReviewStatus.REJECTED) return '❌ 拒绝'
  return '⏸ 待定'
}

// ========== 知识溯源功能 ==========

// 显示知识溯源对话框
const showProvenanceDialog = () => {
  if (!selectedSuggestion.value) {
    alert('请先选择一条记录')
    return
  }
  showProvenanceDialogVisible.value = true
}

// 关闭知识溯源对话框
const closeProvenanceDialog = () => {
  showProvenanceDialogVisible.value = false
}

// 保存溯源后的回调
const onProvenanceSaved = () => {
  console.log('溯源记录已保存')
}
</script>

<style scoped>
/* 对话框遮罩层 */
.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10000;
  backdrop-filter: blur(2px);
}

.dialog-content {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
  display: flex;
  flex-direction: column;
  max-height: 90vh;
  overflow: hidden;
}

/* 批量审核对话框 */
.batch-review-dialog {
  width: 95%;
  max-width: 1400px;
}

.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  border-bottom: 1px solid #e0e0e0;
  background: linear-gradient(to right, #f8f9fa, #ffffff);
}

.dialog-header h3 {
  margin: 0;
  font-size: 20px;
  color: #333;
  font-weight: 600;
}

/* 头部操作按钮 */
.header-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
  margin-right: 16px;
}

.header-action-btn {
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.header-action-btn.add-btn {
  background: #3498db;
  color: white;
}

.header-action-btn.add-btn:hover:not(:disabled) {
  background: #2980b9;
}

.header-action-btn.generate-btn {
  background: #27ae60;
  color: white;
}

.header-action-btn.generate-btn:hover:not(:disabled) {
  background: #229954;
}

.header-action-btn.refresh-btn {
  background: #9b59b6;
  color: white;
}

.header-action-btn.refresh-btn:hover:not(:disabled) {
  background: #8e44ad;
}

.header-action-btn:disabled {
  background: #95a5a6;
  cursor: not-allowed;
  opacity: 0.7;
}

.dialog-close-btn {
  background: none;
  border: none;
  font-size: 24px;
  color: #999;
  cursor: pointer;
  padding: 0;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
  transition: all 0.2s;
}

.dialog-close-btn:hover {
  background: #f0f0f0;
  color: #333;
}


/* 主内容区：左右分栏 */
.batch-review-main-content {
  display: flex;
  flex: 1;
  overflow: hidden;
  min-height: 500px;
}

/* 左侧：记录列表 */
.review-suggestions-list {
  width: 35%;
  border-right: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
  background: #fafafa;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid #e0e0e0;
  background: white;
}

.list-header h4 {
  margin: 0;
  font-size: 16px;
  color: #333;
  font-weight: 600;
}

.batch-review-btn {
  padding: 6px 14px;
  background: #2196F3;
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.batch-review-btn:hover:not(:disabled) {
  background: #0b7dda;
  box-shadow: 0 2px 6px rgba(33, 150, 243, 0.3);
}

.batch-review-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}

.batch-review-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.stop-review-btn {
  padding: 6px 12px;
  background: #ff9800;
  color: white;
  border: none;
  border-radius: 4px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.stop-review-btn:hover {
  background: #f57c00;
  box-shadow: 0 2px 6px rgba(255, 152, 0, 0.3);
}

.continue-review-btn {
  padding: 6px 12px;
  background: #4CAF50;
  color: white;
  border: none;
  border-radius: 4px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.continue-review-btn:hover {
  background: #45a049;
  box-shadow: 0 2px 6px rgba(76, 175, 80, 0.3);
}

.processing-tip {
  margin-left: 8px;
  font-size: 12px;
  color: #ff9800;
  font-weight: 500;
}

.processing-tip-inline {
  display: block;
  margin-top: 8px;
  font-size: 12px;
  color: #ff9800;
  font-weight: 500;
}

.graph-tip-inline {
  display: inline-block;
  margin-left: 8px;
  font-size: 12px;
  color: #9e9e9e;
  font-style: italic;
}

.status-display {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 13px;
  font-weight: 500;
}

.status-display.status-approved {
  background: #e8f5e9;
  color: #2e7d32;
}

.status-display.status-rejected {
  background: #ffebee;
  color: #c62828;
}

.status-display.status-pending {
  background: #fff3e0;
  color: #ef6c00;
}

.review-progress-bar {
  padding: 12px 16px;
  background: #e3f2fd;
  border-bottom: 1px solid #90caf9;
}

.progress-text {
  display: block;
  font-size: 13px;
  color: #1976d2;
  font-weight: 500;
  margin-bottom: 8px;
}

.progress-bar-container {
  width: 100%;
  height: 6px;
  background: #bbdefb;
  border-radius: 3px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: linear-gradient(to right, #2196F3, #1976d2);
  transition: width 0.3s ease;
}

/* 搜索框 */
.search-box {
  padding: 10px 12px;
  background: white;
  border-bottom: 1px solid #e0e0e0;
  position: relative;
  display: flex;
  align-items: center;
}

.search-input {
  width: 100%;
  padding: 8px 32px 8px 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 13px;
  transition: all 0.2s;
  background: #f8f9fa;
}

.search-input:focus {
  outline: none;
  border-color: #4CAF50;
  background: white;
  box-shadow: 0 0 0 3px rgba(76, 175, 80, 0.1);
}

.search-input::placeholder {
  color: #999;
}

.clear-search-btn {
  position: absolute;
  right: 20px;
  top: 50%;
  transform: translateY(-50%);
  background: #e0e0e0;
  border: none;
  border-radius: 50%;
  width: 20px;
  height: 20px;
  font-size: 12px;
  color: #666;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.clear-search-btn:hover {
  background: #bdbdbd;
  color: #333;
}

.suggestions-container {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.suggestion-item {
  padding: 8px;
  margin-bottom: 4px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  background: white;
}

.suggestion-item:hover {
  border-color: #4CAF50;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.suggestion-item.selected {
  border-color: #4CAF50;
  background: #f0f8f0;
  box-shadow: 0 2px 8px rgba(76, 175, 80, 0.2);
}

.suggestion-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.suggestion-index {
  font-weight: 600;
  color: #666;
  font-size: 12px;
}

.suggestion-status-badge {
  padding: 3px 8px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.status-pending {
  background: #e0e0e0;
  color: #666;
}

.status-reviewing {
  background: #2196F3;
  color: white;
  animation: pulse 1.5s infinite;
}

.status-completed,
.status-approved {
  background: #4CAF50;
  color: white;
}

.status-rejected {
  background: #f44336;
  color: white;
}

.status-error {
  background: #ff9800;
  color: white;
}

.suggestion-relation {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.suggestion-name {
  font-weight: 500;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 120px;
}

.suggestion-arrow {
  color: #999;
  font-size: 16px;
}

.suggestion-loading,
.suggestion-error {
  margin-top: 6px;
  font-size: 12px;
  color: #666;
  display: flex;
  align-items: center;
  gap: 4px;
}

.suggestion-error {
  color: #f44336;
}

.loading-spinner {
  animation: rotate 2s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 右侧：详情面板 */
.review-detail-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
  background: white;
}

.review-detail-content {
  padding: 6px 8px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 2px solid #4CAF50;
}

.review-detail-content h4 {
  margin: 0;
  font-size: 16px;
  color: #333;
  font-weight: 600;
}

.header-actions-group {
  display: flex;
  gap: 8px;
  align-items: center;
}

.provenance-btn {
  padding: 6px 12px;
  background: linear-gradient(to right, #667eea, #764ba2);
  color: white;
  border: none;
  border-radius: 4px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 4px;
}

.provenance-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.4);
}

.delete-graph-instance-btn {
  padding: 6px 12px;
  background: #f44336;
  color: white;
  border: none;
  border-radius: 4px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 4px;
}

.delete-graph-instance-btn:hover {
  background: #da190b;
  box-shadow: 0 2px 6px rgba(244, 67, 54, 0.3);
}

.detail-section {
  margin-bottom: 8px;
}

.detail-section h5 {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #555;
  font-weight: 600;
}

.detail-row {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
  gap: 12px;
}

.detail-label {
  font-weight: 500;
  color: #666;
  min-width: 80px;
}

.detail-value {
  color: #333;
  flex: 1;
  word-break: break-word;
}

/* AI审核结果区域 */
.ai-review-section {
  font-size:12px;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e0e0e0;
}

.ai-review-status,
.ai-review-comment,
.ai-review-reason {
  margin-bottom: 12px;
}

.ai-review-status label,
.ai-review-comment label,
.ai-review-reason label {
  display: block;
  margin-bottom: 6px;
  font-weight: 500;
  color: #555;
  font-size: 13px;
}

.status-toggle-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.status-toggle-btn.status-approved {
  background: #4CAF50;
  color: white;
}

.status-toggle-btn.status-approved:hover:not(:disabled) {
  background: #45a049;
}

.status-toggle-btn.status-rejected {
  background: #f44336;
  color: white;
}

.status-toggle-btn.status-rejected:hover:not(:disabled) {
  background: #da190b;
}

.status-toggle-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.comment-text,
.reason-text {
  padding: 5px 6px;
  background: white;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  font-size: 13px;
  line-height: 1.6;
  color: #333;
}

/* 手动审核区域 */
.manual-review-section {
  padding: 16px;
  background: #fff8e1;
  border-radius: 8px;
  border: 1px solid #ffc107;
}

/* 图谱查询提示 */
.graph-query-tip {
  padding: 12px;
  background: #e3f2fd;
  border: 1px solid #2196F3;
  border-radius: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.graph-query-tip .tip-icon {
  font-size: 18px;
  flex-shrink: 0;
}

.graph-query-tip .tip-text {
  font-size: 13px;
  color: #0d47a1;
  line-height: 1.5;
}

/* 验证性审核提示 */
.verification-review-tip {
  padding: 12px;
  background: #fff3e0;
  border: 1px solid #ff9800;
  border-radius: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.verification-review-tip .tip-icon {
  font-size: 18px;
  flex-shrink: 0;
}

.verification-review-tip .tip-text {
  font-size: 13px;
  color: #e65100;
  line-height: 1.5;
}

.verification-review-section {
  margin-top: 12px;
}

.manual-review-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.ai-review-btn-small,
.approve-btn-small,
.reject-btn-small {
  padding: 8px 16px;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.ai-review-btn-small {
  background: #2196F3;
  color: white;
}

.ai-review-btn-small:hover:not(:disabled) {
  background: #0b7dda;
}

.ai-review-btn-small:disabled {
  background: #ccc;
  cursor: not-allowed;
  opacity: 0.6;
}

.re-review-btn {
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  background: #FF9800;
  color: white;
  margin-left: 8px;
}

.re-review-btn:hover:not(:disabled) {
  background: #F57C00;
}

.re-review-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
  opacity: 0.6;
}

.approve-btn-small {
  background: #4CAF50;
  color: white;
}

.approve-btn-small:hover:not(:disabled) {
  background: #45a049;
}

.approve-btn-small:disabled {
  background: #ccc;
  cursor: not-allowed;
  opacity: 0.6;
}

.reject-btn-small {
  background: #f44336;
  color: white;
}

.reject-btn-small:hover:not(:disabled) {
  background: #da190b;
}

.reject-btn-small:disabled {
  background: #ccc;
  cursor: not-allowed;
  opacity: 0.6;
}

/* 属性编辑区域 */
.properties-edit-section {
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e0e0e0;
}

.properties-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.properties-header h4 {
  margin: 0;
  font-size: 14px;
  color: #555;
  font-weight: 600;
  padding: 0;
  border: none;
}

.property-disabled-tip {
  margin-bottom: 12px;
  padding: 10px 12px;
  background: #fff3cd;
  border: 1px solid #ffc107;
  border-radius: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.property-edit-tip {
  margin-bottom: 12px;
  padding: 10px 12px;
  background: #e3f2fd;
  border: 1px solid #2196F3;
  border-radius: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.property-edit-tip .tip-text {
  color: #1565c0;
}

.tip-icon {
  font-size: 16px;
  flex-shrink: 0;
}

.tip-text {
  font-size: 12px;
  color: #856404;
  line-height: 1.5;
}

.properties-list {
  margin-bottom: 12px;
}

.property-field {
  display: flex;
  align-items: flex-start;
  margin-bottom: 10px;
  padding: 8px;
  background: white;
  border: 1px solid #dee2e6;
  border-radius: 4px;
  gap: 10px;
}

.property-label {
  font-size: 12px;
  font-weight: 500;
  color: #555;
  min-width: 80px;
  flex-shrink: 0;
  padding-top: 4px;
}

.property-value-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 5px;
}

.property-value-input {
  flex: 1;
  padding: 5px 6px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
  box-sizing: border-box;
  resize: vertical;
  font-family: inherit;
  min-height: 30px;
}

.property-value-input:focus {
  outline: none;
  border-color: #4CAF50;
}

.property-value-input:disabled {
  background: #f5f5f5;
  color: #999;
  cursor: not-allowed;
  border-color: #e0e0e0;
}

.delete-btn-small {
  background: #f44336;
  color: white;
  border: none;
  border-radius: 4px;
  width: 24px;
  height: 24px;
  cursor: pointer;
  font-size: 16px;
  line-height: 1;
  transition: all 0.2s;
  flex-shrink: 0;
}

.delete-btn-small:hover:not(:disabled) {
  background: #da190b;
}

.delete-btn-small:disabled {
  background: #ccc;
  cursor: not-allowed;
  opacity: 0.6;
}

.empty-properties-message {
  padding: 20px;
  text-align: center;
  color: #999;
  font-size: 13px;
  background: white;
  border: 1px dashed #ddd;
  border-radius: 4px;
}

.add-property-btn {
  width: 100%;
  padding: 8px;
  background: white;
  border: 1px dashed #4CAF50;
  border-radius: 4px;
  color: #4CAF50;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.add-property-btn:hover:not(:disabled) {
  background: #f0f8f0;
  border-style: solid;
}

.add-property-btn:disabled {
  background: #f5f5f5;
  border-color: #ccc;
  color: #999;
  cursor: not-allowed;
  opacity: 0.6;
}

.no-selection-message {
  padding: 40px;
  text-align: center;
  color: #999;
  font-size: 14px;
}

/* 底部操作按钮 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid #e0e0e0;
  background: #f8f9fa;
}

.cancel-btn,
.confirm-btn {
  padding: 10px 24px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.cancel-btn {
  background: #f0f0f0;
  color: #666;
}

.cancel-btn:hover:not(:disabled) {
  background: #e0e0e0;
}

.confirm-btn {
  background: #4CAF50;
  color: white;
}

.confirm-btn:hover:not(:disabled) {
  background: #45a049;
  box-shadow: 0 2px 8px rgba(76, 175, 80, 0.3);
}

.cancel-btn:disabled,
.confirm-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 批量审核提示词对话框 */
.batch-review-prompt-dialog {
  max-width: 700px;
  width: 90%;
}

.batch-review-prompt-dialog label {
  display: block;
  margin-bottom: 10px;
  font-weight: 500;
  color: #555;
  font-size: 14px;
}

.batch-review-prompt-textarea {
  width: 100%;
  padding: 12px;
  border: 2px solid #2196F3;
  border-radius: 6px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
  min-height: 120px;
  transition: all 0.2s;
  box-sizing: border-box;
}

.batch-review-prompt-textarea:focus {
  outline: none;
  border-color: #1976d2;
  box-shadow: 0 0 0 0.2rem rgba(33, 150, 243, 0.25);
}

.batch-review-prompt-textarea::placeholder {
  color: #999;
}

.prompt-hint {
  margin-top: 12px;
  padding: 10px 12px;
  background: #e3f2fd;
  border-left: 4px solid #2196F3;
  border-radius: 4px;
  font-size: 13px;
  color: #1565c0;
  line-height: 1.5;
}

/* 拒绝原因对话框 */
.reject-reason-dialog {
  max-width: 600px;
  width: 90%;
}

.dialog-body {
  padding: 20px 24px;
}

.reject-reason-textarea {
  width: 100%;
  padding: 12px;
  border: 2px solid #e74c3c;
  border-radius: 6px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
  min-height: 120px;
  transition: all 0.2s;
  box-sizing: border-box;
}

.reject-reason-textarea:focus {
  outline: none;
  border-color: #c0392b;
  box-shadow: 0 0 0 0.2rem rgba(231, 76, 60, 0.25);
}

.reject-reason-textarea::placeholder {
  color: #999;
}

.reject-reason-hint {
  margin-top: 12px;
  padding: 10px 12px;
  background: #fff3cd;
  border-left: 4px solid #ffc107;
  border-radius: 4px;
  font-size: 13px;
  color: #856404;
  line-height: 1.5;
}

.reject-confirm-btn {
  background: #e74c3c;
}

.reject-confirm-btn:hover:not(:disabled) {
  background: #c0392b;
}

/* 添加实例对话框 */
.add-instance-dialog {
  max-width: 500px;
  width: 90%;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  margin-bottom: 6px;
  font-weight: 500;
  color: #555;
  font-size: 14px;
}

.form-group .required {
  color: #e74c3c;
}

.form-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 14px;
  transition: all 0.2s;
  box-sizing: border-box;
}

.form-input:focus {
  outline: none;
  border-color: #4CAF50;
  box-shadow: 0 0 0 3px rgba(76, 175, 80, 0.1);
}

.form-input.disabled {
  background: #f5f5f5;
  color: #999;
  cursor: not-allowed;
}

.add-instance-hint {
  margin-top: 12px;
  padding: 10px 12px;
  background: #e3f2fd;
  border-left: 4px solid #2196F3;
  border-radius: 4px;
  font-size: 13px;
  color: #1565c0;
  line-height: 1.5;
}

/* 动画效果 */
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

/* 节点实例特有的样式调整 */
.suggestion-name-container {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.instance-info-section {
  font-size:12px;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e0e0e0;
}
</style>

