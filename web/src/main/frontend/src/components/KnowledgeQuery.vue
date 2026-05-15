<template>
  <div class="knowledge-query">
    <!-- 头部工具栏 -->
    <div class="header-toolbar">
      <div class="toolbar-left">
        <h2>🔍 知识图谱智能查询</h2>
      </div>
      <div class="toolbar-right">
        <button @click="showAdvancedSettings = !showAdvancedSettings" class="settings-btn">
          <span v-if="!showAdvancedSettings">⚙️ 高级设置</span>
          <span v-else>✓ 收起设置</span>
        </button>
      </div>
    </div>

    <!-- 高级设置面板 -->
    <div v-if="showAdvancedSettings" class="advanced-settings">
      <div class="settings-grid">
        <div class="setting-item">
          <label class="setting-label">
            <span class="label-text">最大路径长度</span>
            <span class="label-hint">限制查询的最大跳数</span>
          </label>
          <input 
            v-model.number="queryParams.maxPathLength" 
            type="number" 
            min="2" 
            max="10" 
            class="setting-input"
          />
        </div>

        <div class="setting-item">
          <label class="setting-label">
            <span class="label-text">返回路径数量</span>
            <span class="label-hint">最多返回的路径条数</span>
          </label>
          <input 
            v-model.number="queryParams.maxPaths" 
            type="number" 
            min="1" 
            max="100" 
            class="setting-input"
          />
        </div>

        <div class="setting-item">
          <label class="setting-label">
            <span class="label-text">最低权重</span>
            <span class="label-hint">过滤权重低于该值的路径</span>
          </label>
          <input 
            v-model.number="queryParams.minWeight" 
            type="number" 
            min="0" 
            max="1" 
            step="0.1" 
            class="setting-input"
          />
        </div>

        <div class="setting-item setting-item-with-tooltip">
          <label class="setting-label">
            <div class="label-with-tooltip">
              <span class="label-text">相似度匹配策略</span>
              <span 
                class="help-icon"
                @mouseenter="showStrategyTooltip = true"
                title="点击查看策略说明"
              >❓</span>
            </div>
            <span class="label-hint">选择实体匹配的策略方式</span>
          </label>
          <select 
            v-model="queryParams.entityExtractionStrategyNum" 
            class="setting-select"
          >
            <option value="1">文本匹配（基于字符串相似度）</option>
            <option value="2">向量匹配（基于语义理解）</option>
            <option value="3">组合匹配（文本与向量匹配结合）</option>
            <option value="4">直接JSON匹配（假设已有结构化数据）</option>
          </select>
          
          <!-- 悬浮提示框 -->
          <div 
            class="strategy-tooltip" 
            v-if="showStrategyTooltip"
            @mouseenter="showStrategyTooltip = true"
            @mouseleave="showStrategyTooltip = false"
          >
            <div class="tooltip-content">
              <div class="strategy-detail">
                <h4>🔍 相似度匹配策略说明</h4>
                <div class="strategy-options">
                  <div class="strategy-option">
                    <h5>📝 文本匹配（选项1）</h5>
                    <p><strong>适用场景：</strong>快速查询，对响应速度要求高</p>
                    <p><strong>处理流程：</strong>大模型粗提取 → 范围化精炼 → 文本相似度匹配</p>
                  </div>
                  
                  <div class="strategy-option">
                    <h5>🧠 向量匹配（选项2）</h5>
                    <p><strong>适用场景：</strong>需要精确语义理解，对准确性要求高</p>
                    <p><strong>处理流程：</strong>大模型粗提取 → 范围化精炼 → 向量相似度匹配</p>
                  </div>
                  
                  <div class="strategy-option">
                    <h5>🔄 组合匹配（选项3）</h5>
                    <p><strong>适用场景：</strong>需要最全面的匹配结果</p>
                    <p><strong>处理流程：</strong>大模型粗提取 → 范围化精炼 → 文本相似度 + 向量相似度</p>
                    <p><strong>特点：</strong>最全面，结合两种匹配方式</p>
                  </div>
                  
                  <div class="strategy-option">
                    <h5>📋 直接JSON匹配（选项4）</h5>
                    <p><strong>适用场景：</strong>结构化查询，需要精确的JSON格式匹配</p>
                    <p><strong>处理流程：</strong>直接JSON格式提取 → 文本相似度匹配</p>
                    <p><strong>特点：</strong>适合结构化数据</p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="setting-item setting-item-full setting-item-with-tooltip">
          <label class="setting-label">
            <div class="label-with-tooltip">
              <span class="label-text">起点节点类型</span>
              <span 
                class="help-icon"
                @mouseenter="showStartNodeTooltip = true"
                title="点击查看参数说明"
              >❓</span>
            </div>
            <span class="label-hint">输入要查询的起点类型，用逗号分隔（例如：疾病,症状,药物）</span>
          </label>
          <input 
            v-model="startNodeTypesInput" 
            type="text" 
            class="setting-input"
            placeholder="疾病,症状,药物,检查项目,治疗方法"
          />
          
          <!-- 起点节点类型提示框 -->
          <div 
            class="strategy-tooltip" 
            v-if="showStartNodeTooltip"
            @mouseenter="showStartNodeTooltip = true"
            @mouseleave="showStartNodeTooltip = false"
          >
            <div class="tooltip-content">
              <div class="strategy-detail">
                <h4>🎯 起点节点类型说明</h4>
                <div class="parameter-explanation">
                  <div class="explanation-section">
                    <h5>📋 参数作用</h5>
                    <p>指定查询的起始节点类型，系统会从这些类型的节点开始搜索路径。如果不指定，系统会从所有可能的节点类型开始搜索。</p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="setting-item setting-item-full setting-item-with-tooltip">
          <label class="setting-label">
            <div class="label-with-tooltip">
              <span class="label-text">终点节点类型</span>
              <span 
                class="help-icon"
                @mouseenter="showEndNodeTooltip = true"
                title="点击查看参数说明"
              >❓</span>
            </div>
            <span class="label-hint">输入要查询的终点类型，用逗号分隔（例如：运动方式,运动类型,运动强度）</span>
          </label>
          <input 
            v-model="endNodeTypesInput" 
            type="text" 
            class="setting-input"
            placeholder="运动方式,运动类型,运动强度,运动注意事项,食材"
          />
          
          <!-- 终点节点类型提示框 -->
          <div 
            class="strategy-tooltip" 
            v-if="showEndNodeTooltip"
            @mouseenter="showEndNodeTooltip = true"
            @mouseleave="showEndNodeTooltip = false"
          >
            <div class="tooltip-content">
              <div class="strategy-detail">
                <h4>🎯 终点节点类型说明</h4>
                <div class="parameter-explanation">
                  <div class="explanation-section">
                    <h5>📋 参数作用</h5>
                    <p>指定查询的目标节点类型，系统会搜索从起点到这些类型节点的路径。如果不指定，系统会搜索到所有可能的节点类型。</p>
                  </div>
                  
                  <div class="explanation-section">
                    <h5>💡 使用示例</h5>
                    <div class="example-list">
                      <div class="example-item">
                        <strong>查询：</strong>"糖尿病患者适合什么运动？"
                        <br><strong>终点类型：</strong><code>运动方式,运动类型,运动强度</code>
                        <br><strong>说明：</strong>找到糖尿病相关的具体运动建议
                      </div>
                    </div>
                  </div>
                  
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="settings-actions">
        <button @click="resetSettings" class="reset-btn">重置默认值</button>
        <button @click="showAdvancedSettings = false" class="apply-btn">应用设置</button>
      </div>
    </div>

    <!-- 查询输入区 -->
    <div class="query-section">
      <div class="input-group">
        <textarea
          v-model="queryText"
          placeholder="请输入查询内容，例如：糖尿病患者适合什么运动？高血压患者应该注意哪些运动事项？"
          class="query-input"
          rows="4"
          @keydown.ctrl.enter="handleQuery"
        ></textarea>
        <button 
          @click="handleQuery" 
          :disabled="isLoading || !queryText.trim()"
          class="query-btn"
        >
          <span v-if="!isLoading">🔍 查询</span>
          <span v-else>⏳ 查询中...</span>
        </button>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="isLoading" class="loading-section">
      <div class="loading-spinner"></div>
      <p>正在分析查询内容并提取实体...</p>
    </div>

    <!-- 错误提示 -->
    <div v-if="error" class="error-section">
      <span class="error-icon">⚠️</span>
      <span class="error-text">{{ error }}</span>
      <button @click="error = null" class="close-btn">✕</button>
    </div>

    <!-- 查询结果 -->
    <div v-if="queryResult && !isLoading" class="result-section">
      <!-- 提取的实体 -->
      <div class="entities-section">
        <h3>📌 提取的实体</h3>
        <div class="entities-list">
          <span 
            v-for="(entity, index) in queryResult.entities" 
            :key="index"
            class="entity-tag"
          >
            {{ entity }}
          </span>
          <span v-if="!queryResult.entities || queryResult.entities.length === 0" class="no-data">
            未提取到实体
          </span>
        </div>
      </div>
      <div class="aggregated-reason">
        <h3>📌 推理依据</h3>
        <div class="entities-list">
          <code>
            {{ queryResult.aggregatedReasonText }}
          </code>          
        </div>
      </div>

      <!-- 路径结果统计 -->
      <!-- <div class="stats-section">
        <div class="stat-card">
          <div class="stat-value">{{ queryResult.pathCount || 0 }}</div>
          <div class="stat-label">查询到的路径数</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ queryResult.nodeCount || 0 }}</div>
          <div class="stat-label">涉及节点数</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ queryResult.relationshipCount || 0 }}</div>
          <div class="stat-label">涉及关系数</div>
        </div>
      </div> -->

      <!-- 路径可视化展示 -->
      <div class="visualization-section">
        <div class="section-header">
          <h3>🎯 查询结果可视化</h3>
          <div class="view-controls">
            <button 
              @click="viewMode = 'graph'" 
              :class="{ active: viewMode === 'graph' }"
              class="view-btn"
            >
              📊 图形视图
            </button>
            <button 
              @click="viewMode = 'list'" 
              :class="{ active: viewMode === 'list' }"
              class="view-btn"
            >
              📋 列表视图
            </button>
          </div>
        </div>

        <!-- 图形视图 -->
        <div v-if="viewMode === 'graph'" ref="graphContainer" class="graph-container">
          <!-- Cytoscape 图形将在这里渲染 -->
        </div>

        <!-- 列表视图 -->
        <div v-if="viewMode === 'list'" class="list-container">
          <div 
            v-for="(path, index) in queryResult.paths" 
            :key="index"
            class="path-item"
          >
            <div class="path-header">
              <span class="path-number">路径 {{ index + 1 }}</span>
              <span class="path-score">
                权重: {{ path.weightScore || path.credibilityScore || 'N/A' }}
              </span>
            </div>
            <div class="path-content">
              <div 
                v-for="(node, nodeIndex) in path.nodes" 
                :key="nodeIndex"
                class="path-node-wrapper"
              >
                <div class="path-node">
                  <span class="node-label">{{ node.label || node.name }}</span>
                  <span class="node-type">{{ node.type }}</span>
                </div>
                <div 
                  v-if="nodeIndex < path.nodes.length - 1"
                  class="path-edge"
                >
                  <span class="edge-arrow">→</span>
                  <span class="edge-label">{{ path.relationships[nodeIndex] }}</span>
                </div>
              </div>
            </div>
          </div>
          <div v-if="!queryResult.paths || queryResult.paths.length === 0" class="no-data">
            未找到相关路径
          </div>
        </div>
      </div>

      <!-- 详细信息表格 -->
      <div class="table-section">
        <h3>📊 详细路径信息</h3>
        <table class="result-table">
          <thead>
            <tr>
              <th>序号</th>
              <th>起点实体</th>
              <th>终点类型</th>
              <th>终点实体</th>
              <th>路径长度</th>
              <th>权重</th>
            </tr>
          </thead>
          <tbody>
            <tr 
              v-for="(path, index) in queryResult.paths" 
              :key="index"
              @click="highlightPath(index)"
              @mouseenter="handleRowHover($event, index)"
              @mouseleave="handleRowLeave"
              :class="{ 'highlighted': highlightedPathIndex === index }"
            >
              <td>{{ index + 1 }}</td>
              <td>{{ path.startNode }}</td>
              <td>
                <span class="endpoint-type">{{ path.endNodeType }}</span>
              </td>
              <td>{{ path.endNode }}</td>
              <td>{{ path.pathLength }}</td>
              <td>
                <span class="score-badge weight">{{ path.weightScore || path.credibilityScore || '-' }}</span>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!queryResult.paths || queryResult.paths.length === 0" class="no-data">
          暂无数据
        </div>
      </div>

      <!-- 悬浮提示框 -->
      <div 
        v-if="hoveredPathIndex >= 0 && queryResult.paths[hoveredPathIndex]"
        class="path-tooltip"
        :style="{ 
          left: tooltipPosition.x + 'px', 
          top: tooltipPosition.y + 'px' 
        }"
      >
        <div class="tooltip-section" v-if="queryResult.paths[hoveredPathIndex].pathText">
          <div class="tooltip-label">📝 路径文本</div>
          <div class="tooltip-content">{{ queryResult.paths[hoveredPathIndex].pathText }}</div>
        </div>
        <div class="tooltip-section" v-if="queryResult.paths[hoveredPathIndex].reasonText">
          <div class="tooltip-label">💡 推理说明</div>
          <div class="tooltip-content">{{ queryResult.paths[hoveredPathIndex].reasonText }}</div>
        </div>
        <div v-if="!queryResult.paths[hoveredPathIndex].pathText && !queryResult.paths[hoveredPathIndex].reasonText" class="tooltip-empty">
          暂无详细信息
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div v-if="!queryResult && !isLoading && !error" class="empty-state">
      <div class="empty-icon">🔍</div>
      <p class="empty-text">输入查询内容开始探索知识图谱</p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import cytoscape from 'cytoscape'
