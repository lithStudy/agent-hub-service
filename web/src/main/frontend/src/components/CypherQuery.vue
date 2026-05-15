<template>
  <div class="cypher-query">
    <!-- 头部工具栏 -->
    <div class="header-toolbar">
      <div class="toolbar-left">
        <h2>🔧 Neo4j Cypher查询</h2>
      </div>
    </div>

    <!-- 查询输入区域 -->
    <div class="query-input-section">
      <div class="input-container">
        <label class="input-label">Cypher查询语句</label>
        <textarea
          v-model="cypherStatement"
          class="cypher-input"
          placeholder="请输入Cypher查询或操作语句，支持多条命令（用分号分隔）：&#10;&#10;查询示例：&#10;MATCH (a)-[r]->(b) RETURN a, r, b LIMIT 20&#10;&#10;操作示例：&#10;CREATE (n:Person {name: '张三', age: 30})&#10;&#10;多条命令示例：&#10;CREATE (n:Person {name: '李四'});&#10;MATCH (n:Person {name: '李四'}) RETURN n"
          rows="6"
        ></textarea>
      </div>
      <div class="limit-selector">
        <label class="limit-label">返回数量限制：</label>
        <select v-model="limitCount" class="limit-select">
          <option :value="20">20</option>
          <option :value="100">100</option>
          <option :value="1000">1000</option>          
        </select>
      </div>
      <div class="button-group">
        <button @click="executeQuery" :disabled="isLoading || !cypherStatement.trim()" class="query-btn primary">
          {{ isLoading ? '执行中...' : '▶️ 执行' }}
        </button>
        <button @click="clearQuery" class="query-btn">🗑️ 清空</button>
      </div>
    </div>

    <!-- 错误提示 -->
    <div v-if="error" class="error-message">
      <span class="error-icon">❌</span>
      <div class="error-content">
        <div class="error-title">执行失败</div>
        <div class="error-details">{{ error }}</div>
      </div>
    </div>

    <!-- 结果区域 -->
    <div v-if="queryResult" class="result-section">
      <!-- 结果统计 -->
      <div class="result-stats">
        <div v-if="queryResult?.isWriteOperation" class="stat-item">
          <span class="stat-label">操作类型：</span>
          <span class="stat-value write-operation">写操作</span>
        </div>
        <div v-if="queryResult?.isWriteOperation && queryResult?.affectedRows !== null" class="stat-item">
          <span class="stat-label">影响行数：</span>
          <span class="stat-value">{{ queryResult.affectedRows }}</span>
        </div>
        <div v-if="queryResult?.commandCount && queryResult.commandCount > 1" class="stat-item">
          <span class="stat-label">执行命令数：</span>
          <span class="stat-value">{{ queryResult.commandCount }}</span>
        </div>
        <div v-if="queryResult?.recordCount !== null && queryResult.recordCount > 0" class="stat-item">
          <span class="stat-label">查询记录数：</span>
          <span class="stat-value">{{ queryResult.recordCount }}</span>
        </div>
        <div v-if="queryResult?.nodeCount !== null && queryResult.nodeCount > 0" class="stat-item">
          <span class="stat-label">节点数：</span>
          <span class="stat-value">{{ queryResult.nodeCount }}</span>
        </div>
        <div v-if="queryResult?.edgeCount !== null && queryResult.edgeCount > 0" class="stat-item">
          <span class="stat-label">边数：</span>
          <span class="stat-value">{{ queryResult.edgeCount }}</span>
        </div>
      </div>

      <!-- 多条命令时显示Tab页 -->
      <div v-if="queryResult?.commandResults && queryResult.commandResults.length > 1" class="command-tabs">
        <div class="tabs-header">
          <button
            v-for="(cmdResult, index) in queryResult.commandResults"
            :key="index"
            @click="activeTabIndex = index"
            :class="{ active: activeTabIndex === index }"
            class="tab-btn"
          >
            <span class="tab-label">命令 {{ cmdResult.index }}</span>
            <span v-if="cmdResult.isWriteOperation" class="tab-badge write">写</span>
            <span v-else-if="cmdResult.recordCount > 0" class="tab-badge query">{{ cmdResult.recordCount }}条</span>
          </button>
        </div>
      </div>

      <!-- 视图切换（有查询结果时显示） -->
      <div v-if="currentCommandResult && (!currentCommandResult.isWriteOperation || (currentCommandResult.recordCount && currentCommandResult.recordCount > 0))" class="view-toggle">
        <button 
          @click="viewMode = 'graph'" 
          :class="{ active: viewMode === 'graph' }"
          class="toggle-btn"
        >
          📊 图谱视图
        </button>
        <button 
          @click="viewMode = 'table'" 
          :class="{ active: viewMode === 'table' }"
          class="toggle-btn"
        >
          📋 表格视图
        </button>
      </div>
      
      <!-- 写操作成功提示 -->
      <div v-if="currentCommandResult?.isWriteOperation" class="write-operation-success">
        <div class="success-icon">✅</div>
        <div class="success-message">
          <p class="success-title">操作执行成功！</p>
          <p class="success-details">
            <span v-if="currentCommandResult.affectedRows !== null">
              影响 <strong>{{ currentCommandResult.affectedRows }}</strong> 行数据
            </span>
          </p>
          <p v-if="currentCommandResult.command" class="command-preview">
            <strong>执行的命令：</strong>
            <code>{{ truncateCommand(currentCommandResult.command) }}</code>
          </p>
        </div>
      </div>

      <!-- 图谱视图（有查询结果时显示） -->
      <div v-if="currentCommandResult && (!currentCommandResult.isWriteOperation || (currentCommandResult.recordCount && currentCommandResult.recordCount > 0)) && viewMode === 'graph'" class="graph-view">
        <div ref="graphContainer" class="graph-container"></div>
        <div v-if="currentCommandResult && currentCommandResult.nodeCount === 0 && currentCommandResult.edgeCount === 0" class="empty-graph">
          <p>查询结果中没有节点和关系，无法显示图谱</p>
          <p class="hint">提示：请确保Cypher查询返回了节点或关系对象，例如：MATCH (n) RETURN n</p>
        </div>
        
        <!-- 属性面板 -->
        <div v-if="showPropertiesPanel && selectedElement" class="properties-panel">
          <div class="properties-header">
            <h3 class="properties-title">
              {{ selectedElement.type === 'node' ? '📌 节点属性' : '🔗 边属性' }}
            </h3>
            <button @click="closePropertiesPanel" class="close-btn">×</button>
          </div>
          <div class="properties-content">
            <div v-if="selectedElement.type === 'node'" class="property-group">
              <div class="property-item">
                <span class="property-label">ID:</span>
                <span class="property-value">{{ selectedElement.data.id }}</span>
              </div>
              <div class="property-item">
                <span class="property-label">标签:</span>
                <span class="property-value">{{ selectedElement.data.label }}</span>
              </div>
              <div class="property-item">
                <span class="property-label">类型:</span>
                <span class="property-value">{{ selectedElement.data.type }}</span>
              </div>
              <div v-if="selectedElement.data.properties" class="property-section">
                <div class="property-section-title">属性:</div>
                <div v-for="(value, key) in selectedElement.data.properties" :key="key" class="property-item">
                  <span class="property-label">{{ key }}:</span>
                  <span class="property-value">{{ formatPropertyValue(value) }}</span>
                </div>
              </div>
            </div>
            <div v-else class="property-group">
              <div class="property-item">
                <span class="property-label">ID:</span>
                <span class="property-value">{{ selectedElement.data.id }}</span>
              </div>
              <div class="property-item">
                <span class="property-label">类型:</span>
                <span class="property-value">{{ selectedElement.data.label }}</span>
              </div>
              <div class="property-item">
                <span class="property-label">起始节点:</span>
                <span class="property-value">{{ selectedElement.data.source }}</span>
              </div>
              <div class="property-item">
                <span class="property-label">目标节点:</span>
                <span class="property-value">{{ selectedElement.data.target }}</span>
              </div>
              <div v-if="selectedElement.data.properties" class="property-section">
                <div class="property-section-title">属性:</div>
                <div v-for="(value, key) in selectedElement.data.properties" :key="key" class="property-item">
                  <span class="property-label">{{ key }}:</span>
                  <span class="property-value">{{ formatPropertyValue(value) }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 表格视图（有查询结果时显示） -->
      <div v-if="currentCommandResult && (!currentCommandResult.isWriteOperation || (currentCommandResult.recordCount && currentCommandResult.recordCount > 0)) && viewMode === 'table'" class="table-view">
        <div v-if="!currentCommandResult || !currentCommandResult.records || currentCommandResult.records.length === 0" class="empty-table">
          <p>查询结果为空</p>
        </div>
        <div v-else class="table-container">
          <div v-if="currentCommandResult.command" class="command-info">
            <strong>执行的命令：</strong>
            <code>{{ currentCommandResult.command }}</code>
          </div>
          <table class="result-table">
            <thead>
              <tr>
                <th v-for="(value, key) in getTableHeaders(currentCommandResult.records)" :key="key" class="table-header">
                  {{ key }}
                </th>
                <th class="table-header action-header">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(record, index) in (currentCommandResult?.records || [])" :key="index" class="table-row">
                <td 
                  v-for="(value, key) in getTableHeaders(currentCommandResult.records)" 
                  :key="key" 
                  class="table-cell"
                  :title="getFullCellValue(record[key])"
                >
                  {{ formatCellValue(record[key]) }}
                </td>
                <td class="table-cell action-cell">
                  <button 
                    @click="copyRowData(record, index, $event)" 
                    class="copy-btn"
                    :title="'复制整行数据'"
                  >
                    📋 复制
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import cytoscape from 'cytoscape'
import { executeCypherQuery } from '../api/index.js'

const cypherStatement = ref('')
const isLoading = ref(false)
const error = ref(null)
const queryResult = ref(null)
const activeTabIndex = ref(0)
const viewMode = ref('graph')
const graphContainer = ref(null)
const showPropertiesPanel = ref(false)
const selectedElement = ref(null)
const limitCount = ref(20)
let cy = null

// 计算当前选中的命令结果
const currentCommandResult = computed(() => {
  if (!queryResult.value) {
    return null
  }
  
  // 如果有多条命令结果，返回当前选中的tab对应的结果
  if (queryResult.value.commandResults && queryResult.value.commandResults.length > 0) {
    return queryResult.value.commandResults[activeTabIndex.value] || null
  }
  
  // 如果没有commandResults，使用旧的格式（向后兼容）
  return {
    index: 1,
    command: '',
    isWriteOperation: queryResult.value.isWriteOperation || false,
    affectedRows: queryResult.value.affectedRows,
    records: queryResult.value.records || [],
    recordCount: queryResult.value.recordCount || 0,
    nodes: queryResult.value.nodes || [],
    edges: queryResult.value.edges || [],
    nodeCount: queryResult.value.nodeCount || 0,
    edgeCount: queryResult.value.edgeCount || 0
  }
})

// 检测是否为写操作
const isWriteOperation = (query) => {
  if (!query || !query.trim()) {
    return false
  }
  
  const upperQuery = query.toUpperCase()
  const writeKeywords = ['CREATE', 'DELETE', 'DETACH DELETE', 'SET', 'REMOVE', 'MERGE', 'DROP']
  
  for (const keyword of writeKeywords) {
    const pattern = new RegExp(`\\b${keyword}\\b`, 'i')
    if (pattern.test(query)) {
      return true
    }
  }
  
  return false
}

// 检测是否为CALL语句
const isCallStatement = (query) => {
  if (!query || !query.trim()) {
    return false
  }
  // 检测是否以CALL开头（忽略大小写和前面的空白）
  const callRegex = /^\s*CALL\s+/i
  return callRegex.test(query)
}

// 检测CALL语句是否有YIELD和RETURN
const hasYieldAndReturn = (query) => {
  const upperQuery = query.toUpperCase()
  // 检测是否包含YIELD和RETURN
  const hasYield = /\bYIELD\b/.test(upperQuery)
  const hasReturn = /\bRETURN\b/.test(upperQuery)
  return hasYield && hasReturn
}

// 为单条查询命令添加或更新LIMIT子句（仅对查询操作）
const addLimitToSingleCommand = (command) => {
  const trimmedCommand = command.trim()
  if (!trimmedCommand) {
    return trimmedCommand
  }

  // 如果是写操作，不添加LIMIT
  if (isWriteOperation(trimmedCommand)) {
    return trimmedCommand
  }

  // 如果是CALL语句，需要特殊处理
  if (isCallStatement(trimmedCommand)) {
    // 如果CALL语句没有YIELD和RETURN，不添加LIMIT（因为无法确定输出字段）
    if (!hasYieldAndReturn(trimmedCommand)) {
      return trimmedCommand
    }
    // 如果有YIELD和RETURN，可以添加LIMIT
  }

  // 使用正则表达式匹配LIMIT子句（不区分大小写，支持各种格式）
  const limitRegex = /\s+LIMIT\s+\d+\s*$/i
  const hasLimit = limitRegex.test(trimmedCommand)

  if (hasLimit) {
    // 如果已有LIMIT，替换为新的值
    return trimmedCommand.replace(limitRegex, ` LIMIT ${limitCount.value}`)
  } else {
    // 如果没有LIMIT，在末尾添加
    return trimmedCommand + ` LIMIT ${limitCount.value}`
  }
}

// 自动添加或更新LIMIT子句（支持多条命令，每条命令单独处理）
const addLimitToQuery = (query) => {
  const trimmedQuery = query.trim()
  if (!trimmedQuery) {
    return trimmedQuery
  }

  // 分割多条命令（以分号分隔，但需要考虑字符串中的分号）
  const commands = []
  let currentCommand = ''
  let inString = false
  let stringChar = null

  for (let i = 0; i < trimmedQuery.length; i++) {
    const char = trimmedQuery[i]
    
    // 检测字符串开始/结束
    if ((char === '\'' || char === '"') && (i === 0 || trimmedQuery[i - 1] !== '\\')) {
      if (!inString) {
        inString = true
        stringChar = char
      } else if (char === stringChar) {
        inString = false
        stringChar = null
      }
    }
    
    // 如果不在字符串中，遇到分号则分割命令
    if (!inString && char === ';') {
      const command = currentCommand.trim()
      if (command) {
        commands.push(command)
      }
      currentCommand = ''
    } else {
      currentCommand += char
    }
  }
  
  // 添加最后一条命令
  const lastCommand = currentCommand.trim()
  if (lastCommand) {
    commands.push(lastCommand)
  }

  // 如果只有一条命令，直接处理
  if (commands.length === 1) {
    return addLimitToSingleCommand(commands[0])
  }

  // 多条命令，分别处理每条命令
  const processedCommands = commands.map(cmd => {
    // 检查是否是RETURN子句的后续部分（LIMIT、ORDER BY、SKIP）
    const upperCmd = cmd.toUpperCase().trim()
    const returnClauseKeywords = ['LIMIT', 'ORDER', 'SKIP']
    const isReturnClause = returnClauseKeywords.some(keyword => upperCmd.startsWith(keyword))
    
    // 如果是RETURN子句的后续部分，不单独处理（会被合并到前一条命令）
    if (isReturnClause) {
      return cmd
    }
    
    // 否则为每条命令添加LIMIT
    return addLimitToSingleCommand(cmd)
  })

  // 重新组合命令
  return processedCommands.join('; ')
}

// 执行查询
const executeQuery = async () => {
  if (!cypherStatement.value.trim()) {
    error.value = '请输入Cypher查询语句'
    return
  }

  isLoading.value = true
  error.value = null
  queryResult.value = null
  activeTabIndex.value = 0

  // 清除旧图形
  if (cy) {
    cy.destroy()
    cy = null
  }

  try {
    // 自动添加LIMIT子句
    const queryWithLimit = addLimitToQuery(cypherStatement.value)
    
    const result = await executeCypherQuery({
      cypher: queryWithLimit,
      parameters: {}
    })
    queryResult.value = result

    // 延迟渲染图形，确保DOM已更新
    if (viewMode.value === 'graph') {
      await nextTick()
      setTimeout(() => {
        renderGraph()
      }, 200)
    }
  } catch (err) {
    // 提取详细的错误信息
    let errorMessage = '查询失败，请稍后重试'
    
    if (err.response && err.response.data) {
      // HTTP响应错误，尝试从响应数据中提取错误信息
      const responseData = err.response.data
      
      // 优先使用message字段
      if (responseData.message) {
        errorMessage = responseData.message
      } 
      // 其次尝试error字段
      else if (responseData.error) {
        errorMessage = typeof responseData.error === 'string' 
          ? responseData.error 
          : (responseData.error.message || JSON.stringify(responseData.error))
      } 
      // 如果responseData本身是字符串
      else if (typeof responseData === 'string') {
        errorMessage = responseData
      }
      // 尝试从success: false格式中提取
      else if (responseData.success === false && responseData.message) {
        errorMessage = responseData.message
      }
      // 如果都没有，尝试序列化整个响应数据（用于调试）
      else {
        try {
          const dataStr = JSON.stringify(responseData)
          if (dataStr && dataStr !== '{}') {
            errorMessage = `服务器返回错误: ${dataStr}`
          }
        } catch (e) {
          // 序列化失败，使用默认消息
        }
      }
    } 
    // 网络错误或其他错误
    else if (err.message) {
      errorMessage = err.message
    } 
    // 字符串类型的错误
    else if (typeof err === 'string') {
      errorMessage = err
    }
    
    // 如果错误信息为空，使用默认消息
    if (!errorMessage || errorMessage.trim() === '') {
      errorMessage = '查询失败，请稍后重试'
    }
    
    error.value = errorMessage
    console.error('Cypher查询执行失败:', err)
  } finally {
    isLoading.value = false
  }
}

// 清空查询
const clearQuery = () => {
  cypherStatement.value = ''
  queryResult.value = null
  error.value = null
  if (cy) {
    cy.destroy()
    cy = null
  }
}

// 渲染图谱
const renderGraph = () => {
  if (!graphContainer.value || !currentCommandResult.value) {
    return
  }

  // 如果没有节点和边，不渲染
  if (currentCommandResult.value.nodeCount === 0 && currentCommandResult.value.edgeCount === 0) {
    return
  }

  // 确保容器有尺寸
  const containerRect = graphContainer.value.getBoundingClientRect()
  if (containerRect.width === 0 || containerRect.height === 0) {
    // 容器没有尺寸，延迟重试
    setTimeout(() => renderGraph(), 100)
    return
  }

  // 清除旧图形
  if (cy) {
    cy.destroy()
  }

  // 构建节点和边数据，保留原始数据用于属性显示
  const nodes = currentCommandResult.value.nodes.map(node => ({
    data: {
      id: node.id,
      label: node.label || node.type || 'Unknown',
      type: node.type || 'Unknown',
      properties: node.properties || {}
    },
    style: {
      'background-color': getNodeColor(node.type),
      'shape': 'ellipse'
    }
  }))

  const edges = currentCommandResult.value.edges.map(edge => ({
    data: {
      id: edge.id,
      source: edge.source,
      target: edge.target,
      label: edge.type || 'RELATED',
      properties: edge.properties || {}
    }
  }))

  // 初始化 Cytoscape
  cy = cytoscape({
    container: graphContainer.value,
    elements: {
      nodes: nodes,
      edges: edges
    },
    style: [
      {
        selector: 'node',
        style: {
          'label': 'data(label)',
          'text-valign': 'center',
          'text-halign': 'center',
          'font-size': '11px',
          'color': '#fff',
          'text-outline-color': '#333',
          'text-outline-width': 1.5,
          'background-color': '#666',
          'width': 50,
          'height': 50
        }
      },
      {
        selector: 'edge',
        style: {
          'label': 'data(label)',
          'curve-style': 'bezier',
          'target-arrow-shape': 'triangle',
          'line-color': '#999',
          'target-arrow-color': '#999',
          'width': 1.5,
          'font-size': '9px',
          'text-rotation': 'autorotate',
          'text-margin-y': -8
        }
      }
    ],
    layout: {
      name: 'breadthfirst',
      directed: true,
      spacingFactor: 1.2,
      padding: 20
    }
  })

  // 添加交互
  cy.on('tap', 'node', (evt) => {
    const node = evt.target
    const nodeData = node.data()
    // 从 currentCommandResult 中找到完整的节点数据
    const fullNodeData = currentCommandResult.value.nodes.find(n => n.id === nodeData.id)
    if (fullNodeData) {
      selectedElement.value = {
        type: 'node',
        data: {
          id: fullNodeData.id,
          label: fullNodeData.label || fullNodeData.type || 'Unknown',
          type: fullNodeData.type || 'Unknown',
          properties: fullNodeData.properties || {}
        }
      }
      showPropertiesPanel.value = true
    }
  })

  cy.on('tap', 'edge', (evt) => {
    const edge = evt.target
    const edgeData = edge.data()
    // 从 currentCommandResult 中找到完整的边数据
    const fullEdgeData = currentCommandResult.value.edges.find(e => e.id === edgeData.id)
    if (fullEdgeData) {
      selectedElement.value = {
        type: 'edge',
        data: {
          id: fullEdgeData.id,
          source: fullEdgeData.source,
          target: fullEdgeData.target,
          label: fullEdgeData.type || 'RELATED',
          properties: fullEdgeData.properties || {}
        }
      }
      showPropertiesPanel.value = true
    }
  })
  
  // 点击空白区域关闭属性面板
  cy.on('tap', (evt) => {
    if (evt.target === cy) {
      closePropertiesPanel()
    }
  })
}

// 获取节点颜色
const getNodeColor = (nodeType) => {
  if (!nodeType) return '#666'
  
  // 根据节点类型返回不同颜色
  const colorMap = {
    '疾病': '#ff6b6b',
    '症状': '#ffa94d',
    '药物': '#51cf66',
    '检查项目': '#4dabf7',
    '治疗方法': '#845ef7',
    '运动方式': '#20c997',
    '运动类型': '#20c997',
    '运动强度': '#20c997',
    '运动注意事项': '#20c997',
    '食材': '#ffd43b'
  }
  
  return colorMap[nodeType] || '#666'
}

// 监听视图切换
const watchViewMode = () => {
  if (viewMode.value === 'graph' && currentCommandResult.value) {
    nextTick(() => {
      setTimeout(() => {
        renderGraph()
      }, 100)
    })
  }
}

// 使用watch监听viewMode变化
watch(viewMode, watchViewMode)

// 监听activeTabIndex变化，重新渲染图谱
watch(activeTabIndex, () => {
  if (viewMode.value === 'graph' && currentCommandResult.value) {
    nextTick(() => {
      setTimeout(() => {
        renderGraph()
      }, 100)
    })
  }
})

// 获取表格表头（从所有记录中收集所有可能的键）
const getTableHeaders = (records) => {
  const recordsToUse = records || (currentCommandResult.value?.records || [])
  if (!recordsToUse || recordsToUse.length === 0) {
    return {}
  }
  
  // 收集所有记录中的所有键
  const headers = {}
  recordsToUse.forEach(record => {
    if (record && typeof record === 'object') {
      Object.keys(record).forEach(key => {
        if (!headers[key]) {
          headers[key] = null // 占位符，实际值从记录中获取
        }
      })
    }
  })
  
  return headers
}

// 截断命令文本用于显示
const truncateCommand = (command, maxLength = 80) => {
  if (!command || command.length <= maxLength) {
    return command
  }
  return command.substring(0, maxLength) + '...'
}

// 截断长文本
const truncateText = (text, maxLength = 100) => {
  if (!text || text.length <= maxLength) {
    return text
  }
  return text.substring(0, maxLength) + '...'
}

// 格式化单元格值
const formatCellValue = (value) => {
  if (value === null || value === undefined) {
    return ''
  }
  
  let result = ''
  
  if (typeof value === 'object') {
    // 如果是数组
    if (Array.isArray(value)) {
      if (value.length === 0) {
        return '[]'
      }
      // 如果数组元素是对象，格式化显示
      if (value.length > 0 && typeof value[0] === 'object') {
        result = JSON.stringify(value)
      } else {
        result = value.join(', ')
      }
    } else {
      // 如果是对象，格式化为 JSON
      try {
        result = JSON.stringify(value)
      } catch (e) {
        result = String(value)
      }
    }
  } else {
    result = String(value)
  }
  
  // 超过100个字符时截断
  return truncateText(result, 100)
}

// 获取完整的单元格值（用于tooltip）
const getFullCellValue = (value) => {
  if (value === null || value === undefined) {
    return '(空)'
  }
  
  if (typeof value === 'object') {
    // 如果是数组
    if (Array.isArray(value)) {
      if (value.length === 0) {
        return '[]'
      }
      // 如果数组元素是对象，格式化显示
      if (value.length > 0 && typeof value[0] === 'object') {
        try {
          return JSON.stringify(value, null, 2)
        } catch (e) {
          return String(value)
        }
      } else {
        return value.join(', ')
      }
    } else {
      // 如果是对象，格式化为格式化的 JSON
      try {
        return JSON.stringify(value, null, 2)
      } catch (e) {
        return String(value)
      }
    }
  }
  
  return String(value)
}

// 复制整行数据
const copyRowData = async (record, index, event) => {
  try {
    // 格式化整行数据为可读的文本
    const headers = getTableHeaders()
    const rowData = []
    
    Object.keys(headers).forEach(key => {
      const value = record[key]
      const formattedValue = getFullCellValue(value)
      rowData.push(`${key}: ${formattedValue}`)
    })
    
    const textToCopy = rowData.join('\n')
    
    // 使用 Clipboard API 复制
    await navigator.clipboard.writeText(textToCopy)
    
    // 显示成功提示
    const btn = event?.target?.closest('.copy-btn')
    if (btn) {
      const originalText = btn.textContent
      btn.textContent = '✓ 已复制'
      btn.style.background = '#51cf66'
      setTimeout(() => {
        btn.textContent = originalText
        btn.style.background = ''
      }, 2000)
    }
  } catch (err) {
    console.error('复制失败:', err)
    // 降级方案：使用传统的复制方法
    try {
      const textarea = document.createElement('textarea')
      const headers = getTableHeaders()
      const rowData = []
      
      Object.keys(headers).forEach(key => {
        const value = record[key]
        const formattedValue = getFullCellValue(value)
        rowData.push(`${key}: ${formattedValue}`)
      })
      
      textarea.value = rowData.join('\n')
      textarea.style.position = 'fixed'
      textarea.style.opacity = '0'
      document.body.appendChild(textarea)
      textarea.select()
      document.execCommand('copy')
      document.body.removeChild(textarea)
      
      const btn = event?.target?.closest('.copy-btn')
      if (btn) {
        const originalText = btn.textContent
        btn.textContent = '✓ 已复制'
        btn.style.background = '#51cf66'
        setTimeout(() => {
          btn.textContent = originalText
          btn.style.background = ''
        }, 2000)
      }
    } catch (fallbackErr) {
      console.error('降级复制也失败:', fallbackErr)
      alert('复制失败，请手动复制')
    }
  }
}

// 格式化属性值
const formatPropertyValue = (value) => {
  if (value === null || value === undefined) {
    return '(空)'
  }
  
  if (typeof value === 'object') {
    if (Array.isArray(value)) {
      return value.length > 0 ? value.join(', ') : '[]'
    }
    try {
      return JSON.stringify(value, null, 2)
    } catch (e) {
      return String(value)
    }
  }
  
  return String(value)
}

// 关闭属性面板
const closePropertiesPanel = () => {
  showPropertiesPanel.value = false
  selectedElement.value = null
}

onMounted(() => {
  // 组件挂载后的初始化
})
</script>

<style scoped>
.cypher-query {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 12px;
  background: #f5f5f5;
  box-sizing: border-box;
  overflow: hidden;
}

.header-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 2px solid #e0e0e0;
}

