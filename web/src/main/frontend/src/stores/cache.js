/**
 * 缓存 Store
 * 管理应用级缓存数据，如类定义、关系定义等
 */
import { defineStore } from 'pinia'
import { useNamespaceStore } from './namespace'

export const useCacheStore = defineStore('cache', {
  state: () => ({
    // 类定义缓存 { namespace: { className: classData } }
    classes: {},
    
    // 关系定义缓存 { namespace: { key: relationshipData } }
    relationships: {},
    
    // 实例缓存 { namespace: { className: [instances] } }
    instances: {},
    
    // 缓存时间戳 { namespace: { cacheKey: timestamp } }
    timestamps: {},
    
    // 缓存过期时间（毫秒），默认 5 分钟
    cacheExpiry: 5 * 60 * 1000
  }),

  getters: {
    /**
     * 获取当前命名空间
     */
    currentNamespace() {
      const namespaceStore = useNamespaceStore()
      return namespaceStore.currentNamespace
    },

    /**
     * 获取当前命名空间的类定义缓存
     */
    currentClasses: (state) => {
      const namespaceStore = useNamespaceStore()
      const ns = namespaceStore.currentNamespace
      return state.classes[ns] || {}
    },

    /**
     * 获取当前命名空间的关系定义缓存
     */
    currentRelationships: (state) => {
      const namespaceStore = useNamespaceStore()
      const ns = namespaceStore.currentNamespace
      return state.relationships[ns] || {}
    },

    /**
     * 获取当前命名空间的实例缓存
     */
    currentInstances: (state) => {
      const namespaceStore = useNamespaceStore()
      const ns = namespaceStore.currentNamespace
      return state.instances[ns] || {}
    }
  },

  actions: {
    /**
     * 检查缓存是否过期
     */
    isCacheExpired(cacheKey) {
      const ns = this.currentNamespace
      const timestamp = this.timestamps[ns]?.[cacheKey]
      if (!timestamp) return true
      
      const now = Date.now()
      return (now - timestamp) > this.cacheExpiry
    },

    /**
     * 设置缓存
     */
    setCache(cacheType, key, data) {
      const ns = this.currentNamespace
      
      // 初始化命名空间缓存
      if (!this[cacheType][ns]) {
        this[cacheType][ns] = {}
      }
      if (!this.timestamps[ns]) {
        this.timestamps[ns] = {}
      }

      // 设置数据和时间戳
      this[cacheType][ns][key] = data
      this.timestamps[ns][`${cacheType}:${key}`] = Date.now()
      
      console.debug(`缓存已设置 [${ns}][${cacheType}][${key}]`)
    },

    /**
     * 获取缓存
     */
    getCache(cacheType, key) {
      const ns = this.currentNamespace
      const cacheKey = `${cacheType}:${key}`
      
      // 检查是否过期
      if (this.isCacheExpired(cacheKey)) {
        console.debug(`缓存已过期 [${ns}][${cacheKey}]`)
        return null
      }

      return this[cacheType][ns]?.[key] || null
    },

    /**
     * 删除缓存
     */
    removeCache(cacheType, key) {
      const ns = this.currentNamespace
      const cacheKey = `${cacheType}:${key}`
      
      if (this[cacheType][ns]) {
        delete this[cacheType][ns][key]
      }
      if (this.timestamps[ns]) {
        delete this.timestamps[ns][cacheKey]
      }
      
      console.debug(`缓存已删除 [${ns}][${cacheKey}]`)
    },

    /**
     * 清除当前命名空间的所有缓存
     */
    clearCurrentNamespaceCache() {
      const ns = this.currentNamespace
      
      delete this.classes[ns]
      delete this.relationships[ns]
      delete this.instances[ns]
      delete this.timestamps[ns]
      
      console.debug(`已清除命名空间 [${ns}] 的所有缓存`)
    },

    /**
     * 清除所有缓存
     */
    clearAllCache() {
      this.classes = {}
      this.relationships = {}
      this.instances = {}
      this.timestamps = {}
      
      console.debug('已清除所有缓存')
    },

    /**
     * 设置类定义缓存
     */
    setClass(className, classData) {
      this.setCache('classes', className, classData)
    },

    /**
     * 获取类定义缓存
     */
    getClass(className) {
      return this.getCache('classes', className)
    },

    /**
     * 设置关系定义缓存
     */
    setRelationship(key, relationshipData) {
      this.setCache('relationships', key, relationshipData)
    },

    /**
     * 获取关系定义缓存
     */
    getRelationship(key) {
      return this.getCache('relationships', key)
    },

    /**
     * 设置实例缓存
     */
    setInstances(className, instances) {
      this.setCache('instances', className, instances)
    },

    /**
     * 获取实例缓存
     */
    getInstances(className) {
      return this.getCache('instances', className)
    },

    /**
     * 设置缓存过期时间
     */
    setCacheExpiry(milliseconds) {
      this.cacheExpiry = milliseconds
      console.debug(`缓存过期时间已设置为: ${milliseconds}ms`)
    }
  }
})

