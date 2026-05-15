<template>
  <div v-if="visible" class="dialog-overlay" @click.self="handleClose">
    <div class="dialog-content batch-review-dialog">
      <div class="dialog-header">
        <h3>批量更新关系实例</h3>
        <div class="header-actions">
          <button @click="showAddRelationshipDialogFn" class="header-action-btn add-btn" :disabled="isReviewingAll">
            ➕ 添加
          </button>
          <button @click="handleGenerateRelationships" class="header-action-btn generate-btn" :disabled="generatingRelationships || isReviewingAll">
            {{ generatingRelationships ? '生成中...' : '✨ 生成' }}
          </button>
          <button @click="handleRefreshRelationships" class="header-action-btn refresh-btn" :disabled="refreshingRelationships || isReviewingAll">
            {{ refreshingRelationships ? '刷新中...' : '🔄 刷新' }}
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
                v-if="!isReviewingAll && !batchProvenanceLoading"
                @click="handleBatchProvenance" 
                class="batch-provenance-btn"
                :disabled="aiReviewSuggestions.length === 0">
                📚 批量溯源
              </button>
              <button 
                v-if="batchProvenanceLoading"
                @click="handleStopBatchProvenance"
                class="stop-provenance-btn">
                ⏸️ 停止溯源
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
          <div v-if="batchProvenanceLoading" class="provenance-progress-bar">
            <span class="progress-text">
              溯源进度: {{ provenanceProgressCount }}/{{ provenanceTotalCount }}
            </span>
            <div class="progress-bar-container">
              <div class="progress-bar-fill provenance" :style="{ width: provenanceProgressPercentage + '%' }"></div>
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
              placeholder="🔍 搜索起点/终点名称..." 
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
                  <div class="suggestion-relation">
                    <span class="suggestion-name">{{ item.suggestion.startName }}</span>
                    <span class="suggestion-arrow">→</span>
                    <span class="suggestion-name">{{ item.suggestion.endName }}</span>
                    <span v-if="item.suggestion.hasProvenance" class="provenance-indicator" title="已关联知识来源">
                      📚{{ item.suggestion.provenanceCount || '' }}
                    </span>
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


            <!-- 审核结果 -->
            <div v-if="selectedSuggestion.status === 'completed'" class="detail-section ai-review-section">
              <h5>审核信息</h5>
              <!-- 已导入实例的验证性审核 -->
              <div v-if="isImportedToGraph || isFromGraphQuery" class="verification-review-section">
<!--                <div class="verification-review-tip" style="margin-bottom: 12px;">-->
<!--                  <span class="tip-icon">🔍</span>-->
<!--                  <span class="tip-text">该实例已在图谱中，可使用AI验证数据是否合理。如验证不通过，请使用删除按钮移除数据</span>-->
<!--                </div>-->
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
              <!-- 因缺少知识溯源被拒绝的提示 -->
              <div v-if="selectedSuggestion.rejectedDueToNoProvenance" class="no-provenance-warning">
                <span class="warning-icon">⚠️</span>
                <span class="warning-text">该实例因缺少知识溯源依据而被拒绝审核</span>
              </div>
              <!-- 自动关联知识溯源成功的提示 -->
              <div v-if="selectedSuggestion.autoLinkedProvenanceIds && selectedSuggestion.autoLinkedProvenanceIds.length > 0" class="auto-linked-provenance-tip">
                <span class="tip-icon">✅</span>
                <span class="tip-text">已自动关联 {{ selectedSuggestion.autoLinkedProvenanceIds.length }} 条知识溯源记录</span>
              </div>
              <div class="ai-review-comment">
                <label>审核意见: {{ selectedSuggestion.suggestedComment || '无' }}</label>
<!--                <div class="comment-text"></div>-->
              </div>
              <div v-if="selectedSuggestion.reviewReason" class="ai-review-reason">
                <label>审核理由: {{ selectedSuggestion.reviewReason }}</label>
<!--                <div class="reason-text">{{ selectedSuggestion.reviewReason }}</div>-->
              </div>
            </div>

            <!-- 手动审核按钮（用于未审核或审核失败的记录） -->
            <div v-else-if="selectedSuggestion.status === 'pending' || selectedSuggestion.status === 'error'" class="manual-review-section">
              <!-- 如果是从图谱查询的实例或已导入的实例，只显示AI验证按钮 -->
              <div v-if="isFromGraphQuery || canVerificationReview" class="verification-review-section">