.toolbar-left h2 {
  margin: 0;
  font-size: 18px;
  color: #333;
}

.query-input-section {
  background: white;
  border-radius: 6px;
  padding: 12px;
  margin-bottom: 12px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  flex-shrink: 0;
}

.input-container {
  margin-bottom: 10px;
}

.input-label {
  display: block;
  font-weight: 600;
  margin-bottom: 6px;
  color: #555;
  font-size: 13px;
}

.cypher-input {
  width: 100%;
  padding: 8px;
  border: 2px solid #ddd;
  border-radius: 4px;
  font-family: 'Courier New', monospace;
  font-size: 13px;
  resize: vertical;
  box-sizing: border-box;
}

.cypher-input:focus {
  outline: none;
  border-color: #667eea;
}

.limit-selector {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.limit-label {
  font-size: 13px;
  font-weight: 500;
  color: #555;
  white-space: nowrap;
}

.limit-select {
  padding: 6px 10px;
  border: 2px solid #ddd;
  border-radius: 4px;
  font-size: 13px;
  background: white;
  color: #333;
  cursor: pointer;
  transition: border-color 0.3s ease;
  min-width: 80px;
}

.limit-select:focus {
  outline: none;
  border-color: #667eea;
}

.button-group {
  display: flex;
  gap: 8px;
}

.query-btn {
  padding: 6px 14px;
  border: none;
  border-radius: 4px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.query-btn.primary {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.query-btn.primary:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.query-btn:not(.primary) {
  background: #f0f0f0;
  color: #666;
}

.query-btn:not(.primary):hover {
  background: #e0e0e0;
}

.query-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.error-message {
  background: #fee;
  border: 1px solid #fcc;
  border-radius: 4px;
  padding: 12px;
  margin-bottom: 12px;
  color: #c33;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  font-size: 13px;
  flex-shrink: 0;
  max-height: 300px;
  overflow-y: auto;
}

.error-icon {
  font-size: 18px;
  flex-shrink: 0;
  margin-top: 2px;
}

.error-content {
  flex: 1;
  min-width: 0;
  word-break: break-word;
}

.error-title {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 6px;
  color: #a00;
}

.error-details {
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  font-family: 'Courier New', monospace;
  color: #c33;
}

.result-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 6px;
  padding: 12px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  /* 关键：允许 flex 子元素收缩并产生滚动 */
  overflow: hidden;
  min-height: 0;
}

.result-stats {
  display: flex;
  gap: 16px;
  margin-bottom: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid #e0e0e0;
  flex-shrink: 0;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.stat-label {
  color: #666;
  font-size: 12px;
}

.stat-value {
  font-weight: 600;
  color: #333;
  font-size: 14px;
}

.command-tabs {
  margin-bottom: 15px;
  border-bottom: 2px solid #e0e0e0;
}

.tabs-header {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.tab-btn {
  padding: 8px 16px;
  border: none;
  border-bottom: 3px solid transparent;
  background: transparent;
  color: #666;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  gap: 6px;
  position: relative;
  top: 2px;
}

.tab-btn:hover {
  color: #667eea;
  background: #f5f5f5;
}

.tab-btn.active {
  color: #667eea;
  border-bottom-color: #667eea;
  font-weight: 600;
}

.tab-label {
  font-weight: inherit;
}

.tab-badge {
  padding: 2px 6px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
}

.tab-badge.write {
  background: #ff6b6b;
  color: white;
}

.tab-badge.query {
  background: #51cf66;
  color: white;
}

.command-info {
  margin-bottom: 10px;
  padding: 8px 12px;
  background: #f8f9fa;
  border-left: 3px solid #667eea;
  border-radius: 4px;
  font-size: 12px;
}

.command-info code {
  display: block;
  margin-top: 4px;
  padding: 4px 8px;
  background: white;
  border-radius: 3px;
  color: #333;
  font-family: 'Courier New', monospace;
  word-break: break-all;
}

.view-toggle {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
  flex-shrink: 0;
}

.toggle-btn {
  padding: 6px 12px;
  border: 2px solid #ddd;
  border-radius: 4px;
  background: white;
  color: #666;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.toggle-btn:hover {
  border-color: #667eea;
  color: #667eea;
}

.toggle-btn.active {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-color: transparent;
}

.graph-view {
  flex: 1;
  position: relative;
  min-height: 300px;
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  overflow: visible;
}

.graph-container {
  width: 100%;
  height: 100%;
  min-height: 300px;
  overflow: hidden;
}

.empty-graph {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #999;
  text-align: center;
}

.empty-graph .hint {
  margin-top: 10px;
  font-size: 12px;
  color: #bbb;
}

.table-view {
  /* flex: 1; */
  display: flex;
  flex-direction: column;
  min-height: 0;
  /* 关键：这里产生滚动 */
  overflow: hidden;
  height: 300px;
}

.table-container {
  width: 100%;
  flex: 1;
  overflow-y: auto;
  overflow-x: auto;
  min-height: 0;
}

.result-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.table-header {
  background: #f5f5f5;
  padding: 8px;
  text-align: left;
  font-weight: 600;
  color: #333;
  border-bottom: 2px solid #ddd;
  position: sticky;
  top: 0;
  z-index: 10;
  font-size: 12px;
}

.table-row {
  transition: background-color 0.2s ease;
}

.table-row:hover {
  background-color: #f8f9fa;
}

.table-cell {
  padding: 6px 8px;
  border-bottom: 1px solid #eee;
  color: #666;
  font-size: 12px;
  vertical-align: top;
  word-break: break-word;
  /* 内容已在 JS 中截断，无需额外限制 */
  position: relative;
  cursor: default;
}

.table-cell[title]:hover {
  cursor: help;
}

.action-header {
  width: 80px;
  text-align: center;
}

.action-cell {
  text-align: center;
  white-space: nowrap;
}

.copy-btn {
  padding: 4px 10px;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: white;
  color: #666;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.copy-btn:hover {
  background: #667eea;
  color: white;
  border-color: #667eea;
  transform: translateY(-1px);
  box-shadow: 0 2px 4px rgba(102, 126, 234, 0.3);
}

.copy-btn:active {
  transform: translateY(0);
  box-shadow: 0 1px 2px rgba(102, 126, 234, 0.2);
}

.empty-table {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 200px;
  color: #999;
}

/* 属性面板样式 */
.properties-panel {
  position: absolute;
  top: 12px;
  right: 12px;
  width: 300px;
  max-height: calc(100% - 24px);
  background: white;
  border-radius: 6px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  z-index: 1000;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.properties-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  border-bottom: 1px solid #e0e0e0;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.properties-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.close-btn {
  background: rgba(255, 255, 255, 0.2);
  border: none;
  color: white;
  font-size: 20px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
  line-height: 1;
  padding: 0;
}

.close-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: rotate(90deg);
}

.properties-content {
  padding: 12px;
  overflow-y: auto;
  overflow-x: hidden;
  flex: 1;
  min-height: 0;
  /* 确保滚动条可见 */
  scrollbar-width: thin;
  scrollbar-color: #c0c0c0 #f0f0f0;
}

.properties-content::-webkit-scrollbar {
  width: 8px;
}

.properties-content::-webkit-scrollbar-track {
  background: #f0f0f0;
  border-radius: 4px;
}

.properties-content::-webkit-scrollbar-thumb {
  background: #c0c0c0;
  border-radius: 4px;
}

.properties-content::-webkit-scrollbar-thumb:hover {
  background: #a0a0a0;
}

.property-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.property-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 6px 0;
  border-bottom: 1px solid #f0f0f0;
}

.property-item:last-child {
  border-bottom: none;
}

.property-label {
  font-weight: 600;
  color: #666;
  min-width: 80px;
  flex-shrink: 0;
  font-size: 12px;
}

.property-value {
  color: #333;
  word-break: break-word;
  flex: 1;
  font-size: 12px;
  line-height: 1.4;
}

.property-section {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 2px solid #e0e0e0;
}

.property-section-title {
  font-weight: 600;
  color: #667eea;
  margin-bottom: 8px;
  font-size: 13px;
}

.write-operation-success {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: linear-gradient(135deg, #51cf66 0%, #40c057 100%);
  border-radius: 6px;
  color: white;
  margin-bottom: 12px;
  box-shadow: 0 2px 8px rgba(81, 207, 102, 0.3);
}

.success-icon {
  font-size: 32px;
  flex-shrink: 0;
}

.success-message {
  flex: 1;
}

.success-title {
  margin: 0 0 6px 0;
  font-size: 16px;
  font-weight: 600;
}

.success-details {
  margin: 0;
  font-size: 13px;
  opacity: 0.95;
}

.success-details strong {
  font-weight: 600;
  font-size: 14px;
}

.stat-value.write-operation {
  color: #51cf66;
  font-weight: 600;
}
</style>

