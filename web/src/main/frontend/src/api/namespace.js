/**
 * 命名空间API模块
 * 使用axios统一管理命名空间相关API请求
 */
import request from '../utils/request.js'

/**
 * 获取所有命名空间列表
 * @returns {Promise} 返回命名空间列表
 */
export async function getNamespaceList() {
  try {
    const data = await request.post('/knowledgegraph/namespace/list', {})
    return data || []
  } catch (error) {
    console.error('获取命名空间列表时发生错误:', error)
    throw error
  }
}

/**
 * 创建命名空间
 * @param {string} namespaceName - 命名空间名称
 * @param {string} description - 命名空间描述
 * @returns {Promise} 返回创建的命名空间
 */
export async function createNamespace(namespaceName, description) {
  try {
    return await request.post('/knowledgegraph/namespace/create', {
      namespaceName,
      description
    })
  } catch (error) {
    console.error('创建命名空间时发生错误:', error)
    throw error
  }
}

/**
 * 更新命名空间
 * @param {long} id - 命名空间ID
 * @param {string} namespaceName - 命名空间名称
 * @param {string} description - 命名空间描述
 * @returns {Promise} 返回更新的命名空间
 */
export async function updateNamespace(id, namespaceName, description) {
  try {
    return await request.post('/knowledgegraph/namespace/update', {
      id,
      namespaceName,
      description
    })
  } catch (error) {
    console.error('更新命名空间时发生错误:', error)
    throw error
  }
}

/**
 * 删除命名空间
 * @param {long} id - 命名空间ID
 * @returns {Promise} 返回删除结果
 */
export async function deleteNamespace(id) {
  try {
    return await request.post('/knowledgegraph/namespace/delete', { id })
  } catch (error) {
    console.error('删除命名空间时发生错误:', error)
    throw error
  }
}

/**
 * 验证命名空间删除前的检查
 * @param {long} id - 命名空间ID
 * @returns {Promise} 返回验证结果
 */
export async function validateNamespaceDeletion(id) {
  try {
    return await request.post('/knowledgegraph/namespace/validate-deletion', { id })
  } catch (error) {
    console.error('验证命名空间删除时发生错误:', error)
    throw error
  }
}

export default {
  getNamespaceList,
  createNamespace,
  updateNamespace,
  deleteNamespace,
  validateNamespaceDeletion
}
