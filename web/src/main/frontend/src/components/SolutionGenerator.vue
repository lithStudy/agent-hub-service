<template>
  <div class="solution-generator">
    <!-- 头部工具栏 -->
    <div class="header-toolbar">
      <div class="toolbar-left">
        <h2>💡 业务生成与评估</h2>
        <span class="auto-save-badge">💾 自动暂存</span>
      </div>
      <div class="toolbar-right">
        <button @click="clearAllConfig" class="clear-btn" title="清空所有配置">
          🗑️ 清空配置
        </button>
        <button @click="showHistory = !showHistory" class="settings-btn">
          <span v-if="!showHistory">📋 历史记录</span>
          <span v-else>✓ 收起历史</span>
        </button>
      </div>
    </div>

    <!-- 主内容区域 -->
    <div class="main-content">
      <!-- 左侧：方案生成和评估 -->
      <div class="left-panel">
        <!-- 方案生成模块 -->
        <div class="generation-section">
          <h3 class="section-title">📝 业务生成 (使用 qwen3-32b 模型)</h3>
          
          <div class="form-group">
            <label class="form-label">生成提示词</label>
            <textarea 
              v-model="generationPrompt" 
              class="form-textarea"
              placeholder="请输入生成提示词，可以使用占位符，如：{患者年龄}、{疾病名称} 等"
              rows="6"
            ></textarea>
          </div>

          <div class="form-group">
            <label class="form-label">占位符变量</label>
            <div class="placeholder-list">
              <div 
                v-for="(placeholder, index) in generationPlaceholders" 
                :key="index"
                class="placeholder-item"
              >
                <input 
                  v-model="placeholder.key" 
                  placeholder="变量名（如：患者年龄）"
                  class="placeholder-input"
                />
                <span class="placeholder-separator">→</span>
                <textarea 
                  v-model="placeholder.value" 
                  placeholder="变量值（如：45岁）"
                  class="placeholder-input"
                ></textarea>
                <button 
                  @click="removeGenerationPlaceholder(index)"
                  class="btn-remove"
                  title="删除"
                >
                  ✕
                </button>
              </div>
              <button 
                @click="addGenerationPlaceholder" 
                class="btn-add"
              >
                ➕ 添加占位符
              </button>
            </div>
          </div>

          <div class="button-group">
            <button 
              @click="generateSolution" 
              class="btn-primary"
              :disabled="generationLoading || !generationPrompt"
            >
              <span v-if="!generationLoading">🚀 生成方案</span>
              <span v-else>⏳ 生成中...</span>
            </button>
            
            <button 
              @click="openBatchModal" 
              class="btn-secondary-action"
              :disabled="generationLoading || !generationPrompt"
            >
              🔄 批量生成与评估
            </button>
          </div>

          <!-- 生成结果展示 -->
          <div v-if="currentGeneration" class="result-section">
            <h4 class="result-title">生成结果</h4>
            <div class="result-info">
              <span class="info-item">
                <strong>状态：</strong>
                <span :class="getStatusClass(currentGeneration.status)">
                  {{ getStatusText(currentGeneration.status) }}
                </span>
              </span>
              <span class="info-item">
                <strong>耗时：</strong>{{ currentGeneration.generationTime || 0 }}ms
              </span>
              <span class="info-item">
                <strong>模型：</strong>{{ currentGeneration.modelName }}
              </span>
            </div>
            <div class="result-content">
              <pre v-if="currentGeneration.status === 1">{{ currentGeneration.generationResult }}</pre>
              <div v-else-if="currentGeneration.status === 2" class="error-message">
                ❌ 生成失败：{{ currentGeneration.errorMessage }}
              </div>
              <div v-else class="loading-message">
                ⏳ 生成中，请稍候...
              </div>
            </div>
          </div>
        </div>

        <!-- 方案评估配置 -->
        <div class="evaluation-section">
          <h3 class="section-title">🎯 业务评估配置 (使用 qwen-max 模型)</h3>
          
          <div class="form-group">
            <label class="form-label">评估提示词</label>
            <textarea 
              v-model="evaluationPrompt" 
              class="form-textarea"
              placeholder="请输入评估提示词，可以使用 {gen_result} 作为固定占位符引用上面生成的方案结果"
              rows="4"
            ></textarea>
            <div class="hint-text">
              💡 提示：使用 <code>{gen_result}</code> 占位符可以引用上面生成的方案结果。此配置将用于单次评估和批量生成评估。
            </div>
          </div>

          <div class="form-group">
            <label class="form-label">占位符变量（不含 {gen_result}）</label>
            <div class="placeholder-list">
              <div 
                v-for="(placeholder, index) in evaluationPlaceholders" 
                :key="index"
                class="placeholder-item"
              >
                <input 
                  v-model="placeholder.key" 
                  placeholder="变量名"
                  class="placeholder-input"
                />
                <span class="placeholder-separator">→</span>
                <textarea 
                  v-model="placeholder.value" 
                  placeholder="变量值"
                  class="placeholder-input"
                ></textarea>
                <button 
                  @click="removeEvaluationPlaceholder(index)"
                  class="btn-remove"
                  title="删除"
                >
                  ✕
                </button>
              </div>
              <button 
                @click="addEvaluationPlaceholder" 
                class="btn-add"
              >
                ➕ 添加占位符
              </button>
            </div>
          </div>

          <!-- 只有成功生成方案后才显示评估按钮 -->
          <button 
            v-if="currentGeneration && currentGeneration.status === 1"
            @click="evaluateSolution" 
            class="btn-primary"
            :disabled="evaluationLoading || !evaluationPrompt"
          >
            <span v-if="!evaluationLoading">📊 评估当前方案</span>
            <span v-else>⏳ 评估中...</span>
          </button>
          
          <div v-else class="hint-box">
            <span class="hint-icon">ℹ️</span>
            <span>请先生成方案，然后可以使用"📊 评估当前方案"按钮进行单次评估，或使用"🔄 批量生成与评估"进行多轮测试。</span>
          </div>

          <!-- 评估结果展示 -->
          <div v-if="currentEvaluations.length > 0" class="evaluations-list">
            <h4 class="result-title">评估结果</h4>
            <div 
              v-for="(evaluation, index) in currentEvaluations" 
              :key="evaluation.id"
              class="evaluation-item"
            >
              <div class="evaluation-header">
                <span class="evaluation-number">#{{ index + 1 }}</span>
                <span :class="getStatusClass(evaluation.status)">
                  {{ getStatusText(evaluation.status) }}
                </span>
                <span v-if="evaluation.score !== null && evaluation.score !== undefined" class="evaluation-score">
                  ⭐ {{ evaluation.score }} 分
                </span>
                <span class="evaluation-time">{{ evaluation.evaluationTime || 0 }}ms</span>
              </div>
              <div class="evaluation-content">
                <div v-if="evaluation.status === 1">
                  <!-- 尝试解析JSON格式的评估结果 -->
                  <div v-if="getParsedEvaluationResult(evaluation.evaluationResult)" class="parsed-evaluation">
                    <div v-if="getParsedEvaluationResult(evaluation.evaluationResult).评分依据" class="evaluation-criteria">
                      <h5 class="criteria-title">📊 评分依据</h5>
                      <div class="criteria-content">
                        {{ getParsedEvaluationResult(evaluation.evaluationResult).评分依据 }}
                      </div>
                    </div>
                    <div v-if="getParsedEvaluationResult(evaluation.evaluationResult).score !== undefined" class="evaluation-score-display">
                      <h5 class="score-title">⭐ 评分</h5>
                      <div class="score-content">
                        {{ getParsedEvaluationResult(evaluation.evaluationResult).score }} 分
                      </div>
                    </div>
                    <div v-if="getParsedEvaluationResult(evaluation.evaluationResult).优化建议" class="evaluation-suggestions">
                      <h5 class="suggestions-title">💡 建议</h5>
                      <div class="suggestions-content">
                        {{ getParsedEvaluationResult(evaluation.evaluationResult).优化建议 }}
                      </div>
                    </div>
                    <div class="raw-result-toggle">
                      <button @click="toggleRawResult(index)" class="toggle-btn">
                        {{ showRawResult[index] ? '隐藏' : '显示' }}原始结果
                      </button>
                    </div>
                    <div v-if="showRawResult[index]" class="raw-result">
                      <h5 class="raw-title">📄 原始结果</h5>
                      <pre class="raw-content">{{ evaluation.evaluationResult }}</pre>
                    </div>
                  </div>
                  <!-- 如果无法解析JSON，显示原始结果 -->
                  <div v-else class="raw-evaluation">
                    <pre>{{ evaluation.evaluationResult }}</pre>
                  </div>
                </div>
                <div v-else-if="evaluation.status === 2" class="error-message">
                  ❌ 评估失败：{{ evaluation.errorMessage }}
                </div>
                <div v-else class="loading-message">
                  ⏳ 评估中，请稍候...
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：历史记录 -->
      <div v-if="showHistory" class="right-panel">
        <h3 class="section-title">📋 历史记录</h3>
        <button @click="loadAllRecords" class="btn-secondary">刷新记录</button>
        
        <div class="history-list">
          <div 
            v-for="record in historyRecords" 
            :key="record.id"
            class="history-item"
            @click="loadRecord(record)"
            :class="{ 'active': currentGeneration && currentGeneration.id === record.id }"
          >
            <div class="history-header">
              <span :class="getStatusClass(record.status)">
                {{ getStatusText(record.status) }}
              </span>
              <span v-if="record.maxScore !== null && record.maxScore !== undefined" class="history-score">
                ⭐ {{ record.maxScore.toFixed(1) }}分
              </span>
              <span class="history-time">{{ formatTime(record.gmtCreated) }}</span>
            </div>
            <div class="history-prompt">
              {{ truncateText(record.prompt, 80) }}
            </div>
            <div v-if="record.evaluationCount > 0" class="history-evaluation-info">
              <span class="evaluation-count">评估{{ record.evaluationCount }}次</span>
              <span v-if="record.avgScore !== null && record.avgScore !== undefined" class="avg-score">
                平均{{ record.avgScore.toFixed(1) }}分
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 批量生成弹窗 -->
    <div v-if="showBatchModal" class="modal-overlay" @click="closeBatchModal">
      <div class="modal-content modal-content-small" @click.stop>
        <div class="modal-header">
          <h3>🔄 批量生成与评估</h3>
          <button @click="closeBatchModal" class="close-btn">✕</button>
        </div>
        
        <div class="modal-body">
          <div class="info-box">
            <div class="info-icon">💡</div>
            <div class="info-text">
              <p><strong>批量执行说明：</strong></p>
              <p>将使用当前页面的生成提示词和评估提示词，自动执行多轮生成和评估。</p>
              <p class="warning-text">请先确保下方的"方案评估"模块中已填写评估提示词。</p>
            </div>
          </div>
          
          <div class="form-group">
            <label class="form-label">批量标识</label>
            <input 
              v-model="batchIdentifier" 
              type="text"
              class="form-input"
              placeholder="批量标识（可选，默认自动生成）"
            />
            <div class="hint-text">
              用于标识本次批量操作，格式：yyMMddHHmmss，如：250115143022
            </div>
          </div>
          
          <div class="form-group">
            <label class="form-label">批量轮次</label>
            <input 
              v-model.number="batchRounds" 
              type="number" 
              min="1" 
              max="10"
              class="form-input"
              placeholder="请输入轮次（1-10）"
            />
            <div class="hint-text">
              将对相同的提示词执行 <strong>{{ batchRounds }}</strong> 轮生成和评估
            </div>
          </div>
          
          <div class="preview-box">
            <div class="preview-label">将使用以下配置：</div>
            <div class="preview-item">
              <span class="preview-key">批量标识：</span>
              <span class="preview-value">{{ batchIdentifier || '🔄 自动生成' }}</span>
            </div>
            <div class="preview-item">
              <span class="preview-key">生成提示词：</span>
              <span class="preview-value">{{ truncateText(generationPrompt, 50) }}</span>
            </div>
            <div class="preview-item">
              <span class="preview-key">评估提示词：</span>
              <span class="preview-value">{{ evaluationPrompt ? truncateText(evaluationPrompt, 50) : '❌ 未填写' }}</span>
            </div>
          </div>
        </div>
        
        <div class="modal-footer">
          <button @click="closeBatchModal" class="btn-cancel">取消</button>
          <button 
            @click="startBatchGeneration" 
            class="btn-confirm"
            :disabled="batchLoading || !evaluationPrompt || !batchRounds"
          >
            <span v-if="!batchLoading">✅ 开始批量执行</span>
            <span v-else>⏳ 执行中...</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { 
  generateSolution, 
  evaluateSolution, 
  getAllGenerationRecords, 
  getGenerationRecord, 
  getEvaluationRecord, 
  getEvaluationsByGenerationId, 
  batchGenerateAndEvaluate 
} from '../api/index.js'
import * as StorageUtils from '../utils/StorageUtils.js'

