/**
 * API 接口模块
 * 使用axios统一管理所有业务API请求
 */
import request from '../utils/request.js'


/**
 * 获取指定类的所有实例
 * @param {string} className - 类名
 * @returns {Promise} 返回实例列表
 */
export async function getInstancesByClass(className) {
  try {
    const data = await request.post('/knowledgegraph/schema/instances/query', { className })
    return data || []
  } catch (error) {
    console.error('获取实例时发生错误:', error)
    return []
  }
}

/**
 * 获取指定关系的所有实例对
 * @param {string} startClass - 起始类名
 * @param {string} endClass - 目标类名
 * @param {string} relationshipType - 关系类型
 * @returns {Promise} 返回关系实例列表
 */
export async function getRelationshipInstances(startClass, endClass, relationshipType) {
  try {
    const data = await request.post('/knowledgegraph/schema/relationships/instances/query', {
      startClass,
      endClass,
      relationshipType
    })
    return data || []
  } catch (error) {
    console.error('获取关系实例时发生错误:', error)
    return []
  }
}

/**
 * 批量生成实例
 * @param {Array<string>} classNames - 类名列表
 * @param {number} targetCount - 目标生成数量
 * @param {boolean} incremental - 是否增量生成，默认true
 * @param {boolean} autoImport - 是否自动导入，默认false
 * @param {string} dataSourceId - 数据来源ID（可选）
 * @returns {Promise} 返回生成结果
 */
export async function batchGenerateInstances(classNames, targetCount, incremental = true, autoImport = false, dataSourceId = null) {
  try {
    const requestBody = {
      classNames,
      targetCount,
      incremental,
      autoImport
    }
    if (dataSourceId) {
      requestBody.dataSourceId = dataSourceId
    }
    const data = await request.post('/knowledgegraph/schema/instances/batchgenerate', requestBody)
    return data || []
  } catch (error) {
    console.error('生成实例时发生错误:', error)
    throw error
  }
}

/**
 * 生成关系
 * @param {string} startClass - 起始类名
 * @param {string} endClass - 目标类名
 * @param {boolean} incremental - 是否增量生成，默认true
 * @param {boolean} autoImport - 是否自动导入，默认false
 * @param {number} maxObjectsPerSubject - 每个主体最多关联的客体数量，默认100
 * @param {Array<string>} subjectInstances - 指定要处理的主体实例列表（可选）
 * @param {string} relationshipType - 关系类型（可选，如果不提供则为所有关系类型生成）
 * @param {string} dataSourceId - 数据来源ID（可选）
 * @returns {Promise} 返回生成结果
 */
export async function generateRelationships(startClass, endClass, incremental = true, autoImport = false, maxObjectsPerSubject = 100, subjectInstances = null, relationshipType = null, dataSourceId = null) {
  try {
    const requestBody = {
      startClass,
      endClass,
      incremental,
      autoImport,
      maxObjectsPerSubject
    }
    
    if (subjectInstances && subjectInstances.length > 0) {
      requestBody.subjectInstances = subjectInstances
    }
    
    if (relationshipType && relationshipType.trim()) {
      requestBody.relationshipType = relationshipType
    }
    
    if (dataSourceId) {
      requestBody.dataSourceId = dataSourceId
    }
    
    return await request.post('/knowledgegraph/schema/relationships/generate', requestBody)
  } catch (error) {
    console.error('生成关系时发生错误:', error)
    throw error
  }
}

/**
 * 校验删除节点前的依赖关系
 * @param {string} className - 类名
 * @returns {Promise} 返回校验结果
 */
export async function validateNodeDeletion(className) {
  try {
    return await request.post('/knowledgegraph/schema/nodes/validate-deletion', { className })
  } catch (error) {
    console.error('校验删除节点时发生错误:', error)
    throw error
  }
}

/**
 * 校验删除关系前的依赖关系
 * @param {string} startClass - 起始类名
 * @param {string} endClass - 目标类名
 * @param {string} relationshipType - 关系类型
 * @returns {Promise} 返回校验结果
 */
export async function validateRelationshipDeletion(startClass, endClass, relationshipType) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/validate-deletion', {
      startClass,
      endClass,
      relationshipType
    })
  } catch (error) {
    console.error('校验删除关系时发生错误:', error)
    throw error
  }
}

