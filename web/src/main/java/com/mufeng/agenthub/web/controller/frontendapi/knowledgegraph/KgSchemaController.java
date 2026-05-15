package com.mufeng.agenthub.web.controller.frontendapi.knowledgegraph;

import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.KnowledgeGraphSchemaFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param.*;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识图谱增强控制器
 *
 * @author System
 * @since 2025-09-27
 */
@Slf4j
@RestController
@RequestMapping("/frontendapi/knowledgegraph/schema")
@Tag(name = "知识图谱增强", description = "医学健康管理知识图谱自动增强接口")
public class KgSchemaController {
    
    @Resource
    private KnowledgeGraphSchemaFacade knowledgeGraphSchemaFacade;

    /**
     * 生成实例（批量）
     */
    @PostMapping("/instances/batchgenerate")
    @Operation(summary = "生成实例", description = "根据Schema定义生成指定类的实例")
    public Result<List<GenerationResultVO>> batchGenerateInstances(@Validated @RequestBody BatchInstanceGenerationParam param) {
        return knowledgeGraphSchemaFacade.batchGenerateInstances(param);
    }

    /**
     * 生成关系（支持批量模式和指定主体列表）
     * 
     * 新增批量生成功能，解决以下问题：
     * 1. 超过20个实例后，后续实例会被省略，无法建立关系
     * 2. 实例数量过多时，上下文可能超过模型限制
     * 
     * 批量模式将关系构建拆解为：一个主体与多个客体尝试构建关系，循环执行
     * - batchSize: 控制每批处理的主体实例数量（默认5）
     * - maxObjectsPerSubject: 控制每个主体最多关联的客体数量（默认10）
     * - subjectInstances: 可选，指定要处理的主体实例列表。如果不提供则处理所有主体
     * 
     * 使用场景：
     * 1. 处理所有主体：不传subjectInstances参数
     * 2. 处理特定主体：传入subjectInstances列表，例如只为某几个疾病生成关系
     */
    @PostMapping("/relationships/generate")
    @Operation(summary = "生成关系（批量模式）", 
               description = "根据Schema定义批量生成两个类之间的关系。" +
                           "支持指定主体实例列表，可以选择为特定的主体生成关系。" +
                           "通过将大批量关系生成拆解为多个小批次，避免上下文过长的问题。" +
                           "每个主体实例会与多个合适的客体实例建立关系，循环处理指定或所有主体。")
    public Result<GenerationResultVO> generateRelationships(@Validated @RequestBody RelationshipGenerationParam param) {
        return knowledgeGraphSchemaFacade.generateRelationships(param);
    }
    

    /**
     * 获取所有类定义
     */
    @PostMapping("/schema/classes/query")
    @Operation(summary = "获取所有类定义", description = "获取Schema中定义的所有类信息")
    public Result<List<ClassInfoVO>> getAllClasses(@RequestBody(required = false) QueryClassesParam param) {
        return knowledgeGraphSchemaFacade.getAllClasses(param);
    }
    
    /**
     * 获取所有关系定义
     */
    @PostMapping("/schema/relationships/query")
    @Operation(summary = "获取所有关系定义", description = "获取Schema中定义的所有关系信息")
    public Result<List<RelationshipInfoVO>> getAllRelationships(@RequestBody(required = false) QueryRelationshipsParam param) {
        return knowledgeGraphSchemaFacade.getAllRelationships(param);
    }
    
    /**
     * 保存或更新类定义
     */
    @PostMapping("/schema/classes/save")
    @Operation(summary = "保存或更新类定义", description = "保存或更新类定义到数据库，并刷新缓存")
    public Result<ClassInfoVO> saveClassDefinition(@Validated @RequestBody SaveClassDefinitionParam param) {
        return knowledgeGraphSchemaFacade.saveClassDefinition(param);
    }
    
    /**
     * 保存或更新关系定义
     */
    @PostMapping("/schema/relationships/save")
    @Operation(summary = "保存或更新关系定义", description = "保存或更新关系定义到数据库，并刷新缓存")
    public Result<RelationshipInfoVO> saveRelationshipDefinition(@Validated @RequestBody SaveRelationshipDefinitionParam param) {
        return knowledgeGraphSchemaFacade.saveRelationshipDefinition(param);
    }
    
    /**
     * 刷新Schema缓存
     */
    @PostMapping("/schema/reload")
    @Operation(summary = "刷新Schema缓存", description = "手动刷新Schema缓存")
    public Result<Void> reloadSchema() {
        return knowledgeGraphSchemaFacade.reloadSchema();
    }
    