export default {
  name: 'SolutionGenerator',
  data() {
    return {
      // 生成相关
      generationPrompt: '',
      generationPlaceholders: [{ key: '', value: '' }],
      generationLoading: false,
      currentGeneration: null,
      
      // 评估相关
      evaluationPrompt: '',
      evaluationPlaceholders: [{ key: '', value: '' }],
      evaluationLoading: false,
      currentEvaluations: [],
      
      // 批量生成相关
      showBatchModal: false,
      batchRounds: 3,
      batchIdentifier: '',
      batchLoading: false,
      
      // 历史记录
      showHistory: true,
      historyRecords: [],
      
      // 轮询
      pollingTimer: null,
      historyPollingTimer: null,
      
      // 原始结果显示控制
      showRawResult: {}
    }
  },
  
  mounted() {
    // 从本地存储恢复数据
    this.loadFromLocalStorage()
    // 加载历史记录
    this.loadAllRecords()
  },
  
  watch: {
    // 监听生成提示词变化
    generationPrompt: {
      handler(val) {
        this.saveToLocalStorage('generationPrompt', val)
      },
      deep: true
    },
    
    // 监听生成占位符变化
    generationPlaceholders: {
      handler(val) {
        this.saveToLocalStorage('generationPlaceholders', val)
      },
      deep: true
    },
    
    // 监听评估提示词变化
    evaluationPrompt: {
      handler(val) {
        this.saveToLocalStorage('evaluationPrompt', val)
      },
      deep: true
    },
    
    // 监听评估占位符变化
    evaluationPlaceholders: {
      handler(val) {
        this.saveToLocalStorage('evaluationPlaceholders', val)
      },
      deep: true
    },
    
    // 监听批量轮次变化
    batchRounds: {
      handler(val) {
        this.saveToLocalStorage('batchRounds', val)
      }
    },
    
    // 监听批量标识变化
    batchIdentifier: {
      handler(val) {
        this.saveToLocalStorage('batchIdentifier', val)
      }
    }
  },
  
  beforeUnmount() {
    this.stopPolling()
    this.stopHistoryPolling()
  },
  
  methods: {
    // 添加生成占位符
    addGenerationPlaceholder() {
      this.generationPlaceholders.push({ key: '', value: '' })
    },
    
    // 移除生成占位符
    removeGenerationPlaceholder(index) {
      if (this.generationPlaceholders.length > 1) {
        this.generationPlaceholders.splice(index, 1)
      }
    },
    
    // 添加评估占位符
    addEvaluationPlaceholder() {
      this.evaluationPlaceholders.push({ key: '', value: '' })
    },
    
    // 移除评估占位符
    removeEvaluationPlaceholder(index) {
      if (this.evaluationPlaceholders.length > 1) {
        this.evaluationPlaceholders.splice(index, 1)
      }
    },
    
    // 生成方案
    async generateSolution() {
      try {
        this.generationLoading = true
        
        // 构建占位符变量Map
        const placeholderVars = {}
        this.generationPlaceholders.forEach(p => {
          if (p.key && p.value) {
            // 自动添加{}符号
            const key = p.key.startsWith('{') && p.key.endsWith('}') ? p.key : `{${p.key}}`
            placeholderVars[key] = p.value
          }
        })
        
        const recordId = await generateSolution({
          prompt: this.generationPrompt,
          placeholderVars: Object.keys(placeholderVars).length > 0 ? placeholderVars : null
        })
        
        // 开始轮询查询结果
        this.startPollingGenerationResult(recordId)
        
      } catch (error) {
        console.error('生成方案失败:', error)
        alert('生成方案失败: ' + (error.message || '未知错误'))
      } finally {
        this.generationLoading = false
      }
    },
    
    // 轮询查询生成结果
    startPollingGenerationResult(recordId) {
      this.stopPolling()
      
      const poll = async () => {
        try {
          const record = await getGenerationRecord(recordId)
          this.currentGeneration = record
          this.currentEvaluations = []
          
          // 如果还在生成中，继续轮询
          if (record.status === 0) {
            this.pollingTimer = setTimeout(poll, 2000)
          } else {
            // 刷新历史记录
            this.loadAllRecords()
          }
        } catch (error) {
          console.error('查询生成记录失败:', error)
        }
      }
      
      poll()
    },
    
    // 评估方案
    async evaluateSolution() {
      if (!this.currentGeneration || !this.currentGeneration.id) {
        alert('请先生成方案')
        return
      }
      
      try {
        this.evaluationLoading = true
        
        // 构建占位符变量Map
        const placeholderVars = {}
        this.evaluationPlaceholders.forEach(p => {
          if (p.key && p.value) {
            // 自动添加{}符号
            const key = p.key.startsWith('{') && p.key.endsWith('}') ? p.key : `{${p.key}}`
            placeholderVars[key] = p.value
          }
        })
        
        const recordId = await evaluateSolution({
          generationRecordId: this.currentGeneration.id,
          evaluationPrompt: this.evaluationPrompt,
          placeholderVars: Object.keys(placeholderVars).length > 0 ? placeholderVars : null
        })
        
        // 开始轮询查询结果
        this.startPollingEvaluationResult(recordId)
        
      } catch (error) {
        console.error('评估方案失败:', error)
        alert('评估方案失败: ' + (error.message || '未知错误'))
      } finally {
        this.evaluationLoading = false
      }
    },
    
    // 轮询查询评估结果
    startPollingEvaluationResult(recordId) {
      this.stopPolling()
      
      const poll = async () => {
        try {
          const record = await getEvaluationRecord(recordId)
          
          // 更新或添加到评估列表
          const index = this.currentEvaluations.findIndex(e => e.id === record.id)
          if (index >= 0) {
            this.currentEvaluations.splice(index, 1, record)
          } else {
            this.currentEvaluations.unshift(record)
          }
          
          // 如果还在评估中，继续轮询
          if (record.status === 0) {
            this.pollingTimer = setTimeout(poll, 2000)
          }
        } catch (error) {
          console.error('查询评估记录失败:', error)
        }
      }
      
      poll()
    },
    
    // 停止轮询
    stopPolling() {
      if (this.pollingTimer) {
        clearTimeout(this.pollingTimer)
        this.pollingTimer = null
      }
    },
    
    // 加载所有记录
    async loadAllRecords() {
      try {
        const records = await getAllGenerationRecords()
        this.historyRecords = records
      } catch (error) {
        console.error('加载历史记录失败:', error)
      }
    },
    
    // 加载某条记录
    async loadRecord(record) {
      try {
        this.currentGeneration = record
        
        // 加载该记录的所有评估
        const evaluations = await getEvaluationsByGenerationId(record.id)
        this.currentEvaluations = evaluations
      } catch (error) {
        console.error('加载记录失败:', error)
      }
    },
    
    // 获取状态样式类
    getStatusClass(status) {
      if (status === 0) return 'status-pending'
      if (status === 1) return 'status-success'
      if (status === 2) return 'status-error'
      return ''
    },
    
    // 获取状态文本
    getStatusText(status) {
      if (status === 0) return '进行中'
      if (status === 1) return '成功'
      if (status === 2) return '失败'
      return '未知'
    },
    
    // 格式化时间
    formatTime(timeStr) {
      if (!timeStr) return ''
      const date = new Date(timeStr)
      return date.toLocaleString('zh-CN', { 
        month: '2-digit', 
        day: '2-digit', 
        hour: '2-digit', 
        minute: '2-digit' 
      })
    },
    
    // 截断文本
    truncateText(text, maxLength) {
      if (!text) return ''
      if (text.length <= maxLength) return text
      return text.substring(0, maxLength) + '...'
    },
    
    // 批量生成相关方法
    openBatchModal() {
      // 检查是否填写了评估提示词
      if (!this.evaluationPrompt) {
        alert('请先在下方的"方案评估"模块中填写评估提示词，然后再进行批量生成')
        return
      }
      this.showBatchModal = true
    },
    
    closeBatchModal() {
      this.showBatchModal = false
    },
    
    async startBatchGeneration() {
      // 检查评估提示词
      if (!this.evaluationPrompt) {
        alert('请先在下方的"方案评估"模块中填写评估提示词')
        return
      }
      
      if (!this.batchRounds) {
        alert('请填写轮次')
        return
      }
      
      try {
        this.batchLoading = true
        
        // 构建占位符变量Map
        const generationPlaceholderVars = {}
        this.generationPlaceholders.forEach(p => {
          if (p.key && p.value) {
            const key = p.key.startsWith('{') && p.key.endsWith('}') ? p.key : `{${p.key}}`
            generationPlaceholderVars[key] = p.value
          }
        })
        
        const evaluationPlaceholderVars = {}
        this.evaluationPlaceholders.forEach(p => {
          if (p.key && p.value) {
            const key = p.key.startsWith('{') && p.key.endsWith('}') ? p.key : `{${p.key}}`
            evaluationPlaceholderVars[key] = p.value
          }
        })
        
        const message = await batchGenerateAndEvaluate({
          prompt: this.generationPrompt,
          placeholderVars: Object.keys(generationPlaceholderVars).length > 0 ? generationPlaceholderVars : null,
          evaluationPrompt: this.evaluationPrompt,
          evaluationPlaceholderVars: Object.keys(evaluationPlaceholderVars).length > 0 ? evaluationPlaceholderVars : null,
          rounds: this.batchRounds,
          batchIdentifier: this.batchIdentifier || null
        })
        
        alert(message || '批量任务已启动，请稍后在历史记录中查看结果')
        
        // 关闭弹窗
        this.closeBatchModal()
        
        // 开始轮询历史记录
        this.startHistoryPolling()
        
      } catch (error) {
        console.error('批量生成失败:', error)
        alert('批量生成失败: ' + (error.message || '未知错误'))
      } finally {
        this.batchLoading = false
      }
    },
    
    // 开始轮询历史记录
    startHistoryPolling() {
      this.stopHistoryPolling()
      
      const poll = async () => {
        try {
          await this.loadAllRecords()
          this.historyPollingTimer = setTimeout(poll, 5000) // 每5秒刷新一次
        } catch (error) {
          console.error('轮询历史记录失败:', error)
        }
      }
      
      poll()
      
      // 30秒后停止轮询
      setTimeout(() => {
        this.stopHistoryPolling()
      }, 30000)
    },
    
    // 停止历史记录轮询
    stopHistoryPolling() {
      if (this.historyPollingTimer) {
        clearTimeout(this.historyPollingTimer)
        this.historyPollingTimer = null
      }
    },
    
    // 保存到本地存储（使用 StorageUtils 支持命名空间）
    saveToLocalStorage(key, value) {
      try {
        const storageKey = `solutionGenerator_${key}`
        StorageUtils.setStorageValue(storageKey, value)
      } catch (error) {
        console.error('保存到本地存储失败:', error)
      }
    },
    
    // 从本地存储加载（使用 StorageUtils 支持命名空间）
    loadFromLocalStorage() {
      try {
        // 加载生成提示词
        const generationPrompt = StorageUtils.getStorageValue('solutionGenerator_generationPrompt')
        if (generationPrompt) {
          this.generationPrompt = generationPrompt
        }
        
        // 加载生成占位符
        const generationPlaceholders = StorageUtils.getStorageValue('solutionGenerator_generationPlaceholders')
        if (generationPlaceholders && generationPlaceholders.length > 0) {
          this.generationPlaceholders = generationPlaceholders
        }
        
        // 加载评估提示词
        const evaluationPrompt = StorageUtils.getStorageValue('solutionGenerator_evaluationPrompt')
        if (evaluationPrompt) {
          this.evaluationPrompt = evaluationPrompt
        }
        
        // 加载评估占位符
        const evaluationPlaceholders = StorageUtils.getStorageValue('solutionGenerator_evaluationPlaceholders')
        if (evaluationPlaceholders && evaluationPlaceholders.length > 0) {
          this.evaluationPlaceholders = evaluationPlaceholders
        }
        
        // 加载批量轮次
        const batchRounds = StorageUtils.getStorageValue('solutionGenerator_batchRounds')
        if (batchRounds) {
          this.batchRounds = batchRounds
        }
        
        // 加载批量标识
        const batchIdentifier = StorageUtils.getStorageValue('solutionGenerator_batchIdentifier')
        if (batchIdentifier) {
          this.batchIdentifier = batchIdentifier
        }
        
        console.log('✅ 已从本地存储恢复配置')
      } catch (error) {
        console.error('从本地存储加载失败:', error)
      }
    },
    
    // 清除本地存储（使用 StorageUtils 支持命名空间）
    clearLocalStorage() {
      try {
        StorageUtils.removeStorageValue('solutionGenerator_generationPrompt')
        StorageUtils.removeStorageValue('solutionGenerator_generationPlaceholders')
        StorageUtils.removeStorageValue('solutionGenerator_evaluationPrompt')
        StorageUtils.removeStorageValue('solutionGenerator_evaluationPlaceholders')
        StorageUtils.removeStorageValue('solutionGenerator_batchRounds')
        StorageUtils.removeStorageValue('solutionGenerator_batchIdentifier')
        console.log('✅ 已清除本地存储')
      } catch (error) {
        console.error('清除本地存储失败:', error)
      }
    },
    
    // 清空所有配置
    clearAllConfig() {
      if (confirm('确定要清空所有配置吗？\n\n这将清空：\n- 生成提示词和占位符\n- 评估提示词和占位符\n- 批量轮次设置')) {
        // 清空数据
        this.generationPrompt = ''
        this.generationPlaceholders = [{ key: '', value: '' }]
        this.evaluationPrompt = ''
        this.evaluationPlaceholders = [{ key: '', value: '' }]
        this.batchRounds = 3
        this.batchIdentifier = ''
        
        // 清除本地存储
        this.clearLocalStorage()
        
        alert('✅ 配置已清空')
      }
    },
    
    // 解析评估结果JSON
    getParsedEvaluationResult(evaluationResult) {
      if (!evaluationResult) return null
      
      try {
        // 尝试解析JSON
        const parsed = JSON.parse(evaluationResult)
        return parsed
      } catch (error) {
        // 如果解析失败，返回null
        return null
      }
    },
    
    // 切换原始结果显示
    toggleRawResult(index) {
      this.showRawResult = { ...this.showRawResult, [index]: !this.showRawResult[index] }
    }
  }
}
</script>

