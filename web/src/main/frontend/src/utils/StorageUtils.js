/**
 * 存储工具 - 处理带命名空间前缀的localStorage操作
 */

let currentNamespace = localStorage.getItem('kg_current_namespace') || 'default'

/**
 * 设置当前命名空间
 */
export function setCurrentNamespace(namespace) {
  currentNamespace = namespace
  localStorage.setItem('kg_current_namespace', namespace)
}

/**
 * 获取当前命名空间
 */
export function getCurrentNamespace() {
  return currentNamespace
}

/**
 * 生成带命名空间前缀的存储键
 */
function getNamespacedKey(key) {
  return `${currentNamespace}:${key}`
}

/**
 * 保存值到localStorage
 */
export function setStorageValue(key, value) {
  try {
    const namespacedKey = getNamespacedKey(key)
    const jsonValue = JSON.stringify(value)
    localStorage.setItem(namespacedKey, jsonValue)
    console.debug(`存储值: ${namespacedKey}`)
  } catch (error) {
    console.error(`保存到localStorage失败: ${key}`, error)
  }
}

/**
 * 从localStorage获取值
 */
export function getStorageValue(key, defaultValue = null) {
  try {
    const namespacedKey = getNamespacedKey(key)
    const jsonValue = localStorage.getItem(namespacedKey)
    if (jsonValue === null) {
      return defaultValue
    }
    return JSON.parse(jsonValue)
  } catch (error) {
    console.error(`从localStorage读取失败: ${key}`, error)
    return defaultValue
  }
}

/**
 * 删除localStorage中的值
 */
export function removeStorageValue(key) {
  try {
    const namespacedKey = getNamespacedKey(key)
    localStorage.removeItem(namespacedKey)
    console.debug(`删除存储值: ${namespacedKey}`)
  } catch (error) {
    console.error(`删除localStorage失败: ${key}`, error)
  }
}

/**
 * 清除当前命名空间的所有缓存
 */
export function clearNamespaceStorage() {
  try {
    const prefix = `${currentNamespace}:`
    const keysToRemove = []
    for (let i = 0; i < localStorage.length; i++) {
      const key = localStorage.key(i)
      if (key && key.startsWith(prefix)) {
        keysToRemove.push(key)
      }
    }
    keysToRemove.forEach(key => localStorage.removeItem(key))
    console.debug(`清除命名空间[${currentNamespace}]的所有缓存`)
  } catch (error) {
    console.error(`清除命名空间缓存失败`, error)
  }
}

/**
 * 切换命名空间
 */
export function switchNamespace(namespace) {
  setCurrentNamespace(namespace)
  // 清除旧命名空间的缓存不是必需的，因为新命名空间会使用新的key
}

export default {
  setCurrentNamespace,
  getCurrentNamespace,
  setStorageValue,
  getStorageValue,
  removeStorageValue,
  clearNamespaceStorage,
  switchNamespace
}