/**
 * 删除节点类
 * @param {Object} param - 删除参数
 * @param {string} param.className - 类名
 * @param {boolean} param.cascadeDelete - 是否级联删除，默认false
 * @returns {Promise} 返回删除结果
 */
export async function deleteNode(param) {
  try {
    return await request.post('/knowledgegraph/schema/nodes/delete', {
      className: param.className,
      cascadeDelete: param.cascadeDelete !== undefined ? param.cascadeDelete : false
    })
  } catch (error) {
    console.error('删除节点时发生错误:', error)
    throw error
  }
}

/**
 * 删除关系类型
 * @param {Object} param - 删除参数
 * @param {string} param.startClass - 起始类名
 * @param {string} param.endClass - 目标类名
 * @param {string} param.relationshipType - 关系类型
 * @param {boolean} param.cascadeDelete - 是否级联删除，默认false
 * @returns {Promise} 返回删除结果
 */
export async function deleteRelationship(param) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/delete', {
      startClass: param.startClass,
      endClass: param.endClass,
      relationshipType: param.relationshipType,
      cascadeDelete: param.cascadeDelete !== undefined ? param.cascadeDelete : false
    })
  } catch (error) {
    console.error('删除关系时发生错误:', error)
    throw error
  }
}

/**
 * 获取所有类定义
 * @returns {Promise} 返回类定义列表
 */
export async function getAllClasses() {
  try {
    const data = await request.post('/knowledgegraph/schema/schema/classes/query', {})
    return data || []
  } catch (error) {
    console.error('获取类定义时发生错误:', error)
    return []
  }
}

/**
 * 获取所有关系定义
 * @returns {Promise} 返回关系定义列表
 */
export async function getAllRelationships() {
  try {
    const data = await request.post('/knowledgegraph/schema/schema/relationships/query', {})
    return data || []
  } catch (error) {
    console.error('获取关系定义时发生错误:', error)
    return []
  }
}

/**
 * 保存或更新类定义
 * @param {Object} classData - 类定义数据
 * @returns {Promise} 返回保存结果
 */
export async function saveClassDefinition(classData) {
  try {
    return await request.post('/knowledgegraph/schema/schema/classes/save', classData)
  } catch (error) {
    console.error('保存类定义时发生错误:', error)
    throw error
  }
}

/**
 * 保存或更新关系定义
 * @param {Object} relationshipData - 关系定义数据
 * @returns {Promise} 返回保存结果
 */
export async function saveRelationshipDefinition(relationshipData) {
  try {
    return await request.post('/knowledgegraph/schema/schema/relationships/save', relationshipData)
  } catch (error) {
    console.error('保存关系定义时发生错误:', error)
    throw error
  }
}

/**
 * 刷新Schema缓存
 * @returns {Promise} 返回刷新结果
 */
export async function reloadSchemaCache() {
  try {
    await request.post('/knowledgegraph/schema/schema/reload')
    return true
  } catch (error) {
    console.error('刷新Schema缓存时发生错误:', error)
    throw error
  }
}

/**
 * 手动添加单个实例
 * @param {string} className - 类名
 * @param {string} name - 实例名称（必填）
 * @param {Object} properties - 实例属性（可选）
 * @param {boolean} autoImport - 是否自动导入到Neo4j，默认true
 * @param {string} dataSourceId - 数据来源ID（可选）
 * @returns {Promise} 返回添加结果
 */
export async function manualAddInstance(className, name, properties = null, autoImport = true, dataSourceId = null) {
  try {
    return await request.post('/knowledgegraph/schema/instances/manual-add', {
      className,
      name,
      properties,
      autoImport,
      dataSourceId
    })
  } catch (error) {
    console.error('手动添加实例时发生错误:', error)
    throw error
  }
}

/**
 * 手动添加关系实例
 * @param {string} startClass - 起始类名
 * @param {string} endClass - 结束类名
 * @param {string} relationshipType - 关系类型
 * @param {string} startInstanceName - 起始实例名称
 * @param {string} endInstanceName - 结束实例名称
 * @param {Object} properties - 关系属性（可选）
 * @param {boolean} autoImport - 是否自动导入
 * @param {string} dataSourceId - 数据来源ID（可选）
 * @returns {Promise} 返回添加结果
 */