<style scoped>
.solution-generator {
  padding: 20px;
  background: #f5f7fa;
  height: 100vh;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.header-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
  flex-shrink: 0;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.toolbar-left h2 {
  margin: 0;
  color: #2c3e50;
  font-size: 24px;
}

.auto-save-badge {
  padding: 4px 12px;
  background: #27ae60;
  color: white;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.5px;
}

.clear-btn {
  padding: 10px 20px;
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
}

.clear-btn:hover {
  background: #c0392b;
}

.settings-btn {
  padding: 10px 20px;
  background: #3498db;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
}

.settings-btn:hover {
  background: #2980b9;
}

.main-content {
  display: flex;
  gap: 20px;
  flex: 1;
  min-height: 0;
}

.left-panel {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  height: 100%;
}

.right-panel {
  width: 350px;
  background: white;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  height: 100%;
  overflow-y: auto;
  flex-shrink: 0;
}

.generation-section,
.evaluation-section {
  background: white;
  padding: 25px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
}

.section-title {
  margin: 0 0 20px 0;
  color: #2c3e50;
  font-size: 18px;
  font-weight: 600;
  padding-bottom: 10px;
  border-bottom: 2px solid #ecf0f1;
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  display: block;
  margin-bottom: 8px;
  color: #34495e;
  font-weight: 500;
  font-size: 14px;
}

.form-textarea {
  width: 100%;
  padding: 12px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  font-family: 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
  resize: vertical;
  transition: border-color 0.3s;
}

.form-textarea:focus {
  outline: none;
  border-color: #3498db;
}

.placeholder-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.placeholder-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.placeholder-input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  font-size: 14px;
  transition: border-color 0.3s;
}