import { queryKnowledgeGraph } from '../api/index.js'

// 响应式数据
const queryText = ref('')
const isLoading = ref(false)
const error = ref(null)
const queryResult = ref(null)
const viewMode = ref('graph')
const graphContainer = ref(null)
const highlightedPathIndex = ref(-1)
const showAdvancedSettings = ref(false)
const hoveredPathIndex = ref(-1)
const tooltipPosition = ref({ x: 0, y: 0 })
const showStrategyTooltip = ref(false)
const showStartNodeTooltip = ref(false)
const showEndNodeTooltip = ref(false)
let cy = null

// 查询参数
const queryParams = ref({
  maxPathLength: 5,
  maxPaths: 60,
  minWeight: 0.3,
  entityExtractionStrategyNum: 1
})

// 起点节点类型输入
const startNodeTypesInput = ref('疾病,症状,药物,过敏情况')

// 终点节点类型输入
const endNodeTypesInput = ref('运动方式,运动类型,运动强度,运动注意事项,食材')

// 重置设置为默认值
const resetSettings = () => {
  queryParams.value = {
    maxPathLength: 5,
    maxPaths: 20,
    minWeight: 0.0,
    entityExtractionStrategyNum: 1
  }
  startNodeTypesInput.value = '疾病,症状,药物,检查项目,治疗方法'
  endNodeTypesInput.value = '运动方式,运动类型,运动强度,运动注意事项,食材'
}