export async function manualAddRelationshipInstance(
  startClass, 
  endClass, 
  relationshipType, 
  startInstanceName, 
  endInstanceName, 
  properties = null, 
  autoImport = true,
  dataSourceId = null
) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/instances/manual-add', {
      startClass,
      endClass,
      relationshipType,
      startInstanceName,
      endInstanceName,
      properties,
      autoImport,
      dataSourceId
    })
  } catch (error) {
    console.error('手动添加关系实例时发生错误:', error)
    throw error
  }
}

/**
 * 删除实例
 * @param {string} className - 类名
 * @param {string} instanceName - 实例名称
 * @param {boolean} cascadeDelete - 是否级联删除，默认true
 * @returns {Promise} 返回删除结果
 */
export async function deleteInstance(className, instanceName, cascadeDelete = true) {
  try {
    return await request.post('/knowledgegraph/schema/instances/delete', {
      className,
      instanceName,
      cascadeDelete
    })
  } catch (error) {
    console.error('删除实例时发生错误:', error)
    throw error
  }
}

/**
 * 删除关系实例
 * @param {string} startClass - 起始类名
 * @param {string} endClass - 目标类名
 * @param {string} relationshipType - 关系类型
 * @param {string} startInstanceName - 起始实例名称
 * @param {string} endInstanceName - 目标实例名称
 * @returns {Promise} 返回删除结果
 */
export async function deleteRelationshipInstance(startClass, endClass, relationshipType, startInstanceName, endInstanceName) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/instances/delete', {
      startClass,
      endClass,
      relationshipType,
      startInstanceName,
      endInstanceName
    })
  } catch (error) {
    console.error('删除关系实例时发生错误:', error)
    throw error
  }
}

/**
 * 向量相似度查询
 * @param {Object} params - 查询参数
 * @param {string} params.queryText - 查询文本
 * @param {string} params.className - 类名（可选）
 * @param {number} params.topK - 返回的最大结果数量（可选，默认10）
 * @param {number} params.threshold - 相似度阈值（可选，默认0.8）
 * @returns {Promise} 返回相似节点列表
 */
export async function querySimilarNodes(params) {
  try {
    const data = await request.post('/knowledgegraph/schema/vector/query-similar', params)
    return data || []
  } catch (error) {
    console.error('向量相似度查询时发生错误:', error)
    throw error
  }
}

/**
 * 更新关系实例属性
 * @param {string} startClass - 起始类名
 * @param {string} endClass - 目标类名
 * @param {string} relationshipType - 关系类型
 * @param {string} startInstanceName - 起始实例名称
 * @param {string} endInstanceName - 目标实例名称
 * @param {Object} properties - 新的关系属性
 * @returns {Promise} 返回更新结果
 */
export async function updateRelationshipInstanceProperties(startClass, endClass, relationshipType, startInstanceName, endInstanceName, properties) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/instances/update-properties', {
      startClass,
      endClass,
      relationshipType,
      startInstanceName,
      endInstanceName,
      properties
    })
  } catch (error) {
    console.error('更新关系实例属性时发生错误:', error)
    throw error
  }
}

/**
 * 查询知识图谱
 * @param {Object|string} params - 查询参数对象或查询文本字符串
 * @param {string} params.queryText - 自然语言查询文本
 * @param {number} params.maxPathLength - 最大路径长度（可选，默认5）
 * @param {number} params.maxPaths - 最大返回路径数（可选，默认20）
 * @param {number} params.credibilityWeight - 可信度权重（可选，默认0.7）
 * @param {number} params.popularityWeight - 常见度权重（可选，默认0.3）
 * @param {Array<string>} params.endNodeTypes - 终点节点类型数组（可选）
 * @returns {Promise} 返回查询结果，包含提取的实体和路径信息
 */
export async function queryKnowledgeGraph(params) {
  try {
    // 兼容旧的字符串参数调用方式
    const requestBody = typeof params === 'string' 
      ? { queryText: params }
      : params
    
    const data = await request.post('/knowledgegraph/query/paths', requestBody)
    return data || {
      entities: [],
      paths: [],
      pathCount: 0,
      nodeCount: 0,
      relationshipCount: 0
    }
  } catch (error) {
    console.error('查询知识图谱时发生错误:', error)
    throw error
  }
}