    /**
     * 清理历史数据和索引
     */
    @PostMapping("/cleanup")
    @Operation(summary = "清理历史数据", description = "清理Neo4j中的历史数据、向量索引等，解决向量维度不匹配问题")
    public Result<Map<String, Object>> cleanupData(@Validated @RequestBody CleanupParam param) {
        return knowledgeGraphSchemaFacade.cleanupData(param);
    }
    
    /**
     * 获取数据库统计信息
     */
    @PostMapping("/stats/query")
    @Operation(summary = "获取数据库统计信息", description = "获取Neo4j数据库的统计信息，包括节点数量、关系数量、向量索引等")
    public Result<Map<String, Object>> getDatabaseStats(@RequestBody(required = false) Object param) {
        return knowledgeGraphSchemaFacade.getDatabaseStats();
    }
    
    /**
     * 获取范围值类信息
     */
    @PostMapping("/schema/range-value-classes/query")
    @Operation(summary = "获取范围值类信息", description = "获取Schema中标记为范围值类的所有类信息（scope=true）")
    public Result<Map<String, String>> getRangeValueClasses(@RequestBody(required = false) Object param) {
        return knowledgeGraphSchemaFacade.getRangeValueClasses();
    }
    
    /**
     * 获取指定类的所有实例
     */
    @PostMapping("/instances/query")
    @Operation(summary = "获取类的实例列表", description = "获取指定类的所有实例")
    public Result<List<InstanceVO>> getInstancesByClass(@Validated @RequestBody QueryInstancesParam param) {
        return knowledgeGraphSchemaFacade.getInstancesByClass(param);
    }
    
    /**
     * 手动添加单个实例
     */
    @PostMapping("/instances/manual-add")
    @Operation(summary = "手动添加实例", description = "手动添加单个实例，必须提供name，其他属性不填时通过模型生成")
    public Result<InstanceVO> manualAddInstance(@Validated @RequestBody ManualAddInstanceParam param) {
        return knowledgeGraphSchemaFacade.manualAddInstance(param);
    }
    
    /**
     * 手动添加单个关系实例
     */
    @PostMapping("/relationships/instances/manual-add")
    @Operation(summary = "手动添加关系实例", description = "手动添加单个关系实例，必须提供起始实例和结束实例，关系属性不填时通过模型生成")
    public Result<RelationshipInstanceVO> manualAddRelationshipInstance(@Validated @RequestBody ManualAddRelationshipInstanceParam param) {
        return knowledgeGraphSchemaFacade.manualAddRelationshipInstance(param);
    }
    
    /**
     * 获取指定关系的所有实例对
     */
    @PostMapping("/relationships/instances/query")
    @Operation(summary = "获取关系实例对列表", description = "获取指定起始类、目标类和关系类型的所有关系实例对")
    public Result<List<RelationshipInstanceVO>> getRelationshipInstances(@Validated @RequestBody QueryRelationshipInstancesParam param) {
        return knowledgeGraphSchemaFacade.getRelationshipInstances(param);
    }
    
    /**
     * 校验删除节点前的依赖关系
     */
    @PostMapping("/nodes/validate-deletion")
    @Operation(summary = "校验删除节点", description = "校验删除节点前检查是否存在实例和关系，提供安全删除建议")
    public Result<DeletionValidationVO> validateNodeDeletion(@Validated @RequestBody ValidateNodeDeletionParam param) {
        return knowledgeGraphSchemaFacade.validateNodeDeletion(param);
    }
    
    /**
     * 校验删除关系前的依赖关系
     */
    @PostMapping("/relationships/validate-deletion")
    @Operation(summary = "校验删除关系", description = "校验删除关系前检查是否存在实例连接，提供安全删除建议")
    public Result<DeletionValidationVO> validateRelationshipDeletion(@Validated @RequestBody ValidateRelationshipDeletionParam param) {
        return knowledgeGraphSchemaFacade.validateRelationshipDeletion(param);
    }
    
    /**
     * 删除节点类
     */
    @PostMapping("/nodes/delete")
    @Operation(summary = "删除节点类", description = "删除指定的节点类，支持级联删除相关实例和关系")
    public Result<DeletionResultVO> deleteNode(@Validated @RequestBody DeleteNodeParam param) {
        return knowledgeGraphSchemaFacade.deleteNode(param);
    }
    
    /**
     * 删除关系类型
     */
    @PostMapping("/relationships/delete")
    @Operation(summary = "删除关系类型", description = "删除指定的关系类型，支持级联删除相关实例连接")
    public Result<DeletionResultVO> deleteRelationship(@Validated @RequestBody DeleteRelationshipParam param) {
        return knowledgeGraphSchemaFacade.deleteRelationship(param);
    }
    
    /**
     * 删除实例
     */
    @PostMapping("/instances/delete")
    @Operation(summary = "删除实例", description = "删除指定的实例，支持级联删除相关关系实例")
    public Result<DeletionResultVO> deleteInstance(@Validated @RequestBody DeleteInstanceParam param) {
        return knowledgeGraphSchemaFacade.deleteInstance(param);
    }
    