.placeholder-input:focus {
  outline: none;
  border-color: #3498db;
}

.placeholder-separator {
  color: #7f8c8d;
  font-weight: bold;
}

.btn-remove {
  padding: 6px 12px;
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
}

.btn-remove:hover {
  background: #c0392b;
}

.btn-add {
  padding: 8px 16px;
  background: #2ecc71;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
  align-self: flex-start;
}

.btn-add:hover {
  background: #27ae60;
}

.btn-primary {
  padding: 12px 24px;
  background: #3498db;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 16px;
  font-weight: 500;
  transition: background 0.3s;
  width: 100%;
}

.btn-primary:hover:not(:disabled) {
  background: #2980b9;
}

.btn-primary:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

.btn-secondary {
  padding: 8px 16px;
  background: #95a5a6;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
  width: 100%;
  margin-bottom: 15px;
}

.btn-secondary:hover {
  background: #7f8c8d;
}

.hint-text {
  margin-top: 8px;
  font-size: 13px;
  color: #7f8c8d;
}

.hint-text code {
  padding: 2px 6px;
  background: #ecf0f1;
  border-radius: 3px;
  font-family: 'Courier New', monospace;
  color: #e74c3c;
}

.result-section {
  margin-top: 25px;
  padding-top: 25px;
  border-top: 2px solid #ecf0f1;
}

