<template>
  <div class="graph-editor">
    <div class="toolbar">
      <button @click="addNode" class="btn">➕ 添加类节点</button>
      <button @click="deleteSelected" class="btn danger">🗑️ 删除选中</button>
      <button @click="resetView" class="btn info">🔄 适配视图</button>
      <button @click="smartLayout" class="btn success">🎯 智能布局</button>
      <button @click="resetLayoutPositions" class="btn warning">🔃 重置布局</button>
      <button @click="saveLayoutToServer" :disabled="savingLayout" class="btn primary">
        {{ savingLayout ? '💾 保存中...' : '💾 保存布局' }}
      </button>
      <button @click="clearGraph" class="btn warning">清空画布</button>
      <button @click="exportData" class="btn">💾 导出数据</button>
      <button @click="importData" class="btn">📁 导入数据</button>
      <button @click="toggleHint" class="btn help">💡 使用提示</button>
    </div>
    <div class="content">
      
        <div ref="cyContainer" class="cy-container">
          <div v-if="showHint" class="hint-overlay" @click="showHint = false">
            <div class="hint-box" @click.stop>
              <h3>💡 使用提示</h3>
              <ul>
                <li>点击节点或关系边，右侧会出现编辑面板</li>
                <li><strong>按 Ctrl+N 可以快速创建新节点</strong></li>
                <li><strong>双击节点可以快速修改类名</strong></li>
                <li><strong>双击关系边可以快速修改关系名称</strong></li>
                <li><strong>选中元素后按 Del 键可以删除</strong></li>
                <li><strong>右键点击源节点（橙色高亮）→ 右键点击目标节点，创建关系</strong></li>
                <li><strong>再次右键点击源节点或点击空白区域可取消选择</strong></li>
                <li>拖拽节点可以移动位置（左键拖拽），<strong>位置会自动保存</strong></li>
                <li>点击"创建关系模式"后，也可从源节点拖拽到目标节点创建关系</li>
                <li>一条边只对应一个关系类型，同一起点终点可以创建多条边</li>
                <li><strong>点击"智能布局"自动优化节点排列，布局会被记住</strong></li>
                <li><strong>点击"重置布局"清除保存的位置并重新布局</strong></li>
                <li>下次打开页面时会自动恢复上次的布局</li>
                <li>使用鼠标滚轮可以缩放画布</li>
                <li>拖拽空白区域可以移动视图</li>
              </ul>
              <p class="hint-footer">按任意键或点击外部区域关闭</p>
            </div>
          </div>
        </div>


        <div v-if="selectedElement" class="editor-panel">
          <NodeEditor
            v-if="selectedElement.isNode"
            :node-data="selectedElement.data"
            @update="updateNode"
            @close="closeEditor"
          />
          <EdgeEditor
            v-else
            :edge-data="selectedElement.data"
            :source-label="selectedElement.sourceLabel"
            :target-label="selectedElement.targetLabel"
            @update="updateEdge"
            @close="closeEditor"
          />
        </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import cytoscape from 'cytoscape'
import edgehandles from 'cytoscape-edgehandles'
import NodeEditor from './NodeEditor.vue'
import EdgeEditor from './EdgeEditor.vue'
import { validateNodeDeletion, validateRelationshipDeletion, deleteNode, deleteRelationship, getAllClasses, getAllRelationships, saveClassDefinition, saveRelationshipDefinition, saveGraphLayout, getGraphLayout } from '../api/index.js'
import * as StorageUtils from '../utils/StorageUtils.js'
import { useNamespaceStore } from '../stores/namespace.js'

cytoscape.use(edgehandles)

// 辅助函数：将颜色变暗
const darkenColor = (color, factor) => {
  try {
    // 移除 # 符号
    const hex = color.replace('#', '')
    // 解析RGB值
    const r = parseInt(hex.substring(0, 2), 16)
    const g = parseInt(hex.substring(2, 4), 16)
    const b = parseInt(hex.substring(4, 6), 16)
    // 应用变暗因子
    const newR = Math.round(r * (1 - factor))
    const newG = Math.round(g * (1 - factor))
    const newB = Math.round(b * (1 - factor))
    // 转换回十六进制
    return `#${newR.toString(16).padStart(2, '0')}${newG.toString(16).padStart(2, '0')}${newB.toString(16).padStart(2, '0')}`
  } catch (e) {
    return '#003d75' // 默认边框颜色
  }
}

const cyContainer = ref(null)
let cy = null
let eh = null
const selectedElement = ref(null)
const edgeMode = ref(false)
const showHint = ref(false)
const savingLayout = ref(false)
let nodeCounter = 0
let isRightClickDrawing = false // 跟踪是否正在通过右键创建关系
let rightClickSourceNode = null // 存储右键起始节点

// 命名空间 store
const namespaceStore = useNamespaceStore()

onMounted(() => {
  initCytoscape()
  // 添加键盘事件监听
  document.addEventListener('keydown', handleKeyDown)
})