// 处理查询
const handleQuery = async () => {
  if (!queryText.value.trim()) {
    error.value = '请输入查询内容'
    return
  }

  isLoading.value = true
  error.value = null
  queryResult.value = null
  highlightedPathIndex.value = -1

  try {
    // 解析起点类型输入（逗号分隔）
    const startNodeTypes = startNodeTypesInput.value
      .split(',')
      .map(type => type.trim())
      .filter(type => type.length > 0)
    
    // 解析终点类型输入（逗号分隔）
    const endNodeTypes = endNodeTypesInput.value
      .split(',')
      .map(type => type.trim())
      .filter(type => type.length > 0)
    
    // 构建查询参数
    const params = {
      queryText: queryText.value,
      maxPathLength: queryParams.value.maxPathLength,
      maxPaths: queryParams.value.maxPaths,
      minWeight: queryParams.value.minWeight,
      entityExtractionStrategyNum: queryParams.value.entityExtractionStrategyNum,
      startNodeTypes: startNodeTypes.length > 0 ? startNodeTypes : null,
      endNodeTypes: endNodeTypes.length > 0 ? endNodeTypes : null
    }
    
    const result = await queryKnowledgeGraph(params)
    queryResult.value = result
    
    // 延迟渲染图形，确保DOM已更新
    if (viewMode.value === 'graph') {
      setTimeout(() => {
        renderGraph()
      }, 100)
    }
  } catch (err) {
    error.value = err.message || '查询失败，请稍后重试'
  } finally {
    isLoading.value = false
  }
}

