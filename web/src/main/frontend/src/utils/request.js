/**
 * Axios请求配置
 * 统一管理HTTP请求，包括请求拦截、响应拦截、错误处理等
 */
import axios from 'axios'
import { API_CONFIG } from '../config/api.js'
import { useNamespaceStore } from '../stores/index.js'

// 创建axios实例
const service = axios.create({
  baseURL: API_CONFIG.BASE_URL,
  timeout: API_CONFIG.TIMEOUT,
  headers: API_CONFIG.DEFAULT_HEADERS
})

// 请求拦截器
service.interceptors.request.use(
  config => {
    // 自动添加命名空间头
    try {
      const namespaceStore = useNamespaceStore()
      const namespace = namespaceStore.currentNamespace
      if (namespace) {
        config.headers['X-Namespace'] = namespace
        console.debug('API请求添加命名空间头:', namespace)
      } else {
        console.warn('当前命名空间为空')
      }
    } catch (e) {
      console.error('获取命名空间失败:', e)
    }
    
    return config
  },
  error => {
    // 请求错误处理
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  /**
   * 通过自定义code判断请求状态
   * 这里约定后端返回格式为：{ success: boolean, data: any, message: string }
   */
  response => {
    const res = response.data

    // 如果success不为true，判断为错误
    if (!res.success) {
      console.error('API响应错误:', res.message || 'Error')
      return Promise.reject(new Error(res.message || 'Error'))
    } else {
      // 返回data字段的数据
      return res.data
    }
  },
  error => {
    // HTTP错误处理
    console.error('HTTP错误:', error)
    
    // 处理常见的HTTP错误状态
    if (error.response) {
      const status = error.response.status
      switch (status) {
        case 400:
          console.error('请求参数错误')
          break
        case 401:
          console.error('未授权，请重新登录')
          break
        case 403:
          console.error('拒绝访问')
          break
        case 404:
          console.error('请求的资源不存在')
          break
        case 500:
          console.error('服务器内部错误')
          break
        case 502:
          console.error('网关错误')
          break
        case 503:
          console.error('服务不可用')
          break
        case 504:
          console.error('网关超时')
          break
        default:
          console.error(`连接错误 ${status}`)
      }
    } else if (error.request) {
      console.error('无法连接到服务器')
    } else {
      console.error('请求配置错误:', error.message)
    }
    
    return Promise.reject(error)
  }
)

export default service

