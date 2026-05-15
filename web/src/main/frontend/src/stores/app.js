/**
 * 应用 Store
 * 管理应用全局状态和设置
 */
import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    // 应用标题
    title: '知识图谱管理系统',
    
    // 应用版本
    version: '1.0.0',
    
    // 侧边栏折叠状态
    sidebarCollapsed: localStorage.getItem('kg_sidebar_collapsed') === 'true',
    
    // 主题模式 light/dark
    theme: localStorage.getItem('kg_theme') || 'light',
    
    // 全局加载状态
    loading: false,
    
    // 全局加载文本
    loadingText: '加载中...',
    
    // 通知列表
    notifications: [],
    
    // API 基础配置
    // apiConfig: {
    //   baseURL: 'http://localhost:8090/agent-hub',
    //   timeout: 30000
    // },
    
    // 用户设置
    userSettings: {
      pageSize: 20,
      autoSave: true,
      showHints: true
    }
  }),

  getters: {
    /**
     * 获取未读通知数量
     */
    unreadNotificationCount: (state) => {
      return state.notifications.filter(n => !n.read).length
    },

    /**
     * 是否为暗黑模式
     */
    isDarkMode: (state) => {
      return state.theme === 'dark'
    }
  },

  actions: {
    /**
     * 切换侧边栏
     */
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed
      localStorage.setItem('kg_sidebar_collapsed', this.sidebarCollapsed)
    },

    /**
     * 设置侧边栏状态
     */
    setSidebarCollapsed(collapsed) {
      this.sidebarCollapsed = collapsed
      localStorage.setItem('kg_sidebar_collapsed', collapsed)
    },

    /**
     * 切换主题
     */
    toggleTheme() {
      this.theme = this.theme === 'light' ? 'dark' : 'light'
      localStorage.setItem('kg_theme', this.theme)
      this.applyTheme()
    },

    /**
     * 设置主题
     */
    setTheme(theme) {
      this.theme = theme
      localStorage.setItem('kg_theme', theme)
      this.applyTheme()
    },

    /**
     * 应用主题到 DOM
     */
    applyTheme() {
      document.documentElement.setAttribute('data-theme', this.theme)
    },

    /**
     * 显示全局加载
     */
    showLoading(text = '加载中...') {
      this.loading = true
      this.loadingText = text
    },

    /**
     * 隐藏全局加载
     */
    hideLoading() {
      this.loading = false
    },

    /**
     * 添加通知
     */
    addNotification(notification) {
      const id = Date.now()
      this.notifications.push({
        id,
        read: false,
        timestamp: new Date(),
        ...notification
      })
      return id
    },

    /**
     * 标记通知为已读
     */
    markNotificationAsRead(id) {
      const notification = this.notifications.find(n => n.id === id)
      if (notification) {
        notification.read = true
      }
    },

    /**
     * 删除通知
     */
    removeNotification(id) {
      const index = this.notifications.findIndex(n => n.id === id)
      if (index !== -1) {
        this.notifications.splice(index, 1)
      }
    },

    /**
     * 清除所有通知
     */
    clearNotifications() {
      this.notifications = []
    },

    /**
     * 更新用户设置
     */
    updateUserSettings(settings) {
      this.userSettings = { ...this.userSettings, ...settings }
      localStorage.setItem('kg_user_settings', JSON.stringify(this.userSettings))
    },

    /**
     * 加载用户设置
     */
    loadUserSettings() {
      try {
        const settings = localStorage.getItem('kg_user_settings')
        if (settings) {
          this.userSettings = { ...this.userSettings, ...JSON.parse(settings) }
        }
      } catch (error) {
        console.error('加载用户设置失败:', error)
      }
    },

    /**
     * 初始化应用
     */
    initialize() {
      this.applyTheme()
      this.loadUserSettings()
      console.debug('应用初始化完成')
    }
  }
})