.result-title {
  margin: 0 0 15px 0;
  color: #2c3e50;
  font-size: 16px;
  font-weight: 600;
}

.result-info {
  display: flex;
  gap: 20px;
  margin-bottom: 15px;
  padding: 10px;
  background: #f8f9fa;
  border-radius: 6px;
  flex-wrap: wrap;
}

.info-item {
  font-size: 14px;
  color: #34495e;
}

.result-content {
  background: #f8f9fa;
  border: 1px solid #e1e8ed;
  border-radius: 6px;
  padding: 15px;
  max-height: 400px;
  overflow-y: auto;
}

.result-content pre {
  margin: 0;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
  color: #2c3e50;
}

.evaluations-list {
  margin-top: 25px;
  padding-top: 25px;
  border-top: 2px solid #ecf0f1;
}

.evaluation-item {
  margin-bottom: 20px;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 6px;
  border: 1px solid #e1e8ed;
}

.evaluation-header {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid #e1e8ed;
}

.evaluation-number {
  font-weight: bold;
  color: #3498db;
}

.evaluation-score {
  font-weight: 600;
  color: #f39c12;
  font-size: 14px;
  padding: 4px 12px;
  background: #fef8e7;
  border-radius: 20px;
  border: 1px solid #f39c12;
}

.evaluation-time {
  margin-left: auto;
  font-size: 13px;
  color: #7f8c8d;
}

