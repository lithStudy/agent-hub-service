package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema;

import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param.*;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.*;

import java.util.List;
import java.util.Map;

/**
 * 知识图谱增强Facade接口
 *
 * @author System
 * @since 2025-09-27
 */
public interface KnowledgeGraphSchemaFacade {

    Result<List<GenerationResultVO>> batchGenerateInstances(BatchInstanceGenerationParam param);
    
    /**
     * 生成实例
     */
    Result<GenerationResultVO> generateInstances(InstanceGenerationParam param);
    
    /**
     * 生成关系
     */
    Result<GenerationResultVO> generateRelationships(RelationshipGenerationParam param);
    
    /**
     * 获取所有类定义
     */
    Result<List<ClassInfoVO>> getAllClasses(QueryClassesParam param);
    
    /**
     * 获取所有关系定义
     */
    Result<List<RelationshipInfoVO>> getAllRelationships(QueryRelationshipsParam param);
    
    /**
     * 清理历史数据和索引
     */
    Result<Map<String, Object>> cleanupData(CleanupParam param);
    
    /**
     * 获取数据库统计信息
     */
    Result<Map<String, Object>> getDatabaseStats();
    
    /**
     * 获取范围值类信息
     */
    Result<Map<String, String>> getRangeValueClasses();
    
    /**
     * 获取指定类的所有实例
     */
    Result<List<InstanceVO>> getInstancesByClass(QueryInstancesParam param);
    
    /**
     * 手动添加单个实例
     */
    Result<InstanceVO> manualAddInstance(ManualAddInstanceParam param);
    
    /**
     * 手动添加单个关系实例
     */
    Result<RelationshipInstanceVO> manualAddRelationshipInstance(ManualAddRelationshipInstanceParam param);
    
    /**
     * 获取指定关系的所有实例对
     */
    Result<List<RelationshipInstanceVO>> getRelationshipInstances(QueryRelationshipInstancesParam param);
    
    /**
     * 校验删除节点前的依赖关系
     */
    Result<DeletionValidationVO> validateNodeDeletion(ValidateNodeDeletionParam param);
    
    /**
     * 校验删除关系前的依赖关系
     */
    Result<DeletionValidationVO> validateRelationshipDeletion(ValidateRelationshipDeletionParam param);
    
    /**
     * 删除节点类
     */
    Result<DeletionResultVO> deleteNode(DeleteNodeParam param);
    
    /**
     * 删除关系类型
     */
    Result<DeletionResultVO> deleteRelationship(DeleteRelationshipParam param);
    
    /**
     * 保存或更新类定义
     */
    Result<ClassInfoVO> saveClassDefinition(SaveClassDefinitionParam param);
    
    /**
     * 保存或更新关系定义
     */
    Result<RelationshipInfoVO> saveRelationshipDefinition(SaveRelationshipDefinitionParam param);
    
    /**
     * 刷新Schema缓存
     */
    Result<Void> reloadSchema();
    
    /**
     * 删除实例
     */
    Result<DeletionResultVO> deleteInstance(DeleteInstanceParam param);
    
    /**
     * 删除关系实例
     */
    Result<DeletionResultVO> deleteRelationshipInstance(DeleteRelationshipInstanceParam param);
    
    /**
     * 更新关系实例属性
     */
    Result<RelationshipInstanceVO> updateRelationshipInstanceProperties(UpdateRelationshipInstancePropertiesParam param);
    

    /**
     * 向量相似度查询 - 测试接口
     * 输入文本，查询向量相似的节点
     */
    Result<List<SimilarNodeVO>> querySimilarNodes(VectorSimilarityQueryParam param);
    
    /**
     * 审核关系实例
     * 支持批量审核，审核通过后可自动导入到图谱
     */
    Result<Void> reviewRelationshipInstances(ReviewRelationshipInstanceParam param);
    
    /**
     * 更新生成记录的属性
     * 用于审核时修改属性
     */
    Result<Void> updateGenerationRecordProperties(UpdateGenerationRecordPropertiesParam param);
    
    /**
     * 单个关系实例AI审核
     * 使用AI模型对单个待审核的关系实例进行审核，返回审核建议
     */
    Result<BatchReviewSuggestionVO> singleReviewByAI(BatchReviewByAiParam param);
    
    /**
     * 审核节点实例
     * 支持批量审核，审核通过后可自动导入到图谱
     */
    Result<Void> reviewNodeInstances(ReviewNodeInstanceParam param);
    
    /**
     * 更新节点生成记录的属性
     * 用于审核时修改属性
     */
    Result<Void> updateNodeGenerationRecordProperties(UpdateNodeGenerationRecordPropertiesParam param);
    
    /**
     * 单个节点实例AI审核
     * 使用AI模型对单个待审核的节点实例进行审核，返回审核建议
     */
    Result<NodeBatchReviewSuggestionVO> singleNodeReviewByAI(NodeBatchReviewByAiParam param);
    
    /**
     * 更新节点实例属性
     */
    Result<InstanceVO> updateNodeInstanceProperties(UpdateNodeInstancePropertiesParam param);
    
    /**
     * 删除生成记录
     * 支持删除待审核、已拒绝或已通过的记录
     * 如果记录已审核通过（已导入图谱），可选择是否同时从图谱中删除
     */
    Result<DeletionResultVO> deleteGenerationRecord(DeleteGenerationRecordParam param);
    
    /**
     * 保存图谱布局
     * 将节点位置信息保存到数据库
     */
    Result<Void> saveGraphLayout(SaveGraphLayoutParam param);
    
    /**
     * 获取图谱布局
     * 从数据库获取保存的节点位置信息
     */
    Result<GraphLayoutVO> getGraphLayout(GetGraphLayoutParam param);
    
    // ============ 知识溯源相关接口 ============
    
    /**
     * 从文件中搜索知识溯源依据
     */
    Result<List<ProvenanceSearchResultVO>> searchProvenanceFromFile(SearchProvenanceFromFileParam param);
    
    /**
     * 联网搜索知识溯源依据
     */
    Result<List<ProvenanceSearchResultVO>> searchProvenanceFromWeb(SearchProvenanceFromWebParam param);
    
    /**
     * 保存知识溯源记录
     */
    Result<String> saveProvenance(SaveProvenanceParam param);
    
    /**
     * 查询实例的知识溯源记录
     */
    Result<List<ProvenanceRecordVO>> queryProvenance(QueryProvenanceParam param);
    
    /**
     * 删除知识溯源记录
     */
    Result<Boolean> deleteProvenance(DeleteProvenanceParam param);
    
    /**
     * 迁移关系权重
     * 将历史数据中的 medical_reliability * prevalence 计算为 weight
     */
    Result<MigrationResultVO> migrateRelationshipWeight(MigrateWeightParam param);
    
    /**
     * 批量知识溯源
     * 对关系实例列表进行批量联网搜索知识溯源，跳过已存在溯源的记录
     */
    Result<BatchProvenanceResultVO> batchProvenance(BatchProvenanceParam param);
    
}