// 渲染图形视图
const renderGraph = () => {
  if (!graphContainer.value || !queryResult.value || !queryResult.value.paths) {
    return
  }

  // 清除旧图形
  if (cy) {
    cy.destroy()
  }

  // 构建节点和边数据
  const nodes = []
  const edges = []
  const nodeSet = new Set()
  const edgeSet = new Set()

  queryResult.value.paths.forEach((path, pathIndex) => {
    if (path.nodes && path.nodes.length > 0) {
      path.nodes.forEach((node, nodeIndex) => {
        const nodeId = `${node.type}_${node.name || node.label}`
        if (!nodeSet.has(nodeId)) {
          nodeSet.add(nodeId)
          
          // 判断节点类型以设置颜色
          let nodeColor = '#666'
          let nodeShape = 'ellipse'
          
          if (queryResult.value.entities && queryResult.value.entities.includes(node.name || node.label)) {
            // 起点实体（提取的实体）
            nodeColor = '#ff6b6b'
            nodeShape = 'star'
          } else if (['运动方式', '运动类型', '运动强度', '运动注意事项'].includes(node.type)) {
            // 终点类型
            nodeColor = '#51cf66'
            nodeShape = 'hexagon'
          } else {
            // 中间节点
            nodeColor = '#4dabf7'
          }
          
          nodes.push({
            data: {
              id: nodeId,
              label: node.name || node.label,
              type: node.type
            },
            style: {
              'background-color': nodeColor,
              'shape': nodeShape
            }
          })
        }

        // 添加边
        if (nodeIndex < path.nodes.length - 1 && path.relationships) {
          const sourceId = `${path.nodes[nodeIndex].type}_${path.nodes[nodeIndex].name || path.nodes[nodeIndex].label}`
          const targetId = `${path.nodes[nodeIndex + 1].type}_${path.nodes[nodeIndex + 1].name || path.nodes[nodeIndex + 1].label}`
          const edgeId = `${sourceId}_${path.relationships[nodeIndex]}_${targetId}_${pathIndex}`
          
          if (!edgeSet.has(edgeId)) {
            edgeSet.add(edgeId)
            edges.push({
              data: {
                id: edgeId,
                source: sourceId,
                target: targetId,
                label: path.relationships[nodeIndex],
                pathIndex: pathIndex
              }
            })
          }
        }
      })
    }
  })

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
          'font-size': '12px',
          'color': '#fff',
          'text-outline-color': '#333',
          'text-outline-width': 2,
          'background-color': '#666',
          'width': 60,
          'height': 60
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
          'width': 2,
          'font-size': '10px',
          'text-rotation': 'autorotate',
          'text-margin-y': -10
        }
      },
      {
        selector: 'edge.highlighted',
        style: {
          'line-color': '#ffd43b',
          'target-arrow-color': '#ffd43b',
          'width': 4
        }
      },
      {
        selector: 'node.highlighted',
        style: {
          'border-width': 4,
          'border-color': '#ffd43b'
        }
      }
    ],
    layout: {
      name: 'breadthfirst',
      directed: true,
      spacingFactor: 1.5,
      padding: 30
    }
  })

  // 添加交互
  cy.on('tap', 'node', (evt) => {
    const node = evt.target
    console.log('点击节点:', node.data())
  })

  cy.on('tap', 'edge', (evt) => {
    const edge = evt.target
    const pathIndex = edge.data('pathIndex')
    highlightPath(pathIndex)
  })
}