.evaluation-content pre {
  margin: 0;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
  color: #2c3e50;
}

.status-pending {
  color: #f39c12;
  font-weight: 600;
}

.status-success {
  color: #27ae60;
  font-weight: 600;
}

.status-error {
  color: #e74c3c;
  font-weight: 600;
}

.error-message {
  color: #e74c3c;
  padding: 10px;
  background: #fee;
  border-radius: 4px;
  font-size: 14px;
}

.loading-message {
  color: #f39c12;
  padding: 10px;
  background: #fef8e7;
  border-radius: 4px;
  font-size: 14px;
}

.history-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.history-item {
  padding: 12px;
  background: #f8f9fa;
  border: 2px solid #e1e8ed;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
}

.history-item:hover {
  background: #ecf0f1;
  border-color: #3498db;
}

.history-item.active {
  background: #e3f2fd;
  border-color: #3498db;
}

.history-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 13px;
}

.history-time {
  color: #7f8c8d;
  font-size: 12px;
}

.history-prompt {
  font-size: 13px;
  color: #34495e;
  line-height: 1.4;
  word-break: break-all;
}

.history-score {
  font-weight: 600;
  color: #f39c12;
  font-size: 12px;
  padding: 2px 8px;
  background: #fef8e7;
  border-radius: 12px;
  border: 1px solid #f39c12;
}