    /**
     * 删除关系实例
     */
    @PostMapping("/relationships/instances/delete")
    @Operation(summary = "删除关系实例", description = "删除指定的关系实例对")
    public Result<DeletionResultVO> deleteRelationshipInstance(@Validated @RequestBody DeleteRelationshipInstanceParam param) {
        return knowledgeGraphSchemaFacade.deleteRelationshipInstance(param);
    }
    
    /**
     * 更新关系实例属性
     */
    @PostMapping("/relationships/instances/update-properties")
    @Operation(summary = "更新关系实例属性", description = "更新指定关系实例的属性")
    public Result<RelationshipInstanceVO> updateRelationshipInstanceProperties(@Validated @RequestBody UpdateRelationshipInstancePropertiesParam param) {
        return knowledgeGraphSchemaFacade.updateRelationshipInstanceProperties(param);
    }
    

    

    /**
     * 向量相似度查询 - 测试接口
     * 输入文本，查询向量相似的节点
     */
    @PostMapping("/vector/query-similar")
    @Operation(summary = "向量相似度查询", 
               description = "输入文本，查询向量相似的节点。支持指定类名和相似度阈值。")
    public Result<List<SimilarNodeVO>> querySimilarNodes(@Validated @RequestBody VectorSimilarityQueryParam param) {
        try {
            log.info("收到向量相似度查询请求: {}", param);
            return knowledgeGraphSchemaFacade.querySimilarNodes(param);
        } catch (Exception e) {
            log.error("向量相似度查询异常", e);
            return Result.fail("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 审核关系实例
     */
    @PostMapping("/relationships/instances/review")
    @Operation(summary = "审核关系实例", 
               description = "审核批量生成的关系实例，审核通过后可自动导入到图谱")
    public Result<Void> reviewRelationshipInstances(@Validated @RequestBody ReviewRelationshipInstanceParam param) {
        return knowledgeGraphSchemaFacade.reviewRelationshipInstances(param);
    }
    
    /**
     * 更新生成记录属性
     */
    @PostMapping("/relationships/instances/update-generation-properties")
    @Operation(summary = "更新生成记录属性", 
               description = "更新generation_record表中的属性，用于审核时修改属性")
    public Result<Void> updateGenerationRecordProperties(@Validated @RequestBody UpdateGenerationRecordPropertiesParam param) {
        return knowledgeGraphSchemaFacade.updateGenerationRecordProperties(param);
    }
    
    /**
     * 单个关系实例AI审核
     */
    @PostMapping("/relationships/instances/single-review-by-ai")
    @Operation(summary = "单个关系实例AI审核", 
               description = "使用AI模型对单个待审核的关系实例进行审核，返回审核建议")
    public Result<BatchReviewSuggestionVO> singleReviewByAI(@Validated @RequestBody BatchReviewByAiParam param) {
        return knowledgeGraphSchemaFacade.singleReviewByAI(param);
    }
    
    /**
     * 审核节点实例
     */
    @PostMapping("/instances/review")
    @Operation(summary = "审核节点实例", 
               description = "审核批量生成的节点实例，审核通过后可自动导入到图谱")
    public Result<Void> reviewNodeInstances(@Validated @RequestBody ReviewNodeInstanceParam param) {
        return knowledgeGraphSchemaFacade.reviewNodeInstances(param);
    }
    
    /**
     * 更新节点生成记录属性
     */
    @PostMapping("/instances/update-generation-properties")
    @Operation(summary = "更新节点生成记录属性", 
               description = "更新generation_record表中的属性，用于审核时修改属性")
    public Result<Void> updateNodeGenerationRecordProperties(@Validated @RequestBody UpdateNodeGenerationRecordPropertiesParam param) {
        return knowledgeGraphSchemaFacade.updateNodeGenerationRecordProperties(param);
    }
    
    /**
     * 单个节点实例AI审核
     */
    @PostMapping("/instances/single-review-by-ai")
    @Operation(summary = "单个节点实例AI审核", 
               description = "使用AI模型对单个待审核的节点实例进行审核，返回审核建议")
    public Result<NodeBatchReviewSuggestionVO> singleNodeReviewByAI(@Validated @RequestBody NodeBatchReviewByAiParam param) {
        return knowledgeGraphSchemaFacade.singleNodeReviewByAI(param);
    }
    
    /**
     * 更新节点实例属性
     */
    @PostMapping("/instances/update-properties")
    @Operation(summary = "更新节点实例属性", 
               description = "更新Neo4j图谱中节点实例的属性")
    public Result<InstanceVO> updateNodeInstanceProperties(@Validated @RequestBody UpdateNodeInstancePropertiesParam param) {
        return knowledgeGraphSchemaFacade.updateNodeInstanceProperties(param);
    }
    
    /**
     * 删除生成记录
     */
    @PostMapping("/generation-records/delete")
    @Operation(summary = "删除生成记录", 
               description = "删除待审核、已拒绝或已通过的生成记录。如果记录已审核通过，可选择是否同时从图谱中删除")
    public Result<DeletionResultVO> deleteGenerationRecord(@Validated @RequestBody DeleteGenerationRecordParam param) {
        return knowledgeGraphSchemaFacade.deleteGenerationRecord(param);
    }
    
    /**
     * 保存图谱布局
     */
    @PostMapping("/layout/save")
    @Operation(summary = "保存图谱布局", 
               description = "将节点位置信息保存到数据库，下次打开时可恢复布局")
    public Result<Void> saveGraphLayout(@Validated @RequestBody SaveGraphLayoutParam param) {
        return knowledgeGraphSchemaFacade.saveGraphLayout(param);
    }
    
    /**
     * 获取图谱布局
     */
    @PostMapping("/layout/get")
    @Operation(summary = "获取图谱布局", 
               description = "从数据库获取保存的节点位置信息")
    public Result<GraphLayoutVO> getGraphLayout(@Validated @RequestBody GetGraphLayoutParam param) {
        return knowledgeGraphSchemaFacade.getGraphLayout(param);
    }
    
    // ============ 知识溯源相关接口 ============
    
    /**
     * 从文件中搜索知识溯源依据
     */
    @PostMapping("/provenance/search-from-file")
    @Operation(summary = "从文件搜索依据", 
               description = "上传txt文件内容，搜索支持当前实例的依据")
    public Result<List<ProvenanceSearchResultVO>> searchProvenanceFromFile(
            @Validated @RequestBody SearchProvenanceFromFileParam param) {
        return knowledgeGraphSchemaFacade.searchProvenanceFromFile(param);
    }
    
    /**
     * 联网搜索知识溯源依据
     */
    @PostMapping("/provenance/search-from-web")
    @Operation(summary = "联网搜索依据", 
               description = "通过网络搜索查找支持当前实例的权威依据")
    public Result<List<ProvenanceSearchResultVO>> searchProvenanceFromWeb(
            @Validated @RequestBody SearchProvenanceFromWebParam param) {
        return knowledgeGraphSchemaFacade.searchProvenanceFromWeb(param);
    }
    
    /**
     * 保存知识溯源记录
     */
    @PostMapping("/provenance/save")
    @Operation(summary = "保存溯源记录", 
               description = "将搜索到的依据保存并关联到实例")
    public Result<String> saveProvenance(@Validated @RequestBody SaveProvenanceParam param) {
        return knowledgeGraphSchemaFacade.saveProvenance(param);
    }
    
    /**
     * 查询实例的知识溯源记录
     */
    @PostMapping("/provenance/query")
    @Operation(summary = "查询溯源记录", 
               description = "查询实例关联的所有知识溯源记录")
    public Result<List<ProvenanceRecordVO>> queryProvenance(
            @Validated @RequestBody QueryProvenanceParam param) {
        return knowledgeGraphSchemaFacade.queryProvenance(param);
    }
    
    /**
     * 删除知识溯源记录
     */
    @PostMapping("/provenance/delete")
    @Operation(summary = "删除溯源记录", 
               description = "删除指定的知识溯源关联记录")
    public Result<Boolean> deleteProvenance(@Validated @RequestBody DeleteProvenanceParam param) {
        return knowledgeGraphSchemaFacade.deleteProvenance(param);
    }
    
    /**
     * 迁移关系权重
     * 将历史数据中的 medical_reliability * prevalence 计算为 weight
     */
    @PostMapping("/relationships/migrate-weight")
    @Operation(summary = "迁移关系权重", 
               description = "将历史数据中的医学可信度*常见度计算为权重")
    public Result<MigrationResultVO> migrateRelationshipWeight(@Validated @RequestBody MigrateWeightParam param) {
        return knowledgeGraphSchemaFacade.migrateRelationshipWeight(param);
    }
    
    /**
     * 批量知识溯源
     * 对关系实例列表进行批量联网搜索知识溯源，跳过已存在溯源的记录
     */
    @PostMapping("/provenance/batch")
    @Operation(summary = "批量知识溯源", 
               description = "对关系实例列表进行批量联网搜索知识溯源，跳过已存在溯源的记录")
    public Result<BatchProvenanceResultVO> batchProvenance(@Validated @RequestBody BatchProvenanceParam param) {
        return knowledgeGraphSchemaFacade.batchProvenance(param);
    }

}
