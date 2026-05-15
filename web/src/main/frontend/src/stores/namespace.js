/**
 * 命名空间 Store
 * 使用 Pinia 管理命名空间状态
 */
import { defineStore } from 'pinia'
import { getNamespaceList } from '../api/namespace.js'

export const useNamespaceStore = defineStore('namespace', {
  // 状态
  state: () => ({
    // 当前命名空间
    currentNamespace: localStorage.getItem('kg_current_namespace') || 'default',
    
    // 命名空间列表
    namespaceList: [],
    
    // 加载状态
    loading: false,
    
    // 错误信息
    error: null
  }),

  // 计算属性
  getters: {
    /**
     * 获取当前命名空间对象
     */
    currentNamespaceObj: (state) => {
      return state.namespaceList.find(ns => ns.namespaceName === state.currentNamespace)
    },

    /**
     * 判断是否有命名空间列表
     */
    hasNamespaces: (state) => {
      return state.namespaceList.length > 0
    },

    /**
     * 获取命名空间数量
     */
    namespaceCount: (state) => {
      return state.namespaceList.length
    }
  },

  // 操作方法
  actions: {
    /**
     * 设置当前命名空间
     */
    setCurrentNamespace(namespace) {
      this.currentNamespace = namespace
      localStorage.setItem('kg_current_namespace', namespace)
      console.debug('切换命名空间:', namespace)
    },

    /**
     * 切换命名空间
     */
    switchNamespace(namespace) {
      this.setCurrentNamespace(namespace)
      // 触发全局事件，通知其他组件命名空间已切换
      window.dispatchEvent(new CustomEvent('namespace-changed', { 
        detail: { namespace } 
      }))
    },

    /**
     * 加载命名空间列表
     */
    async loadNamespaceList() {
      this.loading = true
      this.error = null
      try {
        const list = await getNamespaceList()
        this.namespaceList = list
        console.debug('加载命名空间列表成功:', list.length)
        return list
      } catch (error) {
        this.error = error.message || '加载命名空间列表失败'
        console.error('加载命名空间列表失败:', error)
        throw error
      } finally {
        this.loading = false
      }
    },

    /**
     * 添加命名空间到列表
     */
    addNamespace(namespace) {
      const index = this.namespaceList.findIndex(ns => ns.id === namespace.id)
      if (index === -1) {
        this.namespaceList.push(namespace)
      } else {
        this.namespaceList[index] = namespace
      }
    },

    /**
     * 更新命名空间
     */
    updateNamespace(namespace) {
      const index = this.namespaceList.findIndex(ns => ns.id === namespace.id)
      if (index !== -1) {
        this.namespaceList[index] = namespace
        // 如果更新的是当前命名空间，同步更新
        if (this.currentNamespaceObj?.id === namespace.id) {
          this.setCurrentNamespace(namespace.namespaceName)
        }
      }
    },

    /**
     * 删除命名空间
     */
    removeNamespace(id) {
      const index = this.namespaceList.findIndex(ns => ns.id === id)
      if (index !== -1) {
        const removed = this.namespaceList.splice(index, 1)[0]
        // 如果删除的是当前命名空间，切换到 default
        if (this.currentNamespace === removed.namespaceName) {
          this.switchNamespace('default')
        }
      }
    },

    /**
     * 重置 store
     */
    $reset() {
      this.currentNamespace = 'default'
      this.namespaceList = []
      this.loading = false
      this.error = null
      localStorage.setItem('kg_current_namespace', 'default')
    }
  }
})

// 兼容旧代码的导出
export function getCurrentNamespace() {
  const store = useNamespaceStore()
  return store.currentNamespace
}

export function setCurrentNamespace(namespace) {
  const store = useNamespaceStore()
  store.setCurrentNamespace(namespace)
}