.history-evaluation-info {
  margin-top: 6px;
  display: flex;
  gap: 10px;
  font-size: 11px;
  color: #7f8c8d;
}

.evaluation-count {
  color: #3498db;
  font-weight: 500;
}

.avg-score {
  color: #27ae60;
  font-weight: 500;
}

/* 按钮组 */
.button-group {
  display: flex;
  gap: 10px;
  margin-bottom: 15px;
}

.button-group .btn-primary {
  flex: 1;
}

.btn-secondary-action {
  flex: 1;
  padding: 12px 24px;
  background: #9b59b6;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 16px;
  font-weight: 500;
  transition: background 0.3s;
}

.btn-secondary-action:hover:not(:disabled) {
  background: #8e44ad;
}

.btn-secondary-action:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

/* 弹窗样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.modal-content {
  background: white;
  border-radius: 12px;
  width: 90%;
  max-width: 600px;
  max-height: 90vh;
  overflow-y: auto;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 25px;
  border-bottom: 2px solid #ecf0f1;
}

.modal-header h3 {
  margin: 0;
  color: #2c3e50;
  font-size: 20px;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  color: #7f8c8d;
  cursor: pointer;
  padding: 0;
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: all 0.3s;
}

.close-btn:hover {
  background: #ecf0f1;
  color: #e74c3c;
}

.modal-body {
  padding: 25px;
}

.modal-footer {
  padding: 20px 25px;
  border-top: 2px solid #ecf0f1;
  display: flex;
  gap: 10px;
  justify-content: flex-end;
}

.form-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  font-size: 14px;
  transition: border-color 0.3s;
}

.form-input:focus {
  outline: none;
  border-color: #3498db;
}

.btn-cancel {
  padding: 10px 20px;
  background: #95a5a6;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
}

.btn-cancel:hover {
  background: #7f8c8d;
}

.btn-confirm {
  padding: 10px 20px;
  background: #27ae60;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: background 0.3s;
}

.btn-confirm:hover:not(:disabled) {
  background: #229954;
}

.btn-confirm:disabled {
  background: #95a5a6;
  cursor: not-allowed;
}

/* 小弹窗 */
.modal-content-small {
  max-width: 500px;
}