onUnmounted(() => {
  if (cy) {
    cy.destroy()
  }
  // 移除键盘事件监听
  document.removeEventListener('keydown', handleKeyDown)
})

const initCytoscape = async () => {
  cy = cytoscape({
    container: cyContainer.value,
    style: [
      {
        selector: 'node',
        style: {
          'background-color': (ele) => ele.data('classData')?.meta?.color || '#0074D9',
          'label': 'data(label)',
          'color': '#fff',
          'text-valign': 'center',
          'text-halign': 'center',
          'width': '80px',
          'height': '80px',
          'font-size': '14px',
          'border-width': '2px',
          'border-color': (ele) => {
            const color = ele.data('classData')?.meta?.color || '#0074D9'
            // 将颜色变暗作为边框颜色
            return darkenColor(color, 0.3)
          },
          'text-wrap': 'wrap',
          'text-max-width': '70px'
        }
      },
      {
        selector: 'node:selected',
        style: {
          'background-color': '#FF4136',
          'border-color': '#85241d',
          'border-width': '3px'
        }
      },
      {
        selector: 'node.source-selected',
        style: {
          'background-color': '#FF851B',
          'border-color': '#d66a00',
          'border-width': '4px'
        }
      },
      {
        selector: 'edge',
        style: {
          'width': '3px',
          'line-color': '#39CCCC',
          'target-arrow-color': '#39CCCC',
          'target-arrow-shape': 'triangle',
          'curve-style': 'bezier',
          'label': 'data(label)',
          'font-size': '12px',
          'text-background-color': '#fff',
          'text-background-opacity': 0.8,
          'text-background-padding': '3px',
          'text-wrap': 'wrap',
          'text-max-width': '80px',
          'loop-direction': '0deg',
          'loop-sweep': '30deg'
        }
      },
      {
        selector: 'edge:selected',
        style: {
          'line-color': '#FF851B',
          'target-arrow-color': '#FF851B',
          'width': '4px'
        }
      }
    ],
    layout: {
      name: 'preset'
    }
  })

  // 初始化边绘制工具
  eh = cy.edgehandles({
    handleNodes: 'node',
    handlePosition: 'middle',
    handleStyle: {
      'background-color': '#FF851B',
      'border-width': 2,
      'border-color': '#d66a00',
      'width': 12,
      'height': 12
    },
    hoverDelay: 150,
    snap: true,
    snapThreshold: 50,
    snapFrequency: 15,
    noEdgeEventsInDraw: true,
    disableBrowserGestures: true,
    start: function(sourceNode) {
      console.log('开始绘制边，源节点:', sourceNode.data().label)
    },
    complete: async function(sourceNode, targetNode, addedEdge) {
      console.log('完成绘制边:', sourceNode.data().label, '→', targetNode.data().label)
      
      // 弹出输入框让用户输入关系名
      const relationshipName = prompt('请输入关系名称:', '')
      if (!relationshipName || relationshipName.trim() === '') {
        // 用户取消或输入为空，删除刚创建的边
        addedEdge.remove()
        return
      }
      
      const trimmedRelationshipName = relationshipName.trim()
      
      // 检查是否已存在相同的关系
      const sourceId = sourceNode.id()
      const targetId = targetNode.id()
      const existingEdge = cy.edges().filter(e => 
        e.id() !== addedEdge.id() && // 排除当前边
        e.source().id() === sourceId && 
        e.target().id() === targetId &&
        e.data('label') === trimmedRelationshipName
      )
      
      if (existingEdge.length > 0) {
        alert(`从 "${sourceNode.data('label')}" 到 "${targetNode.data('label')}" 已存在名为 "${trimmedRelationshipName}" 的关系，请使用其他名称`)
        // 删除刚创建的边
        addedEdge.remove()
        return
      }
      
      // 更新边的标签
      addedEdge.data('label', trimmedRelationshipName)
      addedEdge.data('relationshipType', {
        type: trimmedRelationshipName,
        description: '',
        prop: {}
      })
      
      // 取消其他元素的选中状态
      cy.$(':selected').unselect()
      addedEdge.select()
      selectedElement.value = {
        isNode: false,
        element: addedEdge,
        data: JSON.parse(JSON.stringify(addedEdge.data())),
        sourceLabel: sourceNode.data('label'),
        targetLabel: targetNode.data('label')
      }
      
      // 自动保存新创建的关系定义到数据库
      try {
        await saveEdgeToDatabase(addedEdge, addedEdge.data())
        console.log('新关系定义已保存到数据库')
      } catch (error) {
        console.error('保存关系定义失败:', error)
        alert('保存关系定义失败: ' + error.message)
      }
      
      // 如果不是处于edgeMode，完成后自动禁用绘图模式
      if (!edgeMode.value) {
        eh.disableDrawMode()
      }
      // 重置右键绘图状态
      isRightClickDrawing = false
      rightClickSourceNode = null
    },
    stop: function(sourceNode) {
      // 绘图停止或取消时重置状态
      isRightClickDrawing = false
      rightClickSourceNode = null
      if (!edgeMode.value) {
        eh.disableDrawMode()
      }
    }
  })

  // 监听节点拖拽结束事件 - 保存位置
  cy.on('dragfree', 'node', (evt) => {
    saveNodePositions()
  })

  // 监听右键点击节点事件 - 创建关系（支持两次点击）
  cy.on('cxttap', 'node', async (evt) => {
    evt.preventDefault()
    const node = evt.target
    
    if (!rightClickSourceNode) {
      // 第一次右键点击：选择源节点
      rightClickSourceNode = node
      isRightClickDrawing = true
      console.log('右键点击源节点:', node.data().label)
      
      // 高亮源节点
      node.addClass('source-selected')
      
      // 显示提示信息
      node.data('originalLabel', node.data('label'))
      node.data('label', node.data('label') + ' →')
    } else {
      // 第二次右键点击：选择目标节点并创建关系（允许自连接）
      const targetNode = node
      console.log('右键点击目标节点，创建关系:', rightClickSourceNode.data().label, '→', targetNode.data().label)
      
      // 弹出输入框让用户输入关系名
      const relationshipName = prompt('请输入关系名称:', '')
      if (!relationshipName || relationshipName.trim() === '') {
        // 用户取消或输入为空，恢复源节点显示并重置状态
        rightClickSourceNode.removeClass('source-selected')
        rightClickSourceNode.data('label', rightClickSourceNode.data('originalLabel'))
        rightClickSourceNode = null
        isRightClickDrawing = false
        return
      }
      
      const trimmedRelationshipName = relationshipName.trim()
      
      // 检查是否已存在相同的关系
      const sourceId = rightClickSourceNode.id()
      const targetId = targetNode.id()
      const existingEdge = cy.edges().filter(e => 
        e.source().id() === sourceId && 
        e.target().id() === targetId &&
        e.data('label') === trimmedRelationshipName
      )
      
      if (existingEdge.length > 0) {
        alert(`从 "${rightClickSourceNode.data('label')}" 到 "${targetNode.data('label')}" 已存在名为 "${trimmedRelationshipName}" 的关系，请使用其他名称`)
        // 恢复源节点显示并重置状态
        rightClickSourceNode.removeClass('source-selected')
        rightClickSourceNode.data('label', rightClickSourceNode.data('originalLabel'))
        rightClickSourceNode = null
        isRightClickDrawing = false
        return
      }
      
      // 创建关系
      const newEdge = cy.add({
        group: 'edges',
        data: {
          id: `edge_${Date.now()}`,
          source: rightClickSourceNode.id(),
          target: targetNode.id(),
          label: trimmedRelationshipName,
          relationshipType: {
            type: trimmedRelationshipName,
            description: '',
            prop: {}
          }
        }
      })
      
      // 恢复源节点显示
      rightClickSourceNode.removeClass('source-selected')
      rightClickSourceNode.data('label', rightClickSourceNode.data('originalLabel'))
      
      // 选中新创建的边
      cy.$(':selected').unselect()
      newEdge.select()
      selectedElement.value = {
        isNode: false,
        element: newEdge,
        data: JSON.parse(JSON.stringify(newEdge.data())),
        sourceLabel: rightClickSourceNode.data('label'),
        targetLabel: targetNode.data('label')
      }
      
      // 自动保存新创建的关系定义到数据库
      try {
        await saveEdgeToDatabase(newEdge, newEdge.data())
        console.log('新关系定义已保存到数据库')
      } catch (error) {
        console.error('保存关系定义失败:', error)
        alert('保存关系定义失败: ' + error.message)
      }
      
      // 重置状态
      rightClickSourceNode = null
      isRightClickDrawing = false
    }
  })

  // 监听点击事件
  cy.on('tap', 'node', (evt) => {
    const node = evt.target
    
    // 如果有选中的源节点，先取消它
    if (rightClickSourceNode) {
      rightClickSourceNode.removeClass('source-selected')
      rightClickSourceNode.data('label', rightClickSourceNode.data('originalLabel'))
      rightClickSourceNode = null
      isRightClickDrawing = false
    }
    
    console.log('Node clicked:', node.data())
    // 取消其他元素的选中状态
    cy.$(':selected').unselect()
    node.select()
    selectedElement.value = {
      isNode: true,
      element: node,
      data: JSON.parse(JSON.stringify(node.data()))
    }
  })

  cy.on('tap', 'edge', (evt) => {
    const edge = evt.target
    console.log('Edge clicked:', edge.data())
    // 取消其他元素的选中状态
    cy.$(':selected').unselect()
    edge.select()
    selectedElement.value = {
      isNode: false,
      element: edge,
      data: JSON.parse(JSON.stringify(edge.data())),
      sourceLabel: edge.source().data('label'),
      targetLabel: edge.target().data('label')
    }
  })

  // 监听空白区域点击
  cy.on('tap', (evt) => {
    if (evt.target === cy) {
      console.log('Background clicked')
      cy.$(':selected').unselect()
      selectedElement.value = null
      
      // 如果有选中的源节点，取消它
      if (rightClickSourceNode) {
        rightClickSourceNode.removeClass('source-selected')
        rightClickSourceNode.data('label', rightClickSourceNode.data('originalLabel'))
        rightClickSourceNode = null
        isRightClickDrawing = false
      }
    }
  })

  // 监听双击事件
  cy.on('dbltap', 'node', (evt) => {
    const node = evt.target
    const newLabel = prompt('请输入新的类名:', node.data('label'))
    if (newLabel && newLabel.trim() !== node.data('label')) {
      // 检查是否已存在同名节点
      const existingNode = cy.nodes().filter(n => 
        n.id() !== node.id() && n.data('label') === newLabel.trim()
      )
      
      if (existingNode.length > 0) {
        alert(`类名 "${newLabel}" 已存在，请使用其他名称`)
        return
      }
      
      // 更新节点标签
      node.data('label', newLabel.trim())
      
      // 如果当前节点被选中，更新选中元素的数据
      if (selectedElement.value && selectedElement.value.element.id() === node.id()) {
        selectedElement.value.data.label = newLabel.trim()
      }
      
      console.log('Node label updated:', newLabel)
    }
  })

  cy.on('dbltap', 'edge', (evt) => {
    const edge = evt.target
    const newLabel = prompt('请输入新的关系名称:', edge.data('label'))
    if (newLabel && newLabel.trim() !== edge.data('label')) {
      const sourceId = edge.source().id()
      const targetId = edge.target().id()
      const sourceName = edge.source().data('label')
      const targetName = edge.target().data('label')
      
      const parallelEdges = cy.edges().filter(e => 
        e.id() !== edge.id() && 
        e.source().id() === sourceId && 
        e.target().id() === targetId &&
        e.data('label') === newLabel.trim()
      )
      
      if (parallelEdges.length > 0) {
        alert(`从 "${sourceName}" 到 "${targetName}" 已存在名为 "${newLabel}" 的关系，请使用其他名称`)
        return
      }
      
      // 更新关系标签
      edge.data('label', newLabel.trim())
      
      // 如果当前关系被选中，更新选中元素的数据
      if (selectedElement.value && selectedElement.value.element.id() === edge.id()) {
        selectedElement.value.data.label = newLabel.trim()
      }
      
      console.log('Edge label updated:', newLabel)
    }
  })

  // 从后端API加载schema数据
  await loadSchemaFromAPI()
}

