/**
 * Pinia Store 统一配置
 * 导出所有 store 供应用使用
 */
import { createPinia } from 'pinia'

// 创建 pinia 实例
const pinia = createPinia()

// 导出 pinia 实例
export default pinia

// 导出各个 store
export { useNamespaceStore } from './namespace'
export { useCacheStore } from './cache'
export { useAppStore } from './app'