// 高亮路径
const highlightPath = (pathIndex) => {
  highlightedPathIndex.value = pathIndex
  
  if (cy && viewMode.value === 'graph') {
    // 清除之前的高亮
    cy.elements().removeClass('highlighted')
    
    // 高亮当前路径
    const path = queryResult.value.paths[pathIndex]
    if (path && path.nodes) {
      path.nodes.forEach((node, nodeIndex) => {
        const nodeId = `${node.type}_${node.name || node.label}`
        cy.$(`#${nodeId}`).addClass('highlighted')
        
        if (nodeIndex < path.nodes.length - 1 && path.relationships) {
          const sourceId = `${path.nodes[nodeIndex].type}_${path.nodes[nodeIndex].name || path.nodes[nodeIndex].label}`
          const targetId = `${path.nodes[nodeIndex + 1].type}_${path.nodes[nodeIndex + 1].name || path.nodes[nodeIndex + 1].label}`
          cy.edges(`[source="${sourceId}"][target="${targetId}"]`).addClass('highlighted')
        }
      })
    }
  }
}

// 处理鼠标悬浮
const handleRowHover = (event, index) => {
  hoveredPathIndex.value = index
  tooltipPosition.value = {
    x: event.clientX,
    y: event.clientY
  }
}

// 处理鼠标离开
const handleRowLeave = () => {
  hoveredPathIndex.value = -1
}