const loadSchemaFromAPI = async () => {
  try {
    console.log('正在从后端API加载schema数据...')
    
    // 获取类定义
    const classes = await getAllClasses()
    console.log('获取到类定义:', classes)
    
    // 获取关系定义
    const relationships = await getAllRelationships()
    console.log('获取到关系定义:', relationships)
    
    if (classes.length === 0) {
      console.warn('未获取到类定义，使用默认示例数据')
      addDefaultNodes()
      return
    }
    
    // 创建节点
    const nodeMap = new Map()
    
    classes.forEach((classInfo, index) => {
      const nodeId = `node_${classInfo.name}`
      
      const nodeData = {
        id: nodeId,
        label: classInfo.name,
        fromDatabase: true, // 标识这是从数据库加载的节点
        classData: {
          meta: {
            description: classInfo.description,
            specialPrompt: classInfo.specialPrompt,
            scope: classInfo.properties?.scope === true,
            color: classInfo.color || '#0074D9' // 添加颜色字段，如果没有则使用默认蓝色
          },
          prop: classInfo.properties || {}
        }
      }
      
      cy.add({
        group: 'nodes',
        data: nodeData,
        position: { x: 0, y: 0 } // 临时位置，稍后会重新布局
      })
      
      nodeMap.set(classInfo.name, nodeId)
    })
    
    // 创建关系
    relationships.forEach((relInfo, index) => {
      const sourceNodeId = nodeMap.get(relInfo.start)
      const targetNodeId = nodeMap.get(relInfo.end)
      
      if (sourceNodeId && targetNodeId) {
        relInfo.types.forEach((typeInfo, typeIndex) => {
          const edgeId = `edge_${relInfo.start}_${relInfo.end}_${typeInfo.type}_${index}_${typeIndex}`
          
          cy.add({
            group: 'edges',
            data: {
              id: edgeId,
              source: sourceNodeId,
              target: targetNodeId,
              label: typeInfo.type,
              relationshipType: {
                type: typeInfo.type,
                description: typeInfo.description,
                prop: typeInfo.prop || {}
              }
            }
          })
        })
      }
    })
    
    console.log('Schema数据加载完成')
    
    // 尝试加载保存的位置：先从服务器加载，再从本地缓存加载，都没有则执行智能布局
    setTimeout(async () => {
      // 优先从服务器加载
      let positionsRestored = await loadNodePositionsFromServer()
      
      // 如果服务器没有布局，尝试从本地缓存加载
      if (!positionsRestored) {
        positionsRestored = loadNodePositions()
      }
      
      if (!positionsRestored) {
        console.log('未找到保存的布局，执行智能布局')
        smartLayout()
      } else {
        console.log('已恢复保存的布局')
        cy.fit()
      }
    }, 100)
    
  } catch (error) {
    console.error('加载schema数据失败:', error)
    console.log('使用默认示例数据')
    addDefaultNodes()
  }
}

