<template>
  <div v-if="visible" class="dialog-overlay" @click.self="handleClose">
    <div class="dialog-content provenance-dialog">
      <div class="dialog-header">
        <h3>🔍 知识溯源</h3>
        <button @click="handleClose" class="dialog-close-btn">✕</button>
      </div>

      <!-- 实例信息展示 -->
      <div class="instance-info">
        <div class="info-label">当前实例：</div>
        <div class="info-value">{{ instanceDescription }}</div>
      </div>

      <!-- 主内容区：左右分栏 -->
      <div class="provenance-main-content">
        <!-- 左侧：搜索区域 -->
        <div class="search-panel">
          <div class="search-tabs">
            <button 
              :class="['tab-btn', { active: activeTab === 'file' }]" 
              @click="activeTab = 'file'">
              📄 文件上传
            </button>
            <button 
              :class="['tab-btn', { active: activeTab === 'web' }]" 
              @click="activeTab = 'web'">
              🌐 联网搜索
            </button>
          </div>

          <!-- 文件上传区域 -->
          <div v-if="activeTab === 'file'" class="file-upload-section">
            <div class="upload-area" @dragover.prevent @drop.prevent="handleFileDrop">
              <input 
                type="file" 
                ref="fileInput" 
                accept=".txt" 
                @change="handleFileSelect" 
                style="display: none"
              />
              <div v-if="!uploadedFile" class="upload-placeholder" @click="triggerFileInput">
                <span class="upload-icon">📁</span>
                <span class="upload-text">点击或拖拽上传txt文件</span>
              </div>
              <div v-else class="uploaded-file-info">
                <span class="file-icon">📄</span>
                <span class="file-name">{{ uploadedFile.name }}</span>
                <button @click.stop="removeFile" class="remove-file-btn">✕</button>
              </div>
            </div>
            <button 
              @click="searchFromFile" 
              class="search-btn"
              :disabled="!uploadedFile || isSearching">
              {{ isSearching ? '搜索中...' : '🔍 在文件中搜索依据' }}
            </button>
          </div>

          <!-- 联网搜索区域 -->
          <div v-if="activeTab === 'web'" class="web-search-section">
            <div class="web-search-tip">
              <span class="tip-icon">💡</span>
              <span>点击下方按钮，AI将联网搜索权威资料中支持当前实例的依据</span>
            </div>
            <button 
              @click="searchFromWeb" 
              class="search-btn web-search-btn"
              :disabled="isSearching">
              {{ isSearching ? '搜索中...' : '🌐 联网搜索依据' }}
            </button>
          </div>

          <!-- 搜索进度 -->
          <div v-if="isSearching" class="search-progress">
            <div class="progress-spinner">⏳</div>
            <span>正在搜索相关依据，请稍候...</span>
          </div>
        </div>

        <!-- 右侧：结果区域 -->
        <div class="results-panel">
          <div class="results-header">
            <h4>搜索结果 ({{ searchResults.length }})</h4>
          </div>

          <div v-if="searchResults.length > 0" class="results-list">
            <div 
              v-for="(result, index) in searchResults" 
              :key="index"
              class="result-item"
              :class="{ selected: selectedResultIndex === index }"
              @click="selectResult(index)">
              <div class="result-header">
                <span class="result-score">
                  相关度: {{ result.relevanceScore?.toFixed(1) || '-' }}
                </span>
                <span v-if="result.sourceName" class="result-source">
                  {{ result.sourceName }}
                </span>
              </div>
              <div class="result-summary">{{ result.summary || '无摘要' }}</div>
            </div>
          </div>

          <div v-else class="no-results">
            <span class="empty-icon">📭</span>
            <span>暂无搜索结果</span>
            <span class="empty-hint">请选择文件上传或联网搜索</span>
          </div>

          <!-- 选中结果的详情 -->
          <div v-if="selectedResult" class="result-detail">
            <h5>依据详情</h5>
            <div class="detail-row">
              <label>摘要：</label>
              <textarea 
                v-model="selectedResult.summary" 
                class="detail-textarea"
                rows="2"
                placeholder="依据摘要"></textarea>
            </div>
            <div class="detail-row">
              <label>原文片段：</label>
              <textarea 
                v-model="selectedResult.content" 
                class="detail-textarea"
                rows="4"
                placeholder="依据原文"></textarea>
            </div>
            <div v-if="selectedResult.sourceUrl" class="detail-row">
              <label>来源链接：</label>
              <a :href="selectedResult.sourceUrl" target="_blank" class="source-link">
                {{ selectedResult.sourceUrl }}
              </a>
            </div>
            <button 
              @click="saveSelectedResult" 
              class="save-result-btn"
              :disabled="isSaving">
              {{ isSaving ? '保存中...' : '💾 保存此依据' }}
            </button>
          </div>
        </div>
      </div>

      <!-- 已保存的溯源记录 -->
      <div class="saved-records-section">
        <div class="records-header">
          <h4>📚 已关联的依据来源 ({{ savedRecords.length }})</h4>
          <button @click="refreshSavedRecords" class="refresh-btn" :disabled="isLoadingRecords">
            {{ isLoadingRecords ? '刷新中...' : '🔄 刷新' }}
          </button>
        </div>
        
        <div v-if="savedRecords.length > 0" class="saved-records-list">
          <div v-for="record in savedRecords" :key="record.mappingId" class="saved-record-item">
            <div class="record-main">
              <span class="record-type-badge" :class="record.searchType">
                {{ record.searchType === 'file_upload' ? '📄 文件' : '🌐 网络' }}
              </span>
              <span class="record-source">{{ record.sourceName || '未知来源' }}</span>
              <span class="record-score" v-if="record.relevanceScore">
                相关度: {{ record.relevanceScore.toFixed(1) }}
              </span>
            </div>
            <div class="record-summary">{{ record.evidenceSummary || '无摘要' }}</div>
            <button @click="deleteRecord(record.mappingId)" class="delete-record-btn" title="删除">
              🗑️
            </button>
          </div>
        </div>
        <div v-else class="no-saved-records">
          暂无已保存的依据来源
        </div>
      </div>

      <!-- 底部操作按钮 -->
      <div class="dialog-footer">
        <button @click="handleClose" class="close-btn">
          关闭
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { 
  searchProvenanceFromFile, 
  searchProvenanceFromWeb, 
  saveProvenance, 
  queryProvenance, 
  deleteProvenance 
} from '../api/index.js'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  instanceType: {
    type: String,
    required: true,
    validator: (value) => ['node', 'relationship'].includes(value)
  },
  // 节点实例参数
  className: String,
  instanceName: String,
  // 关系实例参数
  startClass: String,
  endClass: String,
  relationshipType: String,
  startInstance: String,
  endInstance: String
})