/**
 * 执行Cypher查询
 * @param {Object} params - 查询参数
 * @param {string} params.cypher - Cypher查询语句
 * @param {Object} params.parameters - 查询参数（可选）
 * @returns {Promise} 返回查询结果，包含原始数据和图谱信息
 */
export async function executeCypherQuery(params) {
  try {
    const data = await request.post('/knowledgegraph/data/cypher/query', params)
    return data || {
      records: [],
      nodes: [],
      edges: [],
      recordCount: 0,
      nodeCount: 0,
      edgeCount: 0
    }
  } catch (error) {
    console.error('执行Cypher查询时发生错误:', error)
    throw error
  }
}

/**
 * 生成方案
 * @param {Object} params - 生成参数
 * @param {string} params.prompt - 生成提示词
 * @param {Object} params.placeholderVars - 占位符变量
 * @returns {Promise<number>} 返回生成记录ID
 */
export async function generateSolution(params) {
  try {
    return await request.post('/knowledgegraph/solution/generate', params)
  } catch (error) {
    console.error('生成方案时发生错误:', error)
    throw error
  }
}

/**
 * 评估方案
 * @param {Object} params - 评估参数
 * @param {number} params.generationRecordId - 生成记录ID
 * @param {string} params.evaluationPrompt - 评估提示词
 * @param {Object} params.placeholderVars - 占位符变量
 * @returns {Promise<number>} 返回评估记录ID
 */
export async function evaluateSolution(params) {
  try {
    return await request.post('/knowledgegraph/solution/evaluate', params)
  } catch (error) {
    console.error('评估方案时发生错误:', error)
    throw error
  }
}

/**
 * 查询生成记录
 * @param {number} recordId - 记录ID
 * @returns {Promise<Object>} 返回生成记录
 */
export async function getGenerationRecord(recordId) {
  try {
    return await request.post('/knowledgegraph/solution/generation/query', recordId)
  } catch (error) {
    console.error('查询生成记录时发生错误:', error)
    throw error
  }
}

/**
 * 查询评估记录
 * @param {number} recordId - 记录ID
 * @returns {Promise<Object>} 返回评估记录
 */
export async function getEvaluationRecord(recordId) {
  try {
    return await request.post('/knowledgegraph/solution/evaluation/query', recordId)
  } catch (error) {
    console.error('查询评估记录时发生错误:', error)
    throw error
  }
}

/**
 * 查询生成记录的所有评估记录
 * @param {number} generationRecordId - 生成记录ID
 * @returns {Promise<Array>} 返回评估记录列表
 */
export async function getEvaluationsByGenerationId(generationRecordId) {
  try {
    const data = await request.post('/knowledgegraph/solution/evaluations/query', generationRecordId)
    return data || []
  } catch (error) {
    console.error('查询评估记录时发生错误:', error)
    throw error
  }
}

/**
 * 查询所有生成记录
 * @returns {Promise<Array>} 返回生成记录列表
 */
export async function getAllGenerationRecords() {
  try {
    const data = await request.post('/knowledgegraph/solution/generations/query-all')
    return data || []
  } catch (error) {
    console.error('查询生成记录时发生错误:', error)
    throw error
  }
}

/**
 * 批量生成和评估方案
 * @param {Object} params - 批量参数
 * @param {string} params.prompt - 生成提示词
 * @param {Object} params.placeholderVars - 占位符变量
 * @param {string} params.evaluationPrompt - 评估提示词
 * @param {Object} params.evaluationPlaceholderVars - 评估占位符变量
 * @param {number} params.rounds - 轮次
 * @param {string} params.batchIdentifier - 批量标识（可选）
 * @returns {Promise<string>} 返回提示信息
 */
export async function batchGenerateAndEvaluate(params) {
  try {
    return await request.post('/knowledgegraph/solution/batch-generate-and-evaluate', params)
  } catch (error) {
    console.error('批量生成和评估时发生错误:', error)
    throw error
  }
}

/**
 * 获取所有数据来源
 * @returns {Promise} 返回数据来源列表
 */
export async function getAllDataSources() {
  try {
    const data = await request.post('/knowledgegraph/datasource/query', {})
    return data || []
  } catch (error) {
    console.error('获取数据来源列表时发生错误:', error)
    return []
  }
}