const addDefaultNodes = () => {
  const sampleNodes = [
    // {
    //   id: 'node_sample_1',
    //   label: '疾病',
    //   classData: {
    //     meta: {
    //       description: '机体在致病因素作用下发生的异常生命活动过程',
    //       specialPrompt: '主要关注慢性病、常见病',
    //       scope: false,
    //       color: '#0074D9' // 默认蓝色
    //     },
    //     prop: {
    //       name: '名称',
    //       description: '描述'
    //     }
    //   },
    //   position: { x: 300, y: 200 }
    // },
    // {
    //   id: 'node_sample_2',
    //   label: '症状',
    //   classData: {
    //     meta: {
    //       description: '疾病过程中机体内的异常变化和主观感觉的异常',
    //       specialPrompt: '主要关注慢性病的常见症状',
    //       color: '#0074D9' // 默认蓝色
    //     },
    //     prop: {
    //       name: '名称',
    //       description: '描述'
    //     }
    //   },
    //   position: { x: 600, y: 200 }
    // },
    // {
    //   id: 'node_sample_3',
    //   label: '治疗机制',
    //   classData: {
    //     meta: {
    //       description: '为了治疗疾病所需要的医学机制',
    //       color: '#0074D9' // 默认蓝色
    //     },
    //     prop: {
    //       name: '名称',
    //       description: '描述'
    //     }
    //   },
    //   position: { x: 450, y: 400 }
    // }
  ]

  sampleNodes.forEach(nodeData => {
    cy.add({
      group: 'nodes',
      data: {
        id: nodeData.id,
        label: nodeData.label,
        classData: nodeData.classData
      },
      position: nodeData.position
    })
  })

  // 添加示例关系
  cy.add({
    group: 'edges',
    data: {
      id: 'edge_sample_1',
      source: 'node_sample_1',
      target: 'node_sample_2',
      label: '表现为',
      relationshipType: {
        type: '表现为',
        description: '表示某种疾病表现为某种症状',
        prop: {
          medical_reliability: '医学可靠性',
          prevalence: '常见程度',
          reason: '建立关系的原因说明'
        }
      }
    }
  })

  cy.add({
    group: 'edges',
    data: {
      id: 'edge_sample_2',
      source: 'node_sample_1',
      target: 'node_sample_3',
      label: '需要',
      relationshipType: {
        type: '需要',
        description: '表示某种疾病需要某种治疗机制',
        prop: {
          medical_reliability: '医学可靠性',
          prevalence: '常见程度'
        }
      }
    }
  })
}