const emit = defineEmits(['close', 'saved'])

// 状态
const activeTab = ref('file')
const uploadedFile = ref(null)
const fileContent = ref('')
const isSearching = ref(false)
const isSaving = ref(false)
const isLoadingRecords = ref(false)
const searchResults = ref([])
const selectedResultIndex = ref(-1)
const savedRecords = ref([])

// 计算属性
const instanceDescription = computed(() => {
  if (props.instanceType === 'node') {
    return `${props.className} - ${props.instanceName}`
  } else {
    return `${props.startInstance} -[${props.relationshipType}]-> ${props.endInstance}`
  }
})

const selectedResult = computed(() => {
  if (selectedResultIndex.value >= 0 && selectedResultIndex.value < searchResults.value.length) {
    return searchResults.value[selectedResultIndex.value]
  }
  return null
})

// 文件操作
const fileInput = ref(null)

const triggerFileInput = () => {
  fileInput.value?.click()
}

const handleFileSelect = async (event) => {
  const file = event.target.files[0]
  if (file) {
    await processFile(file)
  }
}

const handleFileDrop = async (event) => {
  const file = event.dataTransfer.files[0]
  if (file && file.name.endsWith('.txt')) {
    await processFile(file)
  } else {
    alert('请上传txt格式的文件')
  }
}

const processFile = async (file) => {
  uploadedFile.value = file
  try {
    fileContent.value = await file.text()
  } catch (error) {
    console.error('读取文件失败:', error)
    alert('读取文件失败')
    removeFile()
  }
}

const removeFile = () => {
  uploadedFile.value = null
  fileContent.value = ''
  if (fileInput.value) {
    fileInput.value.value = ''
  }
}

// 搜索操作
const searchFromFile = async () => {
  if (!uploadedFile.value || !fileContent.value) {
    alert('请先上传文件')
    return
  }

  isSearching.value = true
  searchResults.value = []
  selectedResultIndex.value = -1

  try {
    const results = await searchProvenanceFromFile({
      instanceType: props.instanceType,
      instanceDesc: instanceDescription.value,
      fileContent: fileContent.value,
      fileName: uploadedFile.value.name
    })
    searchResults.value = results
    if (results.length > 0) {
      selectedResultIndex.value = 0
    }
  } catch (error) {
    alert('搜索失败：' + error.message)
  } finally {
    isSearching.value = false
  }
}

const searchFromWeb = async () => {
  isSearching.value = true
  searchResults.value = []
  selectedResultIndex.value = -1

  try {
    const results = await searchProvenanceFromWeb({
      instanceType: props.instanceType,
      instanceDesc: instanceDescription.value
    })
    searchResults.value = results
    if (results.length > 0) {
      selectedResultIndex.value = 0
    }
  } catch (error) {
    alert('联网搜索失败：' + error.message)
  } finally {
    isSearching.value = false
  }
}