/* 信息提示框 */
.info-box {
  display: flex;
  gap: 15px;
  padding: 15px;
  background: #e8f4fd;
  border-left: 4px solid #3498db;
  border-radius: 6px;
  margin-bottom: 20px;
}

.info-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.info-text {
  flex: 1;
}

.info-text p {
  /* margin: 0 0 8px 0; */
  color: #2c3e50;
  font-size: 14px;
  line-height: 1.6;
}

.info-text p:last-child {
  margin-bottom: 0;
}

.warning-text {
  color: #e74c3c;
  font-weight: 500;
}

/* 预览框 */
.preview-box {
  margin-top: 20px;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 6px;
  border: 1px solid #e1e8ed;
}

.preview-label {
  font-size: 13px;
  color: #7f8c8d;
  margin-bottom: 10px;
  font-weight: 500;
}

.preview-item {
  display: flex;
  gap: 10px;
  margin-bottom: 8px;
  font-size: 13px;
}

.preview-item:last-child {
  margin-bottom: 0;
}

.preview-key {
  color: #7f8c8d;
  font-weight: 500;
  white-space: nowrap;
}

.preview-value {
  color: #2c3e50;
  word-break: break-all;
}

/* 提示框 */
.hint-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 15px;
  background: #fff3cd;
  border: 1px solid #ffc107;
  border-radius: 6px;
  color: #856404;
  font-size: 14px;
  line-height: 1.5;
}

.hint-icon {
  font-size: 20px;
  flex-shrink: 0;
}

/* 解析后的评估结果样式 */
.parsed-evaluation {
  background: #f8f9fa;
  border-radius: 8px;
  padding: 15px;
  border: 1px solid #e1e8ed;
}

.evaluation-criteria,
.evaluation-score-display,
.evaluation-suggestions {
  margin-bottom: 15px;
  padding: 12px;
  background: white;
  border-radius: 6px;
  border-left: 4px solid #3498db;
}

.evaluation-score-display {
  border-left-color: #f39c12;
}

.evaluation-suggestions {
  border-left-color: #27ae60;
}

.criteria-title,
.score-title,
.suggestions-title {
  /* margin: 0 0 8px 0; */
  font-size: 14px;
  font-weight: 600;
  color: #2c3e50;
}

.criteria-content,
.score-content,
.suggestions-content {
  font-size: 14px;
  line-height: 1.6;
  color: #34495e;
  white-space: pre-wrap;
  word-wrap: break-word;
}

.raw-result-toggle {
  margin: 15px 0;
  text-align: center;
}

.toggle-btn {
  padding: 6px 12px;
  background: #95a5a6;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  transition: background 0.3s;
}

.toggle-btn:hover {
  background: #7f8c8d;
}

.raw-result {
  margin-top: 15px;
  padding: 12px;
  background: #f1f2f6;
  border-radius: 6px;
  border: 1px solid #d1d8e0;
}

.raw-title {
  /* margin: 0 0 8px 0; */
  font-size: 13px;
  font-weight: 600;
  color: #7f8c8d;
}

.raw-content {
  margin: 0;
  font-size: 12px;
  line-height: 1.4;
  color: #2c3e50;
  white-space: pre-wrap;
  word-wrap: break-word;
  max-height: 200px;
  overflow-y: auto;
}

.raw-evaluation {
  background: #f8f9fa;
  border-radius: 6px;
  padding: 15px;
  border: 1px solid #e1e8ed;
}

.raw-evaluation pre {
  margin: 0;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
  color: #2c3e50;
}
</style>