// 其他方法保持不变...
const addNode = async () => {
  // 弹出输入框让用户输入类名
  const className = prompt('请输入类名:', '')
  if (!className || className.trim() === '') {
    return // 用户取消或输入为空
  }
  
  const trimmedClassName = className.trim()
  
  // 检查是否已存在同名节点
  const existingNode = cy.nodes().filter(n => n.data('label') === trimmedClassName)
  if (existingNode.length > 0) {
    alert(`类名 "${trimmedClassName}" 已存在，请使用其他名称`)
    return
  }
  
  const nodeId = `node_${++nodeCounter}`
  const position = { x: Math.random() * 400 + 100, y: Math.random() * 400 + 100 }
  
  cy.add({
    group: 'nodes',
    data: {
      id: nodeId,
      label: trimmedClassName,
      classData: {
        meta: {
          description: '',
          specialPrompt: '',
          scope: false,
          color: '#0074D9' // 默认蓝色
        },
        prop: {
          name: '名称',
          description: '描述'
        }
      }
    },
    position: position
  })
  
  // 选中新创建的节点
  const newNode = cy.getElementById(nodeId)
  cy.$(':selected').unselect()
  newNode.select()
  selectedElement.value = {
    isNode: true,
    element: newNode,
    data: JSON.parse(JSON.stringify(newNode.data()))
  }
  
  // 自动保存新创建的类定义到数据库
  try {
    await saveNodeToDatabase(newNode.data())
    console.log('新类定义已保存到数据库')
    // 标记节点为已保存到数据库
    newNode.data('fromDatabase', true)
  } catch (error) {
    console.error('保存类定义失败:', error)
    alert('保存类定义失败: ' + error.message)
  }
}