const selectResult = (index) => {
  selectedResultIndex.value = index
}

// 保存操作
const saveSelectedResult = async () => {
  if (!selectedResult.value) return

  isSaving.value = true

  try {
    const params = {
      instanceType: props.instanceType,
      content: selectedResult.value.content,
      summary: selectedResult.value.summary,
      searchType: selectedResult.value.searchType,
      relevanceScore: selectedResult.value.relevanceScore,
      sourceName: selectedResult.value.sourceName,
      sourceUrl: selectedResult.value.sourceUrl
    }

    if (props.instanceType === 'node') {
      params.className = props.className
      params.instanceName = props.instanceName
    } else {
      params.startClass = props.startClass
      params.endClass = props.endClass
      params.relationshipType = props.relationshipType
      params.startInstance = props.startInstance
      params.endInstance = props.endInstance
    }

    await saveProvenance(params)
    
    // 刷新已保存记录
    await refreshSavedRecords()
    
    // 从搜索结果中移除已保存的
    searchResults.value.splice(selectedResultIndex.value, 1)
    selectedResultIndex.value = searchResults.value.length > 0 ? 0 : -1
    
    emit('saved')
    alert('保存成功！')
  } catch (error) {
    alert('保存失败：' + error.message)
  } finally {
    isSaving.value = false
  }
}

// 已保存记录操作
const refreshSavedRecords = async () => {
  isLoadingRecords.value = true

  try {
    const params = { instanceType: props.instanceType }

    if (props.instanceType === 'node') {
      params.className = props.className
      params.instanceName = props.instanceName
    } else {
      params.startClass = props.startClass
      params.endClass = props.endClass
      params.relationshipType = props.relationshipType
      params.startInstance = props.startInstance
      params.endInstance = props.endInstance
    }

    savedRecords.value = await queryProvenance(params)
  } catch (error) {
    console.error('获取溯源记录失败:', error)
  } finally {
    isLoadingRecords.value = false
  }
}

const deleteRecord = async (mappingId) => {
  if (!confirm('确定要删除这条溯源记录吗？')) return

  try {
    await deleteProvenance(mappingId)
    await refreshSavedRecords()
  } catch (error) {
    alert('删除失败：' + error.message)
  }
}

// 关闭对话框
const handleClose = () => {
  emit('close')
}

// 重置状态
const resetState = () => {
  activeTab.value = 'file'
  removeFile()
  searchResults.value = []
  selectedResultIndex.value = -1
  savedRecords.value = []
}

// 监听visible变化
watch(() => props.visible, async (newVal) => {
  if (newVal) {
    resetState()
    await refreshSavedRecords()
  }
})
</script>

<style scoped>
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
  z-index: 10001;
  backdrop-filter: blur(2px);
}

.provenance-dialog {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
  display: flex;
  flex-direction: column;
  width: 90%;
  max-width: 1100px;
  max-height: 85vh;
  overflow: hidden;
}

.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #e0e0e0;
  background: linear-gradient(to right, #667eea, #764ba2);
}

.dialog-header h3 {
  margin: 0;
  font-size: 18px;
  color: white;
  font-weight: 600;
}

.dialog-close-btn {
  background: rgba(255, 255, 255, 0.2);
  border: none;
  font-size: 18px;
  color: white;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: all 0.2s;
}

.dialog-close-btn:hover {
  background: rgba(255, 255, 255, 0.3);
}

.instance-info {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 20px;
  background: #f8f9fa;
  border-bottom: 1px solid #e0e0e0;
}

.info-label {
  font-weight: 500;
  color: #666;
}

.info-value {
  font-weight: 600;
  color: #333;
  padding: 4px 12px;
  background: white;
  border-radius: 4px;
  border: 1px solid #ddd;
}

.provenance-main-content {
  display: flex;
  flex: 1;
  overflow: hidden;
  min-height: 300px;
}

/* 左侧搜索区域 */
.search-panel {
  width: 40%;
  border-right: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
  background: #fafafa;
}

.search-tabs {
  display: flex;
  border-bottom: 1px solid #e0e0e0;
  background: white;
}

.tab-btn {
  flex: 1;
  padding: 12px;
  border: none;
  background: none;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
  color: #666;
}

.tab-btn.active {
  color: #667eea;
  border-bottom: 2px solid #667eea;
  background: #f0f4ff;
}

.tab-btn:hover:not(.active) {
  background: #f5f5f5;
}

.file-upload-section,
.web-search-section {
  padding: 16px;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.upload-area {
  border: 2px dashed #ccc;
  border-radius: 8px;
  padding: 30px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  background: white;
}

.upload-area:hover {
  border-color: #667eea;
  background: #f8f9ff;
}

.upload-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: #888;
}