// 监听视图模式变化
watch(viewMode, (newMode) => {
  if (newMode === 'graph' && queryResult.value) {
    setTimeout(() => {
      renderGraph()
    }, 100)
  }
})

// 监听查询结果变化
watch(queryResult, (newResult) => {
  if (newResult && viewMode.value === 'graph') {
    setTimeout(() => {
      renderGraph()
    }, 100)
  }
})

// 组件卸载时清理
onUnmounted(() => {
  if (cy) {
    cy.destroy()
  }
})
</script>

<style scoped>
.knowledge-query {
  color:black;
  width: 100%;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  overflow: hidden;
}

/* 头部工具栏 */
.header-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 15px;
  background: rgba(255, 255, 255, 0.95);
  border-bottom: 2px solid rgba(102, 126, 234, 0.3);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
}

.toolbar-left h2 {
  margin: 0 0 5px 0;
  color: #667eea;
  font-size: 24px;
  font-weight: 600;
}

.toolbar-left .subtitle {
  margin: 0;
  color: #666;
  font-size: 13px;
}

.toolbar-right {
  display: flex;
  align-items: center;
}

.settings-btn {
  padding: 10px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}

.settings-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

/* 高级设置面板 */
.advanced-settings {
  padding: 20px 30px;
  background: rgba(255, 255, 255, 0.95);
  border-bottom: 1px solid rgba(102, 126, 234, 0.2);
  animation: slideDown 0.3s ease;
}

@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.settings-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 20px;
  margin-bottom: 20px;
}

.setting-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.setting-item-full {
  grid-column: 1 / -1;
}

.setting-item-with-tooltip {
  position: relative;
}

.setting-label {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.label-text {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.label-hint {
  font-size: 12px;
  color: #999;
}

.setting-input,
.setting-select {
  padding: 10px 12px;
  border: 2px solid #e0e0e0;
  border-radius: 6px;
  font-size: 14px;
  transition: border-color 0.3s;
  background: white;
}

.setting-input:focus,
.setting-select:focus {
  outline: none;
  border-color: #667eea;
}

.setting-select {
  cursor: pointer;
}

.setting-select option {
  padding: 10px;
}

.settings-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 15px;
  border-top: 1px solid #e0e0e0;
}

.reset-btn,
.apply-btn {
  padding: 10px 20px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s;
}

.reset-btn {
  background: #f8f9fa;
  color: #666;
  border: 1px solid #e0e0e0;
}

.reset-btn:hover {
  background: #e9ecef;
}

.apply-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}

.apply-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

/* 头部 */
.header {
  padding: 20px 30px;
  background: rgba(255, 255, 255, 0.95);
  border-bottom: 2px solid rgba(102, 126, 234, 0.3);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
}

.header h2 {
  /* margin: 0 0 8px 0; */
  color: #667eea;
  font-size: 24px;
  font-weight: 600;
}

.subtitle {
  margin: 0;
  color: #666;
  font-size: 14px;
}

/* 查询区域 */
.query-section {
  padding: 10px 15px;
  background: rgba(255, 255, 255, 0.95);
  border-bottom: 1px solid rgba(102, 126, 234, 0.2);
}

.input-group {
  display: flex;
  gap: 15px;
  margin-bottom: 10px;
}

.query-input {
  flex: 1;
  padding: 12px 16px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
  transition: border-color 0.3s;
}

.query-input:focus {
  outline: none;
  border-color: #667eea;
}

.query-btn {
  padding: 12px 30px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  white-space: nowrap;
}

.query-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.query-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.query-hint {
  font-size: 13px;
  color: #666;
  padding: 8px 12px;
  background: #f8f9fa;
  border-radius: 6px;
  border-left: 3px solid #667eea;
}

/* 加载状态 */
.loading-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px;
  background: rgba(255, 255, 255, 0.95);
  margin: 20px 30px;
  border-radius: 12px;
}