const deleteSelected = async () => {
  const selected = cy.$(':selected')
  if (selected.length === 0) {
    alert('请先选择要删除的元素')
    return
  }
  
  const selectedNode = selected.filter('node')
  const selectedEdge = selected.filter('edge')
  
  if (selectedNode.length > 0) {
    const node = selectedNode[0]
    const className = node.data('label')
    
    try {
      const validation = await validateNodeDeletion(className)
      
      // 检查是否有实例或关系
      const hasData = validation.instanceCount > 0 || validation.relationshipCount > 0
      
      if (hasData) {
        const confirmDelete = confirm(
          `类 "${className}" 存在 ${validation.instanceCount} 个实例和 ${validation.relationshipCount} 个关系。\n` +
          `删除后将级联删除所有相关数据。\n\n确定要继续删除吗？`
        )
        if (!confirmDelete) {
          return
        }
      }
      
      const result = await deleteNode({ 
        className,
        cascadeDelete: hasData
      })
      if (result) {
        node.remove()
        selectedElement.value = null
      }
    } catch (error) {
      console.error('删除节点失败:', error)
      alert('删除节点时发生错误')
    }
  }
  
  if (selectedEdge.length > 0) {
    const edge = selectedEdge[0]
    const startClass = edge.source().data('label')
    const endClass = edge.target().data('label')
    const relationshipType = edge.data('label')
    
    try {
      const validation = await validateRelationshipDeletion(startClass, endClass, relationshipType)
      
      // 检查是否有实例连接
      const hasData = validation.relationshipCount > 0
      
      if (hasData) {
        const confirmDelete = confirm(
          `关系 "${startClass} -[${relationshipType}]-> ${endClass}" 存在 ${validation.relationshipCount} 个实例连接。\n` +
          `删除后将级联删除所有相关数据。\n\n确定要继续删除吗？`
        )
        if (!confirmDelete) {
          return
        }
      }
      
      const result = await deleteRelationship({ 
        startClass, 
        endClass, 
        relationshipType,
        cascadeDelete: hasData
      })
      if (result) {
        edge.remove()
        selectedElement.value = null
        alert(`关系 "${startClass} -[${relationshipType}]-> ${endClass}" 删除成功`)
      }
    } catch (error) {
      console.error('删除关系失败:', error)
      alert('删除关系时发生错误')
    }
  }
}

const resetView = () => {
  cy.fit()
}

const smartLayout = () => {
  // 使用 COSE (Compound Spring Embedder) 布局算法
  // 这是一种力导向布局，会考虑节点之间的关系
  const layout = cy.layout({
    name: 'cose',
    animate: true,
    animationDuration: 1000,
    animationEasing: 'ease-out',
    // 节点之间的理想距离
    idealEdgeLength: 200,
    // 节点之间的排斥力
    nodeRepulsion: 8000,
    // 重叠避免因子
    nodeOverlap: 20,
    // 刷新率
    refresh: 20,
    // 是否适配视图
    fit: true,
    // 是否在布局后留白边距
    padding: 50,
    // 是否随机初始位置（false会使用当前位置）
    randomize: false,
    // 组件间距
    componentSpacing: 100,
    // 是否考虑边的方向
    edgeElasticity: 100,
    // 嵌套因子
    nestingFactor: 1.2,
    // 重力
    gravity: 1,
    // 迭代次数
    numIter: 1000,
    // 初始温度
    initialTemp: 200,
    // 降温率
    coolingFactor: 0.95,
    // 最小温度
    minTemp: 1.0
  })
  
  // 监听布局完成事件，保存节点位置
  layout.on('layoutstop', () => {
    console.log('智能布局完成，保存节点位置')
    saveNodePositions()
  })
  
  layout.run()
}

const resetLayoutPositions = () => {
  if (confirm('确定要清除保存的布局并重新执行智能布局吗？')) {
    // 清除保存的位置，使用 StorageUtils 按namespace隔离
    try {
      StorageUtils.removeStorageValue('graph-node-positions')
      console.log('已清除保存的节点位置')
    } catch (error) {
      console.error('清除节点位置失败:', error)
    }
    // 重新执行智能布局
    smartLayout()
  }
}

const clearGraph = () => {
  if (confirm('确定要清空整个图谱吗？此操作不可撤销。')) {
    cy.elements().remove()
    selectedElement.value = null
    // 清空保存的节点位置，使用 StorageUtils
    try {
      StorageUtils.removeStorageValue('graph-node-positions')
      console.log('已清空保存的节点位置')
    } catch (error) {
      console.error('清空节点位置失败:', error)
    }
  }
}

const exportData = () => {
  const data = {
    nodes: cy.nodes().map(node => ({
      id: node.id(),
      label: node.data('label'),
      classData: node.data('classData'),
      position: node.position()
    })),
    edges: cy.edges().map(edge => ({
      id: edge.id(),
      source: edge.source().id(),
      target: edge.target().id(),
      label: edge.data('label'),
      relationshipType: edge.data('relationshipType')
    }))
  }
  
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'graph-data.json'
  a.click()
  URL.revokeObjectURL(url)
}