/**
 * 创建数据来源
 * @param {Object} dataSource - 数据来源对象
 * @param {string} dataSource.sourceName - 数据来源名称
 * @param {string} dataSource.sourceType - 数据来源类型（可选）
 * @param {string} dataSource.overview - 概览（可选）
 * @param {string} dataSource.content - 内容（可选）
 * @param {string} dataSource.url - 链接（可选）
 * @returns {Promise} 返回创建结果
 */
export async function createDataSource(dataSource) {
  try {
    return await request.post('/knowledgegraph/datasource/create', dataSource)
  } catch (error) {
    console.error('创建数据来源时发生错误:', error)
    throw error
  }
}

/**
 * 更新数据来源
 * @param {Object} dataSource - 数据来源对象
 * @param {string} dataSource.id - 数据来源ID（必填）
 * @param {string} dataSource.sourceName - 数据来源名称
 * @param {string} dataSource.sourceType - 数据来源类型（可选）
 * @param {string} dataSource.overview - 概览（可选）
 * @param {string} dataSource.content - 内容（可选）
 * @param {string} dataSource.url - 链接（可选）
 * @returns {Promise} 返回更新结果
 */
export async function updateDataSource(dataSource) {
  try {
    return await request.post('/knowledgegraph/datasource/update', dataSource)
  } catch (error) {
    console.error('更新数据来源时发生错误:', error)
    throw error
  }
}

/**
 * 删除数据来源
 * @param {string} id - 数据来源ID
 * @returns {Promise} 返回删除结果
 */
export async function deleteDataSource(id) {
  try {
    return await request.post('/knowledgegraph/datasource/delete', { id })
  } catch (error) {
    console.error('删除数据来源时发生错误:', error)
    throw error
  }
}

/**
 * 根据ID获取数据来源详情
 * @param {string} id - 数据来源ID
 * @returns {Promise} 返回数据来源详情
 */
export async function getDataSourceById(id) {
  try {
    const result = await request.post('/knowledgegraph/datasource/getById', { id })
    return result || null
  } catch (error) {
    console.error('获取数据来源详情时发生错误:', error)
    return null
  }
}

/**
 * 审核关系实例
 * @param {Object} params - 审核参数
 * @param {Array<string>} params.recordIds - 记录ID列表
 * @param {number} params.reviewStatus - 审核状态：1-通过，2-拒绝
 * @param {string} params.reviewComment - 审核意见（可选）
 * @param {string} params.reviewer - 审核人（可选）
 * @param {boolean} params.autoImport - 审核通过后是否自动导入，默认true
 * @returns {Promise} 返回审核结果
 */
export async function reviewRelationshipInstances(params) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/instances/review', params)
  } catch (error) {
    console.error('审核关系实例时发生错误:', error)
    throw error
  }
}

/**
 * 更新生成记录的属性
 * @param {Object} params - 参数
 * @param {string} params.recordId - 记录ID
 * @param {Object} params.properties - 新的属性
 * @returns {Promise} 返回更新结果
 */
export async function updateGenerationRecordProperties(params) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/instances/update-generation-properties', params)
  } catch (error) {
    console.error('更新生成记录属性时发生错误:', error)
    throw error
  }
}

/**
 * 单个关系实例AI审核
 * @param {Object} params - 审核参数
 * @param {string} params.recordId - 记录ID
 * @param {string} params.startClass - 起始类名
 * @param {string} params.endClass - 目标类名
 * @param {string} params.relationshipType - 关系类型
 * @param {string} params.additionalPrompt - 额外的审核提示词（可选）
 * @returns {Promise} 返回单个审核建议
 */
export async function singleReviewByAI(params) {
  try {
    return await request.post('/knowledgegraph/schema/relationships/instances/single-review-by-ai', params)
  } catch (error) {
    console.error('单个AI审核时发生错误:', error)
    throw error
  }
}

/**
 * 审核节点实例
 * @param {Object} params - 审核参数
 * @param {Array<string>} params.recordIds - 记录ID列表
 * @param {number} params.reviewStatus - 审核状态：1-通过，2-拒绝
 * @param {string} params.reviewComment - 审核意见（可选）
 * @param {string} params.reviewer - 审核人（可选）
 * @param {boolean} params.autoImport - 审核通过后是否自动导入，默认true
 * @returns {Promise} 返回审核结果
 */