.upload-icon {
  font-size: 40px;
}

.upload-text {
  font-size: 14px;
}

.uploaded-file-info {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.file-icon {
  font-size: 24px;
}

.file-name {
  font-weight: 500;
  color: #333;
}

.remove-file-btn {
  background: #f44336;
  color: white;
  border: none;
  border-radius: 50%;
  width: 24px;
  height: 24px;
  cursor: pointer;
  font-size: 12px;
}

.search-btn {
  padding: 12px 20px;
  background: linear-gradient(to right, #667eea, #764ba2);
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.search-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.search-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.web-search-tip {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px;
  background: #fff3cd;
  border-radius: 8px;
  font-size: 13px;
  color: #856404;
}

.tip-icon {
  font-size: 18px;
}

.search-progress {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 20px;
  color: #667eea;
  font-size: 14px;
}

.progress-spinner {
  animation: spin 2s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 右侧结果区域 */
.results-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: white;
}

.results-header {
  padding: 12px 16px;
  border-bottom: 1px solid #e0e0e0;
  background: #f8f9fa;
}

.results-header h4 {
  margin: 0;
  font-size: 14px;
  color: #333;
}

.results-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.result-item {
  padding: 12px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.2s;
}

.result-item:hover {
  border-color: #667eea;
}

.result-item.selected {
  border-color: #667eea;
  background: #f0f4ff;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.2);
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.result-score {
  font-size: 12px;
  font-weight: 500;
  color: #667eea;
  background: #f0f4ff;
  padding: 2px 8px;
  border-radius: 10px;
}

.result-source {
  font-size: 12px;
  color: #888;
  max-width: 150px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.result-summary {
  font-size: 13px;
  color: #555;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.no-results {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: #999;
  padding: 40px;
}

.empty-icon {
  font-size: 48px;
}

.empty-hint {
  font-size: 12px;
}

.result-detail {
  padding: 16px;
  border-top: 1px solid #e0e0e0;
  background: #f8f9fa;
}

.result-detail h5 {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #333;
}

.detail-row {
  margin-bottom: 12px;
}

.detail-row label {
  display: block;
  font-size: 12px;
  color: #666;
  margin-bottom: 4px;
}

.detail-textarea {
  width: 100%;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 13px;
  resize: vertical;
  box-sizing: border-box;
}

.detail-textarea:focus {
  outline: none;
  border-color: #667eea;
}

.source-link {
  color: #667eea;
  font-size: 13px;
  word-break: break-all;
}

.save-result-btn {
  width: 100%;
  padding: 10px;
  background: #4CAF50;
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.save-result-btn:hover:not(:disabled) {
  background: #45a049;
}

.save-result-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 已保存记录区域 */
.saved-records-section {
  border-top: 1px solid #e0e0e0;
  background: #f8f9fa;
  max-height: 180px;
  overflow-y: auto;
}

.records-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: white;
  border-bottom: 1px solid #e0e0e0;
  position: sticky;
  top: 0;
}

.records-header h4 {
  margin: 0;
  font-size: 14px;
  color: #333;
}

.refresh-btn {
  padding: 4px 10px;
  background: #f0f0f0;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.refresh-btn:hover:not(:disabled) {
  background: #e0e0e0;
}

.saved-records-list {
  padding: 12px;
}

.saved-record-item {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: white;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  margin-bottom: 8px;
  position: relative;
}

.record-main {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
}

.record-type-badge {
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
}

.record-type-badge.file_upload {
  background: #e3f2fd;
  color: #1976d2;
}

.record-type-badge.web_search {
  background: #f3e5f5;
  color: #7b1fa2;
}

.record-source {
  font-size: 13px;
  font-weight: 500;
  color: #333;
}

.record-score {
  font-size: 11px;
  color: #888;
}

.record-summary {
  width: 100%;
  font-size: 12px;
  color: #666;
  line-height: 1.4;
  padding-left: 10px;
}

.delete-record-btn {
  position: absolute;
  right: 8px;
  top: 8px;
  background: none;
  border: none;
  font-size: 14px;
  cursor: pointer;
  opacity: 0.5;
  transition: all 0.2s;
}

.delete-record-btn:hover {
  opacity: 1;
}

.no-saved-records {
  padding: 20px;
  text-align: center;
  color: #999;
  font-size: 13px;
}

/* 底部按钮 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  padding: 12px 20px;
  border-top: 1px solid #e0e0e0;
  background: white;
}

.close-btn {
  padding: 10px 24px;
  background: #f0f0f0;
  color: #333;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.close-btn:hover {
  background: #e0e0e0;
}
</style>