const importData = () => {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = '.json'
  input.onchange = (e) => {
    const file = e.target.files[0]
    if (file) {
      const reader = new FileReader()
      reader.onload = (e) => {
        try {
          const data = JSON.parse(e.target.result)
          cy.elements().remove()
          
          // 添加节点
          data.nodes.forEach(nodeData => {
            cy.add({
              group: 'nodes',
              data: {
                id: nodeData.id,
                label: nodeData.label,
                classData: nodeData.classData
              },
              position: nodeData.position
            })
          })
          
          // 添加边
          data.edges.forEach(edgeData => {
            cy.add({
              group: 'edges',
              data: {
                id: edgeData.id,
                source: edgeData.source,
                target: edgeData.target,
                label: edgeData.label,
                relationshipType: edgeData.relationshipType
              }
            })
          })
          
          selectedElement.value = null
          
          // 保存导入的节点位置
          saveNodePositions()
          
        } catch (error) {
          console.error('导入数据失败:', error)
          alert('导入数据失败，请检查文件格式')
        }
      }
      reader.readAsText(file)
    }
  }
  input.click()
}

const updateNode = async (updatedData, shouldSave = false) => {
  if (selectedElement.value && selectedElement.value.isNode) {
    const node = selectedElement.value.element
    node.data(updatedData)
    selectedElement.value.data = JSON.parse(JSON.stringify(node.data()))
    
    // 如果需要保存到数据库
    if (shouldSave) {
      try {
        await saveNodeToDatabase(updatedData)
        console.log('类定义已保存到数据库')
      } catch (error) {
        console.error('保存类定义失败:', error)
        alert('保存类定义失败: ' + error.message)
      }
    }
  }
}

const saveNodeToDatabase = async (nodeData) => {
  const classData = nodeData.classData
  
  // 构建请求参数（后端会自动判断新增还是更新）
  const param = {
    className: nodeData.label,
    description: classData.meta.description || '',
    specialPrompt: classData.meta.specialPrompt || '',
    isScope: classData.meta.scope || false,
    color: classData.meta.color || '#0074D9', // 添加颜色字段
    properties: classData.prop || {}
  }
  
  try {
    await saveClassDefinition(param)
    
    // 如果是新建操作且保存成功，更新节点数据标识
    if (!nodeData.fromDatabase) {
      nodeData.fromDatabase = true
      // 同时更新cytoscape中的节点数据
      const node = cy.getElementById(nodeData.id)
      if (node) {
        node.data('fromDatabase', true)
      }
    }
  } catch (error) {
    // 保存失败，抛出错误
    throw error
  }
}

const updateEdge = async (updatedData, shouldSave = false) => {
  if (selectedElement.value && !selectedElement.value.isNode) {
    const edge = selectedElement.value.element
    edge.data(updatedData)
    selectedElement.value.data = JSON.parse(JSON.stringify(edge.data()))
    
    // 如果需要保存到数据库
    if (shouldSave) {
      try {
        await saveEdgeToDatabase(edge, updatedData)
        console.log('关系定义已保存到数据库')
      } catch (error) {
        console.error('保存关系定义失败:', error)
        alert('保存关系定义失败: ' + error.message)
      }
    }
  }
}

const saveEdgeToDatabase = async (edge, edgeData) => {
  const relationshipType = edgeData.relationshipType
  const sourceNode = edge.source()
  const targetNode = edge.target()
  
  // 构建请求参数（后端会自动判断新增还是更新）
  const param = {
    startClass: sourceNode.data('label'),
    endClass: targetNode.data('label'),
    relationshipType: relationshipType.type,
    description: relationshipType.description || '',
    properties: relationshipType.prop || {}
  }
  
  await saveRelationshipDefinition(param)
}

const closeEditor = () => {
  selectedElement.value = null
  cy.$(':selected').unselect()
}

const toggleHint = () => {
  showHint.value = !showHint.value
}

const handleKeyDown = (event) => {
  // 如果提示框显示，按任意键隐藏
  if (showHint.value) {
    event.preventDefault()
    showHint.value = false
    return
  }
  
  // 检查焦点是否在输入框、文本框或可编辑元素中
  const target = event.target
  const isEditing = target.tagName === 'INPUT' || 
                    target.tagName === 'TEXTAREA' || 
                    target.isContentEditable
  
  if (event.ctrlKey && event.key === 'n') {
    event.preventDefault()
    addNode()
  } else if (event.key === 'Delete' || event.key === 'Backspace') {
    // 只有在不是编辑状态时才触发删除选中元素
    if (!isEditing) {
      event.preventDefault()
      deleteSelected()
    }
  }
}

// 保存节点位置到 localStorage（现在支持命名空间）
const saveNodePositions = () => {
  if (!cy) return
  
  const positions = {}
  cy.nodes().forEach(node => {
    const label = node.data('label')
    const pos = node.position()
    positions[label] = { x: pos.x, y: pos.y }
  })
  
  try {
    // 使用 StorageUtils 保存，自动按namespace前缀
    StorageUtils.setStorageValue('graph-node-positions', positions)
    console.log('节点位置已保存:', positions)
  } catch (error) {
    console.error('保存节点位置失败:', error)
  }
}