export async function reviewNodeInstances(params) {
  try {
    return await request.post('/knowledgegraph/schema/instances/review', params)
  } catch (error) {
    console.error('审核节点实例时发生错误:', error)
    throw error
  }
}

/**
 * 更新节点生成记录的属性
 * @param {Object} params - 参数
 * @param {string} params.recordId - 记录ID
 * @param {Object} params.properties - 新的属性
 * @returns {Promise} 返回更新结果
 */
export async function updateNodeGenerationRecordProperties(params) {
  try {
    return await request.post('/knowledgegraph/schema/instances/update-generation-properties', params)
  } catch (error) {
    console.error('更新节点生成记录属性时发生错误:', error)
    throw error
  }
}

/**
 * 单个节点实例AI审核
 * @param {Object} params - 审核参数
 * @param {string} params.recordId - 记录ID
 * @param {string} params.className - 类名
 * @param {string} params.additionalPrompt - 额外的审核提示词（可选）
 * @returns {Promise} 返回单个审核建议
 */
export async function singleNodeReviewByAI(params) {
  try {
    return await request.post('/knowledgegraph/schema/instances/single-review-by-ai', params)
  } catch (error) {
    console.error('单个节点实例AI审核时发生错误:', error)
    throw error
  }
}

/**
 * 更新节点实例属性
 * @param {string} className - 类名
 * @param {string} instanceName - 实例名称
 * @param {Object} properties - 新的属性
 * @returns {Promise} 返回更新结果
 */
export async function updateNodeInstanceProperties(className, instanceName, properties) {
  try {
    return await request.post('/knowledgegraph/schema/instances/update-properties', {
      className,
      instanceName,
      properties
    })
  } catch (error) {
    console.error('更新节点实例属性时发生错误:', error)
    throw error
  }
}

/**
 * 删除生成记录
 * 支持删除待审核、已拒绝或已通过的生成记录
 * 如果记录已审核通过（已导入图谱），可选择是否同时从图谱中删除
 * @param {Object} params - 删除参数
 * @param {string} params.recordId - 记录ID
 * @param {string} params.recordType - 记录类型：node-节点实例，relationship-关系实例
 * @param {boolean} params.deleteFromGraph - 是否同时删除已导入图谱的数据，默认true
 * @returns {Promise} 返回删除结果
 */
export async function deleteGenerationRecord(params) {
  try {
    return await request.post('/knowledgegraph/schema/generation-records/delete', params)
  } catch (error) {
    console.error('删除生成记录时发生错误:', error)
    throw error
  }
}

/**
 * 保存图谱布局
 * 将节点位置信息保存到数据库
 * @param {Object} params - 保存参数
 * @param {string} params.namespaceName - 命名空间名称
 * @param {Object} params.positions - 节点位置数据，格式: {节点标签: {x, y}, ...}
 * @returns {Promise} 返回保存结果
 */
export async function saveGraphLayout(params) {
  try {
    return await request.post('/knowledgegraph/schema/layout/save', params)
  } catch (error) {
    console.error('保存图谱布局时发生错误:', error)
    throw error
  }
}

/**
 * 获取图谱布局
 * 从数据库获取保存的节点位置信息
 * @param {Object} params - 查询参数
 * @param {string} params.namespaceName - 命名空间名称
 * @returns {Promise} 返回布局数据
 */
export async function getGraphLayout(params) {
  try {
    const data = await request.post('/knowledgegraph/schema/layout/get', params)
    return data || { positions: {} }
  } catch (error) {
    console.error('获取图谱布局时发生错误:', error)
    return { positions: {} }
  }
}

// ============ 知识溯源相关API ============

/**
 * 从文件中搜索知识溯源依据
 * @param {Object} params - 搜索参数
 * @param {string} params.instanceType - 实例类型：node-节点实例，relationship-关系实例
 * @param {string} params.instanceDesc - 实例描述（用于搜索依据）
 * @param {string} params.fileContent - 文件内容
 * @param {string} params.fileName - 文件名
 * @returns {Promise} 返回搜索结果列表
 */