<!--                <div class="verification-review-tip" style="margin-bottom: 12px;">-->
<!--                  <span class="tip-icon">🔍</span>-->
<!--                  <span class="tip-text">该实例已在图谱中，可使用AI验证数据是否合理。如验证不通过，请使用删除按钮移除数据</span>-->
<!--                </div>-->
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

            <!-- 已关联知识来源区域 -->
            <div v-if="selectedSuggestion.hasProvenance && selectedProvenanceRecords.length > 0" class="provenance-display-section">
              <div class="provenance-display-header">
                <h4>📚 已关联知识 ({{ selectedProvenanceRecords.length }})</h4>
              </div>
              <div class="provenance-records-list">
                <div v-for="(record, index) in selectedProvenanceRecords" :key="index" class="provenance-record-item">
                  <div class="provenance-record-header">
                    <span class="provenance-source-name">{{ record.sourceName || '未知来源' }}</span>
                    <span class="provenance-relevance-score" v-if="record.relevanceScore">
                      相关度: {{ record.relevanceScore }}
                    </span>
                  </div>
                  <div v-if="record.evidenceSummary" class="provenance-summary">
                    {{ record.evidenceSummary }}
                  </div>
                  <div v-if="record.evidenceContent" class="provenance-content">
                    <details>
                      <summary>查看原文</summary>
                      <div class="provenance-content-text">{{ record.evidenceContent }}</div>
                    </details>
                  </div>
                </div>
              </div>
            </div>

            <!-- 关系属性编辑区域 -->
            <div class="properties-edit-section">
              <div class="properties-header">
                <h4>关系属性</h4>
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
                      :rows="key === 'reason' ? 3 : 1"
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

    <!-- 添加关系实例对话框 -->
    <div v-if="showAddRelationshipDialog" class="dialog-overlay" @click.self="closeAddRelationshipDialog">
      <div class="dialog-content add-relationship-dialog">
        <div class="dialog-header">
          <h3>添加关系实例</h3>
          <button @click="closeAddRelationshipDialog" class="dialog-close-btn">✕</button>
        </div>
        <div class="dialog-body">
          <div class="form-group">
            <label>关系类型</label>
            <input type="text" :value="relationshipType" disabled class="form-input disabled" />
          </div>
          <div class="form-group">
            <label>起始实例 ({{ startClass }}) <span class="required">*</span></label>
            <div class="instance-search-box">
              <input 
                type="text" 
                v-model="startInstanceSearchKeyword" 
                @input="handleStartInstanceSearch"
                @focus="handleStartInstanceFocus"
                @blur="handleStartInstanceBlur"
                placeholder="请输入搜索关键词..."
                class="form-input"
              />
              <div v-if="showStartInstanceDropdown" class="instance-dropdown">
                <div v-if="loadingStartInstances" class="dropdown-loading">
                  加载中...
                </div>
                <div v-else-if="filteredStartInstances.length === 0" class="dropdown-empty">
                  暂无匹配的实例
                </div>
                <div 
                  v-else
                  v-for="instance in filteredStartInstances" 
                  :key="instance.name" 
                  class="dropdown-item"
                  :class="{ 'selected': newStartInstanceName === instance.name }"
                  @mousedown.prevent="selectStartInstance(instance)">
                  <div class="instance-name">{{ instance.name }}</div>
                  <div v-if="instance.description" class="instance-desc">{{ instance.description }}</div>
                </div>
              </div>
            </div>
            <div v-if="newStartInstanceName" class="selected-instance">
              <strong>已选择: {{ newStartInstanceName }}</strong>
              <button @click="clearStartInstance" class="clear-btn">×</button>
            </div>
          </div>
          <div class="form-group">
            <label>目标实例 ({{ endClass }}) <span class="required">*</span></label>
            <div class="instance-search-box">
              <input 
                type="text" 
                v-model="endInstanceSearchKeyword" 
                @input="handleEndInstanceSearch"
                @focus="handleEndInstanceFocus"
                @blur="handleEndInstanceBlur"
                placeholder="请输入搜索关键词..."
                class="form-input"
              />
              <div v-if="showEndInstanceDropdown" class="instance-dropdown">
                <div v-if="loadingEndInstances" class="dropdown-loading">
                  加载中...
                </div>
                <div v-else-if="filteredEndInstances.length === 0" class="dropdown-empty">
                  暂无匹配的实例
                </div>
                <div 
                  v-else
                  v-for="instance in filteredEndInstances" 
                  :key="instance.name" 
                  class="dropdown-item"
                  :class="{ 'selected': newEndInstanceName === instance.name }"
                  @mousedown.prevent="selectEndInstance(instance)">
                  <div class="instance-name">{{ instance.name }}</div>
                  <div v-if="instance.description" class="instance-desc">{{ instance.description }}</div>
                </div>
              </div>
            </div>
            <div v-if="newEndInstanceName" class="selected-instance">
              <strong>已选择: {{ newEndInstanceName }}</strong>
              <button @click="clearEndInstance" class="clear-btn">×</button>
            </div>
          </div>
          <div class="add-relationship-hint">
            💡 添加后将自动调用AI生成属性并导入图谱
          </div>
        </div>
        <div class="dialog-footer">
          <button @click="closeAddRelationshipDialog" class="cancel-btn">
            取消
          </button>
          <button @click="handleAddRelationship" class="confirm-btn" :disabled="addingRelationship || !newStartInstanceName.trim() || !newEndInstanceName.trim()">
            {{ addingRelationship ? '添加中...' : '确认添加' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 知识溯源对话框 -->
    <KnowledgeProvenanceDialog
      :visible="showProvenanceDialogVisible"
      instance-type="relationship"
      :start-class="startClass"
      :end-class="endClass"
      :relationship-type="relationshipType"
      :start-instance="selectedSuggestion?.startName"
      :end-instance="selectedSuggestion?.endName"
      @close="closeProvenanceDialog"
      @saved="onProvenanceSaved"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { singleReviewByAI, reviewRelationshipInstances, updateRelationshipInstanceProperties, deleteRelationshipInstance, deleteGenerationRecord, getRelationshipInstances, generateRelationships, manualAddRelationshipInstance, getInstancesByClass, queryProvenance, batchProvenance } from '../api/index.js'
import KnowledgeProvenanceDialog from './KnowledgeProvenanceDialog.vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  startClass: {
    type: String,
    required: true
  },
  endClass: {
    type: String,
    required: true
  },
  relationshipType: {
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
const showAddRelationshipDialog = ref(false)
const newStartInstanceName = ref('')
const newEndInstanceName = ref('')
const addingRelationship = ref(false)
const generatingRelationships = ref(false)
const refreshingRelationships = ref(false)

// 实例搜索相关状态
const startInstanceSearchKeyword = ref('')
const endInstanceSearchKeyword = ref('')
const startInstanceList = ref([])
const endInstanceList = ref([])
const loadingStartInstances = ref(false)
const loadingEndInstances = ref(false)
const showStartInstanceDropdown = ref(false)
const showEndInstanceDropdown = ref(false)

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

// 批量溯源相关状态
const batchProvenanceLoading = ref(false)
const stopBatchProvenance = ref(false)
const provenanceProgressCount = ref(0)
const provenanceTotalCount = ref(0)

// 已关联知识来源记录
const selectedProvenanceRecords = ref([])
const loadingProvenanceRecords = ref(false)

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
  
  // 模糊搜索：匹配起点名称或终点名称
  return aiReviewSuggestions.value
    .map((suggestion, index) => ({
      suggestion,
      originalIndex: index
    }))
    .filter(item => {
      const startName = (item.suggestion.startName || '').toLowerCase()
      const endName = (item.suggestion.endName || '').toLowerCase()
      return startName.includes(keyword) || endName.includes(keyword)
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
  // 只统计待审核且不是从图谱查询来的实例
  return aiReviewSuggestions.value.some(s => s.status === 'pending' && !s.isFromGraph)
})

// 判断当前选中的记录是否允许编辑属性
// 允许所有记录编辑属性，方便用户在审核前调整属性值
const canEditProperties = computed(() => {
  if (!selectedSuggestion.value) return false
  // 所有记录都允许编辑属性，编辑后审核通过时会一起导入图谱
  return true
})

// 判断当前选中的记录是否允许审核操作
// 有recordId的记录都允许审核（包括已导入的实例，可进行验证性审核）
// 直接从图谱查询的实例（没有recordId）不允许审核
const canReview = computed(() => {
  if (!selectedSuggestion.value) return false
  // 只有没有recordId的实例（直接从Neo4j图谱查询的）才不允许审核
  // 已导入的实例（有recordId）允许进行验证性审核
  return selectedSuggestion.value.recordId != null && selectedSuggestion.value.recordId !== ''
})

// 判断是否是从图谱查询来的实例（没有recordId的实例）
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

// 判断当前选中的任务是否正在被AI处理
const isCurrentTaskProcessing = computed(() => {
  return processingTaskIndices.value.has(selectedReviewIndex.value)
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

// 溯源进度百分比
const provenanceProgressPercentage = computed(() => {
  if (provenanceTotalCount.value === 0) return 0
  return Math.round((provenanceProgressCount.value / provenanceTotalCount.value) * 100)
})

// 监听选中项变化，更新编辑属性数据
watch(selectedSuggestion, async (newVal) => {
  if (newVal && newVal.properties) {
    editingPropertiesData.value = { ...newVal.properties }
  } else {
    editingPropertiesData.value = {}
  }
  
  // 加载知识关联记录
  if (newVal && newVal.hasProvenance) {
    await loadProvenanceRecords(newVal)
  } else {
    selectedProvenanceRecords.value = []
  }
}, { immediate: true })

// 加载知识关联记录
const loadProvenanceRecords = async (suggestion) => {
  if (!suggestion || !suggestion.startName || !suggestion.endName) {
    selectedProvenanceRecords.value = []
    return
  }
  
  loadingProvenanceRecords.value = true
  try {
    const records = await queryProvenance({
      instanceType: 'relationship',
      startClass: props.startClass,
      endClass: props.endClass,
      relationshipType: props.relationshipType,
      startInstance: suggestion.startName,
      endInstance: suggestion.endName
    })
    selectedProvenanceRecords.value = records || []
  } catch (error) {
    console.error('加载知识关联记录失败:', error)
    selectedProvenanceRecords.value = []
  } finally {
    loadingProvenanceRecords.value = false
  }
}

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
    
    // 判断是否是从图谱查询来的实例（只有没有recordId的才算是从图谱直接查询的）
    // 注：已导入的实例（imported=1但有recordId）不算从图谱查询，可以进行验证性审核
    const isFromGraph = !instance.recordId || instance.recordId === ''
    
    // 深拷贝原始属性
    const originalProperties = JSON.parse(JSON.stringify(instance.properties || {}))
    
    return {
      recordId: instance.recordId || instance.id,
      imported: instance.imported, // 保存imported字段
      startName: instance.startName,
      endName: instance.endName,
      properties: JSON.parse(JSON.stringify(instance.properties || {})), // 深拷贝当前属性
      originalProperties: originalProperties, // 保存原始属性用于对比
      originalPropertiesJson: JSON.stringify(originalProperties), // 保存序列化后的字符串，提高对比性能
      status: hasReviewStatus ? 'completed' : 'pending', // pending/reviewing/completed/error
      originalStatus: hasReviewStatus ? 'completed' : 'pending', // 保存原始status，用于判断是否在当前会话中完成审核
      suggestedStatus: hasReviewStatus ? instance.reviewStatus : null,
      suggestedComment: instance.reviewComment || '',
      reviewReason: hasReviewStatus ? (isFromGraph ? '图谱已导入' : '已审核') : '',
      errorMessage: '',
      originalReviewStatus: instance.reviewStatus, // 保存原始审核状态
      isFromGraph: isFromGraph, // 标记是否从图谱查询来的
      hasProvenance: instance.hasProvenance || false, // 是否已关联知识来源
      provenanceCount: instance.provenanceCount || 0 // 关联知识来源数量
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

// 过滤起始实例列表
const filteredStartInstances = computed(() => {
  const keyword = startInstanceSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return startInstanceList.value.slice(0, 50) // 无搜索关键词时，只显示前50条
  }
  return startInstanceList.value.filter(instance => 
    instance.name.toLowerCase().includes(keyword) ||
    (instance.description && instance.description.toLowerCase().includes(keyword))
  ).slice(0, 50)
})

// 过滤目标实例列表
const filteredEndInstances = computed(() => {
  const keyword = endInstanceSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return endInstanceList.value.slice(0, 50) // 无搜索关键词时，只显示前50条
  }
  return endInstanceList.value.filter(instance => 
    instance.name.toLowerCase().includes(keyword) ||
    (instance.description && instance.description.toLowerCase().includes(keyword))
  ).slice(0, 50)
})

// 加载起始类的实例列表
const loadStartInstances = async () => {
  if (!props.startClass) return
  loadingStartInstances.value = true
  try {
    const data = await getInstancesByClass(props.startClass)
    startInstanceList.value = data || []
  } catch (error) {
    console.error('加载起始类实例失败:', error)
    startInstanceList.value = []
  } finally {
    loadingStartInstances.value = false
  }
}

// 加载目标类的实例列表
const loadEndInstances = async () => {
  if (!props.endClass) return
  loadingEndInstances.value = true
  try {
    const data = await getInstancesByClass(props.endClass)
    endInstanceList.value = data || []
  } catch (error) {
    console.error('加载目标类实例失败:', error)
    endInstanceList.value = []
  } finally {
    loadingEndInstances.value = false
  }
}

// 处理起始实例搜索输入
const handleStartInstanceSearch = () => {
  showStartInstanceDropdown.value = true
}

// 处理目标实例搜索输入
const handleEndInstanceSearch = () => {
  showEndInstanceDropdown.value = true
}

// 处理起始实例输入框聚焦
const handleStartInstanceFocus = () => {
  showStartInstanceDropdown.value = true
  if (startInstanceList.value.length === 0) {
    loadStartInstances()
  }
}

// 处理目标实例输入框聚焦
const handleEndInstanceFocus = () => {
  showEndInstanceDropdown.value = true
  if (endInstanceList.value.length === 0) {
    loadEndInstances()
  }
}

// 处理起始实例输入框失焦
const handleStartInstanceBlur = () => {
  // 延迟关闭下拉框，以便能够点击选项
  setTimeout(() => {
    showStartInstanceDropdown.value = false
  }, 200)
}

// 处理目标实例输入框失焦
const handleEndInstanceBlur = () => {
  // 延迟关闭下拉框，以便能够点击选项
  setTimeout(() => {
    showEndInstanceDropdown.value = false
  }, 200)
}

// 选择起始实例
const selectStartInstance = (instance) => {
  newStartInstanceName.value = instance.name
  startInstanceSearchKeyword.value = ''
  showStartInstanceDropdown.value = false
}

// 选择目标实例
const selectEndInstance = (instance) => {
  newEndInstanceName.value = instance.name
  endInstanceSearchKeyword.value = ''
  showEndInstanceDropdown.value = false
}

// 清除起始实例
const clearStartInstance = () => {
  newStartInstanceName.value = ''
  startInstanceSearchKeyword.value = ''
}

// 清除目标实例
const clearEndInstance = () => {
  newEndInstanceName.value = ''
  endInstanceSearchKeyword.value = ''
}

// 显示添加关系实例对话框
const showAddRelationshipDialogFn = () => {
  newStartInstanceName.value = ''
  newEndInstanceName.value = ''
  startInstanceSearchKeyword.value = ''
  endInstanceSearchKeyword.value = ''
  startInstanceList.value = []
  endInstanceList.value = []
  showStartInstanceDropdown.value = false
  showEndInstanceDropdown.value = false
  showAddRelationshipDialog.value = true
}

// 关闭添加关系实例对话框
const closeAddRelationshipDialog = () => {
  showAddRelationshipDialog.value = false
  newStartInstanceName.value = ''
  newEndInstanceName.value = ''
  startInstanceSearchKeyword.value = ''
  endInstanceSearchKeyword.value = ''
}

// 处理添加关系实例
const handleAddRelationship = async () => {
  const startName = newStartInstanceName.value.trim()
  const endName = newEndInstanceName.value.trim()
  
  if (!props.startClass || !props.endClass || !props.relationshipType) {
    alert('关系信息不完整')
    return
  }
  
  if (!startName || !endName) {
    alert('请输入起始实例和目标实例名称')
    return
  }
  
  addingRelationship.value = true
  try {
    const result = await manualAddRelationshipInstance(
      props.startClass,
      props.endClass,
      props.relationshipType,
      startName,
      endName,
      null, // properties由AI生成
      true, // 自动导入
      null  // dataSourceId
    )
    
    let message = `关系实例添加成功！\n\n`
    message += `起始实例: ${result.startName}\n`
    message += `结束实例: ${result.endName}\n`
    message += `关系类型: ${result.relationshipType}\n`
    
    if (result.properties && Object.keys(result.properties).length > 0) {
      message += `\n生成的属性:\n`
      for (const [key, value] of Object.entries(result.properties)) {
        message += `  ${key}: ${value}\n`
      }
    }
    
    alert(message)
    
    closeAddRelationshipDialog()
    
    // 刷新列表
    await handleRefreshRelationships()
  } catch (error) {
    alert(`添加关系实例失败：${error.message}`)
  } finally {
    addingRelationship.value = false
  }
}

// 处理生成关系实例
const handleGenerateRelationships = async () => {
  if (!props.startClass || !props.endClass || !props.relationshipType) {
    alert('关系信息不完整')
    return
  }
  
  const maxObjectsStr = prompt('请输入每个主体最多关联的客体数量：', '100')
  if (maxObjectsStr === null) {
    return
  }
  
  const maxObjectsPerSubject = parseInt(maxObjectsStr)
  if (isNaN(maxObjectsPerSubject) || maxObjectsPerSubject < 1) {
    alert('请输入有效的数量（至少为1）')
    return
  }
  
  generatingRelationships.value = true
  try {
    const result = await generateRelationships(
      props.startClass,
      props.endClass,
      true,  // incremental
      false, // autoImport
      maxObjectsPerSubject,
      null,  // subjectInstances
      props.relationshipType,
      null   // dataSourceId
    )
    
    if (result) {
      let message = `关系生成成功！\n\n`
      message += `起始类: ${props.startClass}\n`
      message += `目标类: ${props.endClass}\n`
      message += `关系类型: ${props.relationshipType}\n`
      message += `生成数量: ${result.generatedCount || 0}\n`
      message += `状态: 已置为待审核\n`
      if (result.outputFile) {
        message += `批次号: ${result.outputFile}\n`
      }
      alert(message)
      
      // 刷新列表
      await handleRefreshRelationships()
    } else {
      alert('生成关系完成，但未返回详细结果')
    }
  } catch (error) {
    alert(`生成关系失败：${error.message}`)
  } finally {
    generatingRelationships.value = false
  }
}

// 处理刷新关系实例列表
const handleRefreshRelationships = async () => {
  if (!props.startClass || !props.endClass || !props.relationshipType) {
    return
  }
  
  refreshingRelationships.value = true
  try {
    const data = await getRelationshipInstances(
      props.startClass,
      props.endClass,
      props.relationshipType
    )
    const instances = data || []
    
    // 重新初始化审核建议列表
    aiReviewSuggestions.value = instances.map(instance => {
      const hasReviewStatus = instance.reviewStatus !== undefined && instance.reviewStatus !== ReviewStatus.PENDING
      const isFromGraph = !instance.recordId || instance.recordId === ''
      const originalProperties = JSON.parse(JSON.stringify(instance.properties || {}))
      
      return {
        recordId: instance.recordId || instance.id,
        imported: instance.imported,
        startName: instance.startName,
        endName: instance.endName,
        properties: JSON.parse(JSON.stringify(instance.properties || {})),
        originalProperties: originalProperties,
        originalPropertiesJson: JSON.stringify(originalProperties),
        status: hasReviewStatus ? 'completed' : 'pending',
        originalStatus: hasReviewStatus ? 'completed' : 'pending',
        suggestedStatus: hasReviewStatus ? instance.reviewStatus : null,
        suggestedComment: instance.reviewComment || '',
        reviewReason: hasReviewStatus ? (isFromGraph ? '图谱已导入' : '已审核') : '',
        errorMessage: '',
        originalReviewStatus: instance.reviewStatus,
        isFromGraph: isFromGraph,
        hasProvenance: instance.hasProvenance || false, // 是否已关联知识来源
        provenanceCount: instance.provenanceCount || 0 // 关联知识来源数量
      }
    })
    
    // 重置选中索引
    if (aiReviewSuggestions.value.length > 0) {
      selectedReviewIndex.value = 0
    }
    
    // 清空搜索
    searchKeyword.value = ''
  } catch (error) {
    console.error('刷新关系实例列表失败:', error)
    alert('刷新关系实例列表失败: ' + error.message)
  } finally {
    refreshingRelationships.value = false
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
  isReviewingAll.value = false  // 立即重置审核中状态，允许确认更新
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
  // 只对待审核状态的记录进行AI审核，且排除从图谱查询来的实例
  const pendingSuggestions = aiReviewSuggestions.value
    .map((suggestion, index) => ({ suggestion, index }))
    .filter(({ suggestion }) => suggestion.status === 'pending' && !suggestion.isFromGraph)

  if (pendingSuggestions.length === 0) {
    alert('没有待审核的记录（已排除从图谱直接查询的实例）')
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
        
        // 再次检查是否是从图谱查询来的实例（防止运行时数据变化）
        if (aiReviewSuggestions.value[index].isFromGraph) {
          console.log(`跳过索引 ${index}：是从图谱查询来的实例`)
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
    const result = await singleReviewByAI({
      startClass: props.startClass,
      endClass: props.endClass,
      relationshipType: props.relationshipType,
      recordId: suggestion.recordId || '',
      startName: suggestion.startName,
      endName: suggestion.endName,
      additionalPrompt: batchReviewPrompt.value
    })

    if (result) {
      // 审核成功，更新建议
      suggestion.status = 'completed'
      suggestion.suggestedStatus = result.suggestedStatus
      suggestion.suggestedComment = result.suggestedComment || ''
      suggestion.reviewReason = result.reviewReason || ''
      
      // 更新知识溯源相关字段
      if (result.hasProvenance !== undefined) {
        suggestion.hasProvenance = result.hasProvenance
      }
      if (result.provenanceCount !== undefined) {
        suggestion.provenanceCount = result.provenanceCount
      }
      if (result.provenanceResults !== undefined) {
        suggestion.provenanceResults = result.provenanceResults
      }
      if (result.autoLinkedProvenanceIds !== undefined) {
        suggestion.autoLinkedProvenanceIds = result.autoLinkedProvenanceIds
      }
      if (result.rejectedDueToNoProvenance !== undefined) {
        suggestion.rejectedDueToNoProvenance = result.rejectedDueToNoProvenance
      }
      
      // 如果有新关联的知识溯源记录，刷新知识关联记录展示
      if (suggestion.hasProvenance && (result.autoLinkedProvenanceIds?.length > 0 || result.provenanceCount > 0)) {
        // 如果当前选中的就是这个suggestion，刷新知识关联记录
        if (selectedReviewIndex.value === aiReviewSuggestions.value.indexOf(suggestion)) {
          await loadProvenanceRecords(suggestion)
        }
      }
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

// 手动审核记录
const manualReviewRecord = (index, status) => {
  const suggestion = aiReviewSuggestions.value[index]
  if (!suggestion) {
    return
  }

  // 如果是从图谱查询来的实例，不允许审核
  if (suggestion.isFromGraph) {
    alert('该关系实例是从图谱直接查询获得的，已经存在于图谱数据库中，无需审核操作')
    return
  }

  // 如果该记录正在被AI处理，不允许手动审核
  if (processingTaskIndices.value.has(index)) {
    alert('该任务正在被AI审核中，请等待处理完成后再手动操作')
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
  // 如果是从图谱查询来的实例，不允许切换审核状态
  if (suggestion.isFromGraph) {
    alert('该关系实例是从图谱直接查询获得的，已经存在于图谱数据库中，无需审核操作')
    return
  }
  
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
  
  // 2. 收集审核状态发生变化的记录（排除从图谱查询来的实例）
  const reviewChangedSuggestions = aiReviewSuggestions.value.filter(s => {
    // 如果是从图谱查询来的实例，跳过
    if (s.isFromGraph) {
      console.log(`跳过记录 ${s.recordId}：该实例是从图谱直接查询获得的，无需审核`)
      return false
    }
    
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
      await reviewRelationshipInstances({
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
      await updateRelationshipInstanceProperties(
        props.startClass,
        props.endClass,
        props.relationshipType,
        suggestion.startName,
        suggestion.endName,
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
    confirmMsg = `确定要从图谱中删除该关系实例吗？\n\n${suggestion.startName} -[${props.relationshipType}]-> ${suggestion.endName}\n\n此操作不可恢复！`
  } else if (isImported) {
    // 情况2：已审核通过的实例（有recordId且已导入），删除图谱数据和审核记录
    confirmMsg = `确定要删除该关系实例吗？\n\n${suggestion.startName} -[${props.relationshipType}]-> ${suggestion.endName}\n\n该实例已审核通过并导入图谱，删除后将同时从图谱数据库和审核记录中移除。\n\n此操作不可恢复！`
  } else {
    // 情况3：未审核通过的实例（有recordId但未导入），只删除审核记录
    confirmMsg = `确定要删除该审核记录吗？\n\n${suggestion.startName} -[${props.relationshipType}]-> ${suggestion.endName}\n\n该记录尚未审核通过，删除后仅从审核记录中移除。\n\n此操作不可恢复！`
  }
  
  if (!confirm(confirmMsg)) {
    return
  }
  
  try {
    if (!hasRecordId) {
      // 情况1：直接从图谱查询的实例，调用删除图谱API
      await deleteRelationshipInstance(
        props.startClass,
        props.endClass,
        props.relationshipType,
        suggestion.startName,
        suggestion.endName
      )
    } else {
      // 情况2和3：有recordId的实例，调用删除生成记录API
      await deleteGenerationRecord({
        recordId: suggestion.recordId,
        recordType: 'relationship',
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

// 停止批量溯源
const handleStopBatchProvenance = () => {
  stopBatchProvenance.value = true
  console.log('批量溯源已停止')
}

// 批量溯源统计（用于并发更新）
const provenanceSuccessCount = ref(0)
const provenanceFailedCount = ref(0)
const provenanceFailedDetails = ref([])

// 批量知识溯源处理（并发执行，支持停止）
const handleBatchProvenance = async () => {
  if (!props.startClass || !props.endClass || !props.relationshipType) {
    alert('关系信息不完整，无法进行批量溯源')
    return
  }
  
  // 检查是否有实例
  if (aiReviewSuggestions.value.length === 0) {
    alert('当前没有关系实例，无法进行批量溯源')
    return
  }
  
  // 筛选需要溯源的实例（排除已有溯源的）
  const instancesToProcess = aiReviewSuggestions.value.filter(s => !s.hasProvenance)
  const withProvenance = aiReviewSuggestions.value.length - instancesToProcess.length
  
  if (instancesToProcess.length === 0) {
    alert('所有实例都已有溯源记录，无需处理')
    return
  }
  
  // 确认操作
  const confirmMessage = `即将对该关系类型下的实例进行批量知识溯源：\n\n` +
    `- 总实例数：${aiReviewSuggestions.value.length}\n` +
    `- 已有溯源：${withProvenance}（将跳过）\n` +
    `- 待溯源：${instancesToProcess.length}\n\n` +
    `此操作将通过联网搜索为每个实例查找知识依据（5个并发），可能需要较长时间。\n` +
    `您可以随时点击"停止溯源"按钮中断操作。\n` +
    `确定要继续吗？`
  
  if (!confirm(confirmMessage)) {
    return
  }
  
  batchProvenanceLoading.value = true
  stopBatchProvenance.value = false
  provenanceProgressCount.value = 0
  provenanceTotalCount.value = instancesToProcess.length
  provenanceSuccessCount.value = 0
  provenanceFailedCount.value = 0
  provenanceFailedDetails.value = []
  
  try {
    // 线程池配置：最大并发数
    const concurrencyLimit = 5
    
    // 待处理队列
    let queueIndex = 0
    
    // 处理单个实例的溯源
    const processSingleProvenance = async (suggestion) => {
      try {
        // 调用批量溯源接口，每次只处理一个实例
        const result = await batchProvenance({
          startClass: props.startClass,
          endClass: props.endClass,
          relationshipType: props.relationshipType,
          instances: [{
            startInstance: suggestion.startName,
            endInstance: suggestion.endName
          }],
          skipExisting: true
        })
        
        // 处理结果
        if (result.successCount > 0) {
          provenanceSuccessCount.value++
          suggestion.hasProvenance = true
          suggestion.provenanceCount = (suggestion.provenanceCount || 0) + (result.details?.[0]?.foundCount || 1)
        } else if (result.failedCount > 0) {
          provenanceFailedCount.value++
          const detail = result.details?.[0]
          provenanceFailedDetails.value.push({
            startInstance: suggestion.startName,
            endInstance: suggestion.endName,
            message: detail?.message || '溯源失败'
          })
        }
        // skipped 的情况不计入成功或失败
        
      } catch (error) {
        provenanceFailedCount.value++
        provenanceFailedDetails.value.push({
          startInstance: suggestion.startName,
          endInstance: suggestion.endName,
          message: error.message || '请求失败'
        })
        console.error(`溯源失败: ${suggestion.startName} → ${suggestion.endName}`, error)
      } finally {
        // 更新进度
        provenanceProgressCount.value++
      }
    }
    
    // 工作线程函数：处理一个任务，完成后自动获取下一个任务
    const worker = async () => {
      while (queueIndex < instancesToProcess.length && !stopBatchProvenance.value) {
        // 获取下一个待处理的任务
        const currentIndex = queueIndex
        queueIndex++
        
        const suggestion = instancesToProcess[currentIndex]
        
        // 检查是否被停止
        if (stopBatchProvenance.value) {
          console.log('检测到停止信号，工作线程退出')
          break
        }
        
        // 执行溯源
        await processSingleProvenance(suggestion)
      }
    }
    
    // 启动线程池：创建 concurrencyLimit 个并发工作线程
    const workers = []
    const actualConcurrency = Math.min(concurrencyLimit, instancesToProcess.length)
    
    for (let i = 0; i < actualConcurrency; i++) {
      workers.push(worker())
    }
    
    // 等待所有工作线程完成
    await Promise.all(workers)
    
    // 构建结果消息
    const processedCount = provenanceProgressCount.value
    const stoppedEarly = stopBatchProvenance.value
    
    let resultMessage = stoppedEarly 
      ? `批量溯源已停止！\n\n` 
      : `批量溯源完成！\n\n`
    
    resultMessage += `已处理：${processedCount}/${instancesToProcess.length} 个实例\n`
    resultMessage += `成功：${provenanceSuccessCount.value} 个\n`
    resultMessage += `失败：${provenanceFailedCount.value} 个`
    
    if (stoppedEarly) {
      resultMessage += `\n剩余：${instancesToProcess.length - processedCount} 个未处理`
    }
    
    // 如果有失败的，显示部分详情
    if (provenanceFailedDetails.value.length > 0) {
      const showDetails = provenanceFailedDetails.value.slice(0, 5)
        .map(d => `  - ${d.startInstance} → ${d.endInstance}: ${d.message}`)
        .join('\n')
      
      resultMessage += `\n\n失败详情（最多显示5条）：\n${showDetails}`
      
      if (provenanceFailedDetails.value.length > 5) {
        resultMessage += `\n  ...还有 ${provenanceFailedDetails.value.length - 5} 条`
      }
    }
    
    alert(resultMessage)
    
    // 如果当前选中的实例刚刚完成溯源，刷新知识关联记录
    if (selectedSuggestion.value && selectedSuggestion.value.hasProvenance) {
      await loadProvenanceRecords(selectedSuggestion.value)
    }
    
  } catch (error) {
    alert(`批量溯源失败：${error.message || '未知错误'}`)
  } finally {
    batchProvenanceLoading.value = false
    stopBatchProvenance.value = false
  }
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

/* 批量溯源按钮样式 */
.batch-provenance-btn {
  padding: 6px 14px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.batch-provenance-btn:hover:not(:disabled) {
  background: linear-gradient(135deg, #5a6fd6 0%, #6a4190 100%);
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.4);
  transform: translateY(-1px);
}

.batch-provenance-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}

.batch-provenance-btn.loading {
  background: linear-gradient(135deg, #9fa8da 0%, #b39ddb 100%);
  animation: pulse 1.5s infinite;
}

/* 停止溯源按钮样式 */
.stop-provenance-btn {
  padding: 6px 14px;
  background: #ff9800;
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.stop-provenance-btn:hover {
  background: #f57c00;
  box-shadow: 0 2px 6px rgba(255, 152, 0, 0.3);
}

/* 溯源进度条 */
.provenance-progress-bar {
  padding: 12px 16px;
  background: #f3e5f5;
  border-bottom: 1px solid #ce93d8;
}

.provenance-progress-bar .progress-text {
  display: block;
  font-size: 13px;
  color: #7b1fa2;
  font-weight: 500;
  margin-bottom: 8px;
}

.progress-bar-fill.provenance {
  background: linear-gradient(to right, #667eea, #764ba2);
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
  padding: 20px 24px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  padding-bottom: 6px;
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

.detail-relation {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 500;
}

.detail-name {
  color: #333;
  padding: 4px 12px;
  background: #f0f0f0;
  border-radius: 4px;
}

.detail-arrow {
  color: #4CAF50;
  font-size: 18px;
  font-weight: bold;
}

/* AI审核结果区域 */
.ai-review-section {
  font-size:12px;
  padding: 12px;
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

/* 知识溯源相关提示样式 */
.no-provenance-warning {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background-color: #fff3cd;
  border: 1px solid #ffc107;
  border-radius: 6px;
  margin-bottom: 12px;
}

.no-provenance-warning .warning-icon {
  font-size: 16px;
}

.no-provenance-warning .warning-text {
  color: #856404;
  font-size: 13px;
  font-weight: 500;
}

.auto-linked-provenance-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background-color: #d4edda;
  border: 1px solid #28a745;
  border-radius: 6px;
  margin-bottom: 12px;
}

.auto-linked-provenance-tip .tip-icon {
  font-size: 16px;
}

.auto-linked-provenance-tip .tip-text {
  color: #155724;
  font-size: 13px;
  font-weight: 500;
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

.manual-review-section h5 {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #f57f17;
  font-weight: 600;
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
.reject-btn-small,
.retry-btn-small {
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

.retry-btn-small {
  background: #2196F3;
  color: white;
}

.retry-btn-small:hover {
  background: #0b7dda;
}

/* 属性编辑区域 */
.properties-edit-section {
  padding: 12px;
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

/* 添加关系实例对话框 */
.add-relationship-dialog {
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

.add-relationship-hint {
  margin-top: 12px;
  padding: 10px 12px;
  background: #e3f2fd;
  border-left: 4px solid #2196F3;
  border-radius: 4px;
  font-size: 13px;
  color: #1565c0;
  line-height: 1.5;
}

/* 实例搜索下拉框样式 */
.instance-search-box {
  position: relative;
}

.instance-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  max-height: 250px;
  overflow-y: auto;
  background: white;
  border: 2px solid #4CAF50;
  border-radius: 6px;
  margin-top: 4px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
  z-index: 1000;
}

.dropdown-loading,
.dropdown-empty {
  padding: 16px;
  text-align: center;
  color: #999;
  font-size: 13px;
}

.dropdown-item {
  padding: 10px 14px;
  cursor: pointer;
  border-bottom: 1px solid #f0f0f0;
  transition: all 0.2s;
}

.dropdown-item:last-child {
  border-bottom: none;
}

.dropdown-item:hover {
  background: #f0f8f0;
}

.dropdown-item.selected {
  background: #e8f5e9;
  border-left: 3px solid #4CAF50;
}

.dropdown-item .instance-name {
  font-weight: 500;
  color: #333;
  font-size: 14px;
  margin-bottom: 2px;
}

.dropdown-item .instance-desc {
  font-size: 12px;
  color: #888;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.selected-instance {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: #e8f5e9;
  border: 1px solid #4CAF50;
  border-radius: 6px;
  margin-top: 8px;
}

.selected-instance strong {
  color: #2e7d32;
  font-size: 14px;
}

.clear-btn {
  background: #f44336;
  color: white;
  border: none;
  border-radius: 50%;
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
  transition: background 0.2s;
}

.clear-btn:hover {
  background: #d32f2f;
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
  font-size: 11px;
  font-weight: 500;
}

/* 已关联知识来源显示区域 */
.provenance-display-section {
  margin-bottom: 16px;
  padding: 12px;
  background: #f8f4ff;
  border-radius: 8px;
  border-left: 4px solid #764ba2;
}

.provenance-display-header {
  margin-bottom: 10px;
}

.provenance-display-header h4 {
  margin: 0;
  color: #764ba2;
  font-size: 14px;
  font-weight: 600;
}

.provenance-records-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 200px;
  overflow-y: auto;
}

.provenance-record-item {
  padding: 10px;
  background: white;
  border-radius: 6px;
  border: 1px solid #e0d8f0;
}

.provenance-record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.provenance-source-name {
  font-weight: 600;
  color: #333;
  font-size: 13px;
}

.provenance-relevance-score {
  font-size: 11px;
  color: #764ba2;
  background: #f0ebfa;
  padding: 2px 8px;
  border-radius: 10px;
}

.provenance-summary {
  font-size: 12px;
  color: #666;
  line-height: 1.5;
  margin-bottom: 6px;
}

.provenance-content details {
  cursor: pointer;
}

.provenance-content summary {
  font-size: 12px;
  color: #764ba2;
  font-weight: 500;
}

.provenance-content-text {
  margin-top: 8px;
  padding: 8px;
  background: #f8f8f8;
  border-radius: 4px;
  font-size: 12px;
  color: #555;
  line-height: 1.6;
  max-height: 100px;
  overflow-y: auto;
}

/* 动画效果 */
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}
</style>

