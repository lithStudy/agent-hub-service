/**
 * API配置文件
 * 统一管理所有API相关的基础配置
 */

// API基础地址配置
export const API_CONFIG = {
  // 基础API地址 - 从环境变量获取
  BASE_URL: import.meta.env.VITE_API_BASE_URL,
  
  // 请求超时时间（毫秒）
  TIMEOUT: 50000,
  
  // 默认请求头
  DEFAULT_HEADERS: {
    'Content-Type': 'application/json'
  },
  
  // 调试模式
  DEBUG: import.meta.env.VITE_DEBUG === 'true'
}