export async function searchProvenanceFromFile(params) {
  try {
    const data = await request.post('/knowledgegraph/schema/provenance/search-from-file', params)
    return data || []
  } catch (error) {
    console.error('从文件搜索依据时发生错误:', error)
    throw error
  }
}

/**
 * 联网搜索知识溯源依据
 * @param {Object} params - 搜索参数
 * @param {string} params.instanceType - 实例类型：node-节点实例，relationship-关系实例
 * @param {string} params.instanceDesc - 实例描述（用于搜索依据）
 * @returns {Promise} 返回搜索结果列表
 */
export async function searchProvenanceFromWeb(params) {
  try {
    const data = await request.post('/knowledgegraph/schema/provenance/search-from-web', params)
    return data || []
  } catch (error) {
    console.error('联网搜索依据时发生错误:', error)
    throw error
  }
}

/**
 * 保存知识溯源记录
 * @param {Object} params - 保存参数
 * @param {string} params.instanceType - 实例类型：node-节点实例，relationship-关系实例
 * @param {string} params.className - 类名（节点实例必填）
 * @param {string} params.instanceName - 实例名称（节点实例必填）
 * @param {string} params.startClass - 起始类名（关系实例必填）
 * @param {string} params.endClass - 目标类名（关系实例必填）
 * @param {string} params.relationshipType - 关系类型（关系实例必填）
 * @param {string} params.startInstance - 起始实例名称（关系实例必填）
 * @param {string} params.endInstance - 目标实例名称（关系实例必填）
 * @param {string} params.content - 依据原文内容
 * @param {string} params.summary - 依据摘要
 * @param {string} params.searchType - 搜索类型：file_upload-文件上传，web_search-联网搜索
 * @param {number} params.relevanceScore - 相关度评分（1-10）
 * @param {string} params.sourceName - 来源名称
 * @param {string} params.sourceUrl - 来源URL
 * @returns {Promise} 返回映射ID
 */
export async function saveProvenance(params) {
  try {
    return await request.post('/knowledgegraph/schema/provenance/save', params)
  } catch (error) {
    console.error('保存溯源记录时发生错误:', error)
    throw error
  }
}

/**
 * 查询实例的知识溯源记录
 * @param {Object} params - 查询参数
 * @param {string} params.instanceType - 实例类型：node-节点实例，relationship-关系实例
 * @param {string} params.className - 类名（节点实例必填）
 * @param {string} params.instanceName - 实例名称（节点实例必填）
 * @param {string} params.startClass - 起始类名（关系实例必填）
 * @param {string} params.endClass - 目标类名（关系实例必填）
 * @param {string} params.relationshipType - 关系类型（关系实例必填）
 * @param {string} params.startInstance - 起始实例名称（关系实例必填）
 * @param {string} params.endInstance - 目标实例名称（关系实例必填）
 * @returns {Promise} 返回溯源记录列表
 */
export async function queryProvenance(params) {
  try {
    const data = await request.post('/knowledgegraph/schema/provenance/query', params)
    return data || []
  } catch (error) {
    console.error('查询溯源记录时发生错误:', error)
    return []
  }
}

/**
 * 删除知识溯源记录
 * @param {string} mappingId - 溯源记录映射ID
 * @returns {Promise} 返回删除结果
 */
export async function deleteProvenance(mappingId) {
  try {
    return await request.post('/knowledgegraph/schema/provenance/delete', { mappingId })
  } catch (error) {
    console.error('删除溯源记录时发生错误:', error)
    throw error
  }
}

/**
 * 批量知识溯源
 * 对关系实例列表进行批量联网搜索知识溯源，跳过已存在溯源的记录
 * @param {Object} params - 批量溯源参数
 * @param {string} params.startClass - 起始类名
 * @param {string} params.endClass - 目标类名
 * @param {string} params.relationshipType - 关系类型
 * @param {Array} params.instances - 需要溯源的实例列表（可选，不传则对所有实例溯源）
 * @param {boolean} params.skipExisting - 是否跳过已有溯源的记录，默认true
 * @returns {Promise} 返回批量溯源结果
 */
export async function batchProvenance(params) {
  try {
    return await request.post('/knowledgegraph/schema/provenance/batch', params)
  } catch (error) {
    console.error('批量溯源时发生错误:', error)
    throw error
  }
}