// 从 localStorage 加载节点位置（现在支持命名空间）
const loadNodePositions = () => {
  if (!cy) return false
  
  try {
    // 使用 StorageUtils 读取，自动按namespace前缀
    const positions = StorageUtils.getStorageValue('graph-node-positions')
    if (!positions) {
      return false
    }
    
    let restoredCount = 0
    
    cy.nodes().forEach(node => {
      const label = node.data('label')
      if (positions[label]) {
        node.position(positions[label])
        restoredCount++
      }
    })
    
    console.log(`已恢复 ${restoredCount} 个节点的位置`)
    return restoredCount > 0
  } catch (error) {
    console.error('加载节点位置失败:', error)
    return false
  }
}

// 从服务器加载节点位置
const loadNodePositionsFromServer = async () => {
  if (!cy) return false
  
  try {
    const namespaceName = namespaceStore.currentNamespace
    console.log('从服务器加载布局，命名空间:', namespaceName)
    
    const result = await getGraphLayout({ namespaceName })
    
    if (!result || !result.positions || Object.keys(result.positions).length === 0) {
      console.log('服务器没有保存的布局')
      return false
    }
    
    let restoredCount = 0
    
    cy.nodes().forEach(node => {
      const label = node.data('label')
      if (result.positions[label]) {
        node.position(result.positions[label])
        restoredCount++
      }
    })
    
    console.log(`从服务器恢复了 ${restoredCount} 个节点的位置`)
    
    // 同时更新本地缓存
    if (restoredCount > 0) {
      StorageUtils.setStorageValue('graph-node-positions', result.positions)
    }
    
    return restoredCount > 0
  } catch (error) {
    console.error('从服务器加载布局失败:', error)
    return false
  }
}

// 保存布局到服务器
const saveLayoutToServer = async () => {
  if (!cy) return
  
  savingLayout.value = true
  
  try {
    const positions = {}
    cy.nodes().forEach(node => {
      const label = node.data('label')
      const pos = node.position()
      positions[label] = { x: pos.x, y: pos.y }
    })
    
    const namespaceName = namespaceStore.currentNamespace
    await saveGraphLayout({
      namespaceName,
      positions
    })
    
    // 同时更新本地缓存
    StorageUtils.setStorageValue('graph-node-positions', positions)
    
    console.log('布局已保存到服务器')
    alert('布局保存成功！')
  } catch (error) {
    console.error('保存布局到服务器失败:', error)
    alert('保存布局失败: ' + (error.message || '未知错误'))
  } finally {
    savingLayout.value = false
  }
}
</script>

<style scoped>
.graph-editor {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f5f5f5;
}

.toolbar {
  display: flex;
  gap: 10px;
  padding: 15px;
  background: white;
  border-bottom: 1px solid #ddd;
  flex-wrap: wrap;
}

.btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
  background: #0074D9;
  color: white;
}

.btn:hover {
  background: #0056b3;
  transform: translateY(-1px);
}

.btn.active {
  background: #FF851B;
}

.btn.danger {
  background: #FF4136;
}

.btn.danger:hover {
  background: #d63031;
}

.btn.warning {
  background: #FF851B;
}

.btn.warning:hover {
  background: #e67e22;
}

.btn.info {
  background: #39CCCC;
}

.btn.info:hover {
  background: #00b894;
}

.btn.success {
  background: #2ECC40;
}

.btn.success:hover {
  background: #27ae60;
}

.btn.primary {
  background: #3498db;
}

.btn.primary:hover {
  background: #2980b9;
}

.btn.primary:disabled {
  background: #95a5a6;
  cursor: not-allowed;
  transform: none;
}

.btn.help {
  background: #B10DC9;
}

.btn.help:hover {
  background: #8e0aa3;
}

.content {
  display: flex;
  flex: 1;
  position: relative;
}

.cy-container {
  flex: 1;
  position: relative;
  min-width: 0;
  overflow: hidden;
}

.hint-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  pointer-events: auto;
}

.hint-box {
  background: white;
  padding: 30px;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
  max-width: 500px;
  max-height: 80vh;
  overflow-y: auto;
  animation: fadeInScale 0.2s ease-out;
}

@keyframes fadeInScale {
  from {
    opacity: 0;
    transform: scale(0.9);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

.hint-box h3 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 18px;
}

.hint-box ul {
  margin: 0;
  padding-left: 20px;
  color: #666;
  line-height: 1.6;
}

.hint-box li {
  margin-bottom: 8px;
}

.hint-footer {
  margin: 20px 0 0 0;
  padding-top: 15px;
  border-top: 1px solid #ddd;
  text-align: center;
  color: #999;
  font-size: 13px;
  font-style: italic;
}

.editor-panel {
  position: absolute;
  top: 0;
  right: 0;
  width: 500px;
  height: 100%;
  z-index: 100;
  background: white;
  border-right: 1px solid #ddd;
  box-shadow: 4px 0 24px rgba(0, 0, 0, 0.12);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* 响应式设计：在小屏幕上调整editor-panel宽度 */
@media (max-width: 1200px) {
  .editor-panel {
    width: 300px;
  }
}

@media (max-width: 768px) {
  .editor-panel {
    width: 280px;
  }
}
</style>