.loading-spinner {
  width: 50px;
  height: 50px;
  border: 4px solid rgba(102, 126, 234, 0.2);
  border-top-color: #667eea;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 20px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* 错误提示 */
.error-section {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px 20px;
  margin: 20px 30px;
  background: #fff3cd;
  border: 1px solid #ffeeba;
  border-radius: 8px;
  color: #856404;
}

.error-icon {
  font-size: 24px;
}

.error-text {
  flex: 1;
}

.close-btn {
  background: none;
  border: none;
  font-size: 20px;
  cursor: pointer;
  padding: 0;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #856404;
}

/* 结果区域 */
.result-section {
  flex: 1;
  overflow-y: auto;
  padding: 10px 10px;
  background: rgba(255, 255, 255, 0.95);
  /* margin: 0 30px 30px 30px; */
  /* border-radius: 12px; */
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

/* 实体展示 */
.entities-section {
  margin-bottom: 10px;
}

.entities-section h3 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 18px;
}

.entities-list {
  color: black;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.entity-tag {
  padding: 3px 9px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

/* 统计卡片 */
.stats-section {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 15px;
  margin-bottom: 25px;
}

.stat-card {
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  text-align: center;
  color: white;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.stat-value {
  font-size: 32px;
  font-weight: 700;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
}

/* 可视化区域 */
.visualization-section {
  margin-bottom: 25px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.section-header h3 {
  margin: 0;
  color: #333;
  font-size: 18px;
}

.view-controls {
  display: flex;
  gap: 10px;
}

.view-btn {
  padding: 8px 16px;
  background: #f8f9fa;
  border: 2px solid #e0e0e0;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.view-btn:hover {
  background: #e9ecef;
}

.view-btn.active {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-color: #667eea;
}

/* 图形容器 */
.graph-container {
  width: 100%;
  height: 500px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  background: #fafafa;
}

/* 列表视图 */
.list-container {
  max-height: 500px;
  overflow-y: auto;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  padding: 15px;
  background: #fafafa;
}

.path-item {
  margin-bottom: 20px;
  padding: 15px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.path-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 10px;
  border-bottom: 1px solid #e0e0e0;
}

.path-number {
  font-weight: 600;
  color: #667eea;
  font-size: 16px;
}

.path-score {
  font-size: 13px;
  color: #666;
}

.path-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.path-node-wrapper {
  display: flex;
  flex-direction: column;
}

.path-node {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  background: #f8f9fa;
  border-radius: 6px;
}

.node-label {
  font-weight: 500;
  color: #333;
}

.node-type {
  font-size: 12px;
  color: #666;
  padding: 2px 8px;
  background: #e9ecef;
  border-radius: 4px;
}

.path-edge {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0 4px 20px;
  color: #667eea;
  font-size: 14px;
}

.edge-arrow {
  font-size: 20px;
}

.edge-label {
  font-weight: 500;
}

/* 表格 */
.table-section {
  margin-bottom: 20px;
}

.table-section h3 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 18px;
}

.result-table {
  width: 100%;
  border-collapse: collapse;
  background: white;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.result-table thead {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.result-table th {
  padding: 12px;
  text-align: left;
  font-weight: 600;
  font-size: 14px;
}

.result-table td {
  padding: 12px;
  border-bottom: 1px solid #e0e0e0;
  font-size: 14px;
}

.result-table tbody tr {
  cursor: pointer;
  transition: background-color 0.2s;
}

.result-table tbody tr:hover {
  background-color: #f8f9fa;
}

.result-table tbody tr.highlighted {
  background-color: #fff3cd;
}

.endpoint-type {
  padding: 4px 10px;
  background: #51cf66;
  color: white;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.score-badge {
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
}

.score-badge.credibility {
  background: #d0ebff;
  color: #1864ab;
}

.score-badge.popularity {
  background: #d3f9d8;
  color: #2b8a3e;
}

.score-badge.weight {
  background: #e8d5f9;
  color: #7c3aed;
}

/* 悬浮提示框 */
.path-tooltip {
  position: fixed;
  z-index: 10000;
  background: white;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  padding: 16px;
  max-width: 500px;
  min-width: 300px;
  pointer-events: none;
  transform: translate(10px, -50%);
  animation: tooltipFadeIn 0.2s ease;
  border: 2px solid #667eea;
}

@keyframes tooltipFadeIn {
  from {
    opacity: 0;
    transform: translate(0, -50%) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translate(10px, -50%) scale(1);
  }
}

.tooltip-section {
  margin-bottom: 12px;
}

.tooltip-section:last-child {
  margin-bottom: 0;
}

.tooltip-label {
  font-size: 13px;
  font-weight: 600;
  color: #667eea;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.tooltip-content {
  font-size: 14px;
  color: #333;
  line-height: 1.6;
  background: #f8f9fa;
  padding: 10px;
  border-radius: 6px;
  border-left: 3px solid #667eea;
  white-space: pre-wrap;
  word-break: break-word;
}

.tooltip-empty {
  color: #999;
  font-size: 14px;
  font-style: italic;
  text-align: center;
  padding: 10px;
}

/* 空状态 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100px 30px;
}

.empty-icon {
  font-size: 80px;
  margin-bottom: 20px;
  opacity: 0.5;
}

.empty-text {
  font-size: 18px;
  color: rgba(255, 255, 255, 0.8);
  font-weight: 500;
}

.no-data {
  color: #999;
  font-style: italic;
  text-align: center;
  padding: 20px;
}

/* 标签与问号图标样式 */
.label-with-tooltip {
  display: flex;
  align-items: center;
  gap: 8px;
}

.help-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  background: #667eea;
  color: white;
  border-radius: 50%;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  user-select: none;
}

.help-icon:hover {
  background: #5a6fd8;
  transform: scale(1.1);
}

/* 策略提示框样式 */
.strategy-tooltip {
  position: absolute;
  top: 100%;
  left: 0;
  z-index: 1000;
  margin-top: 8px;
  animation: tooltipSlideDown 0.3s ease;
}

@keyframes tooltipSlideDown {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.tooltip-content {
  background: white;
  border: 2px solid #667eea;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  padding: 20px;
  max-width: 600px;
  min-width: 400px;
}

.strategy-detail h4 {
  margin: 0 0 16px 0;
  color: #667eea;
  font-size: 18px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
  border-bottom: 2px solid #f0f0f0;
  padding-bottom: 8px;
}

.strategy-options {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.strategy-option {
  padding: 12px;
  background: #f8f9fa;
  border-radius: 8px;
  border-left: 4px solid #667eea;
}

.strategy-option h5 {
  /* margin: 0 0 8px 0; */
  color: #333;
  font-size: 14px;
  font-weight: 600;
}

.strategy-option p {
  margin: 4px 0;
  font-size: 13px;
  line-height: 1.4;
  color: #555;
}

.strategy-option p strong {
  color: #667eea;
  font-weight: 600;
}

/* 参数说明样式 */
.parameter-explanation {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.explanation-section {
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border-left: 4px solid #667eea;
}

.explanation-section h5 {
  margin: 0 0 12px 0;
  color: #333;
  font-size: 14px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
}

.explanation-section p {
  margin: 8px 0;
  font-size: 13px;
  line-height: 1.5;
  color: #555;
}

.example-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.example-item {
  padding: 12px;
  background: white;
  border-radius: 6px;
  border: 1px solid #e0e0e0;
  font-size: 13px;
  line-height: 1.4;
}

.example-item strong {
  color: #667eea;
  font-weight: 600;
}

.example-item code {
  background: #e3f2fd;
  color: #1976d2;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Courier New', monospace;
  font-size: 12px;
}

.node-types-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 8px;
}

.node-type-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: white;
  border-radius: 6px;
  border: 1px solid #e0e0e0;
}

.node-type-tag {
  background: #667eea;
  color: white;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
  min-width: 60px;
  text-align: center;
}

.node-type-desc {
  font-size: 12px;
  color: #666;
  flex: 1;
}

/* 滚动条样式 */
.result-section::-webkit-scrollbar,
.list-container::-webkit-scrollbar {
  width: 8px;
}

.result-section::-webkit-scrollbar-track,
.list-container::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 4px;
}

.result-section::-webkit-scrollbar-thumb,
.list-container::-webkit-scrollbar-thumb {
  background: #888;
  border-radius: 4px;
}

.result-section::-webkit-scrollbar-thumb:hover,
.list-container::-webkit-scrollbar-thumb:hover {
  background: #555;
}
</style>

