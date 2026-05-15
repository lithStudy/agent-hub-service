package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.ProvenanceConfig;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.service.KnowledgeProvenanceService;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.KnowledgeGraphOps;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.GenerationRecordHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.Neo4jHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.SchemaLoaderHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.GenerationResult;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaRelationshipDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.service.KgEnhancementService;
import com.mufeng.agenthub.biz.dal.hmschemegraph.enums.ReviewStatus;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.GraphLayoutMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.NamespaceMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.*;
import com.mufeng.agenthub.biz.service.hmschemegraph.GenerationRecordService;
import com.mufeng.agenthub.biz.service.hmschemegraph.SchemaDefinitionService;
import com.mufeng.agenthub.infrastructure.util.IdGeneratorUtils;
import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.WriteOperation;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.KnowledgeGraphSchemaFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.param.*;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.*;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识图谱增强Facade实现 - 使用普通服务而非Graph流程
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
@Service
public class KnowledgeGraphSchemaFacadeImpl implements KnowledgeGraphSchemaFacade {
    
    @Resource
    private KgEnhancementService kgEnhancementService;

    @Resource
    private SchemaLoaderHelper schemaLoaderHelper;
    
    @Resource
    private Neo4jHelper neo4jHelper;
    
    @Resource
    private SchemaDefinitionService schemaDefinitionService;
    
    @Resource
    private GenerationRecordHelper generationRecordHelper;
    
    @Resource
    private GenerationRecordService generationRecordService;

    @Resource
    private KnowledgeGraphOps knowledgeGraphOps;
    
    @Resource
    private ObjectMapper objectMapper;
    
    @Resource
    private GraphLayoutMapper graphLayoutMapper;
    
    @Resource
    private NamespaceMapper namespaceMapper;

    @Override
    public Result<List<GenerationResultVO>> batchGenerateInstances(BatchInstanceGenerationParam param) {
        List<GenerationResultVO> resultList = new ArrayList<>();
        for (String className : param.getClassNames()) {
            InstanceGenerationParam temp = new InstanceGenerationParam();
            temp.setClassName(className);
            temp.setIncremental(param.getIncremental());
            temp.setAutoImport(param.getAutoImport());
            temp.setTargetCount(param.getTargetCount());
            temp.setDataSourceId(param.getDataSourceId());
            Result<GenerationResultVO> result = generateInstances(temp);
            resultList.add(result.getData());
        }
        return Result.success(resultList);
    }

    @Override
    public Result<GenerationResultVO> generateInstances(InstanceGenerationParam param) {
        log.info("开始生成实例 - 参数: {}", param);

        // 验证类是否存在
        if (!schemaLoaderHelper.classExists(param.getClassName())) {
            throw new IllegalArgumentException("类 " + param.getClassName() + " 不存在于Schema定义中");
        }

        // 调用Service执行生成
        GenerationResult result = kgEnhancementService.generateInstances(
            param.getClassName(),
            param.getTargetCount(),
            param.getIncremental(),
            param.getAutoImport(),
            param.getDataSourceId()
        );

        // 处理结果
        return Result.success(processGenerationResult(result));
    }
    
    @Override
    public Result<GenerationResultVO> generateRelationships(RelationshipGenerationParam param) {
        log.info("开始生成关系 - 参数: {}", param);

        // 调用Service执行批量生成，使用新的批量参数（包括可选的主体列表和关系类型）
        GenerationResult result = kgEnhancementService.generateRelationshipsBatch(
            param.getStartClass(),
            param.getEndClass(),
            param.getIncremental(),
            param.getAutoImport(),
            param.getMaxObjectsPerSubject(),
            param.getSubjectInstances(),
            param.getRelationshipType(),
            param.getDataSourceId()
        );

        // 处理结果
        return Result.success(processGenerationResult(result));
    }
    
    @Override
    public Result<List<ClassInfoVO>> getAllClasses(QueryClassesParam param) {
        log.info("获取所有类定义 - 参数: {}", param);
        Map<String, SchemaDefinition> classes = schemaLoaderHelper.getAllClassDefinitions();
        
        List<ClassInfoVO> classList = classes.entrySet().stream()
            .map(entry -> {
                ClassInfoVO classInfo = new ClassInfoVO();
                classInfo.setName(entry.getKey());
                classInfo.setDescription(entry.getValue().getMeta().getDescription());
                classInfo.setProperties(entry.getValue().getProp());
                classInfo.setSpecialPrompt(entry.getValue().getMeta().getSpecialPrompt());
                classInfo.setColor(entry.getValue().getMeta().getColor());
                return classInfo;
            })
            .sorted(Comparator.comparing(ClassInfoVO::getName))
            .collect(Collectors.toList());
        
        return Result.success(classList);
    }
    
    @Override
    public Result<List<RelationshipInfoVO>> getAllRelationships(QueryRelationshipsParam param) {
        log.info("获取所有关系定义 - 参数: {}", param);
        List<SchemaRelationshipDefinition> relationships = schemaLoaderHelper.getRelationshipDefinitions();
        
        List<RelationshipInfoVO> relationshipList = relationships.stream()
            .map(rel -> {
                RelationshipInfoVO relInfo = new RelationshipInfoVO();
                relInfo.setStart(rel.getStart());
                relInfo.setEnd(rel.getEnd());
                relInfo.setTypes(rel.getRel().stream()
                    .map(r -> {
                        RelationshipTypeVO typeInfo = new RelationshipTypeVO();
                        typeInfo.setType(r.getType());
                        typeInfo.setDescription(r.getDescription());
                        typeInfo.setProperties(r.getProp());
                        return typeInfo;
                    })
                    .collect(Collectors.toList()));
                return relInfo;
            })
            .collect(Collectors.toList());
        
        return Result.success(relationshipList);
    }
    
    @Override
    public Result<Map<String, Object>> cleanupData(CleanupParam param) {
        log.info("开始清理数据 - 参数: {}", param);
        
        Map<String, Object> result = new HashMap<>();
        int totalCleaned = 0;
        
        try {
            // 根据清理类型执行不同的清理操作
            switch (param.getCleanupType()) {
                case "all":
                    // 清理所有数据
                    if (param.getCleanVectorIndexes() != null && param.getCleanVectorIndexes()) {
                        int indexCount = neo4jHelper.cleanupVectorIndexes(param.getClassName());
                        result.put("vectorIndexesCleaned", indexCount);
                        totalCleaned += indexCount;
                    }
                    
                    if (param.getCleanVectorData() != null && param.getCleanVectorData()) {
                        int vectorCount = neo4jHelper.cleanupVectorData(param.getClassName());
                        result.put("vectorDataCleaned", vectorCount);
                        totalCleaned += vectorCount;
                    }
                    
                    if (param.getCleanAllNodes() != null && param.getCleanAllNodes()) {
                        int nodeCount = neo4jHelper.cleanupAllNodes();
                        result.put("nodesCleaned", nodeCount);
                        totalCleaned += nodeCount;
                    }
                    
                    if (param.getCleanAllRelationships() != null && param.getCleanAllRelationships()) {
                        int relCount = neo4jHelper.cleanupAllRelationships();
                        result.put("relationshipsCleaned", relCount);
                        totalCleaned += relCount;
                    }
                    break;
                    
                case "vectors":
                    // 仅清理向量相关数据
                    if (param.getCleanVectorIndexes() != null && param.getCleanVectorIndexes()) {
                        int indexCount = neo4jHelper.cleanupVectorIndexes(param.getClassName());
                        result.put("vectorIndexesCleaned", indexCount);
                        totalCleaned += indexCount;
                    }
                    
                    if (param.getCleanVectorData() != null && param.getCleanVectorData()) {
                        int vectorCount = neo4jHelper.cleanupVectorData(param.getClassName());
                        result.put("vectorDataCleaned", vectorCount);
                        totalCleaned += vectorCount;
                    }
                    break;
                    
                case "indexes":
                    // 仅清理索引
                    if (param.getCleanVectorIndexes() != null && param.getCleanVectorIndexes()) {
                        int indexCount = neo4jHelper.cleanupVectorIndexes(param.getClassName());
                        result.put("vectorIndexesCleaned", indexCount);
                        totalCleaned += indexCount;
                    }
                    break;
                    
                default:
                    throw new IllegalArgumentException("不支持的清理类型: " + param.getCleanupType());
            }
            
            result.put("totalCleaned", totalCleaned);
            result.put("success", true);
            result.put("message", String.format("清理完成，共清理了%d项数据", totalCleaned));
            
            log.info("数据清理完成，共清理了{}项数据", totalCleaned);
            
        } catch (Exception e) {
            log.error("清理数据失败", e);
            result.put("success", false);
            result.put("error", e.getMessage());
            result.put("totalCleaned", totalCleaned);
        }
        
        return Result.success(result);
    }
    
    @Override
    public Result<Map<String, Object>> getDatabaseStats() {
        log.info("获取数据库统计信息");
        
        try {
            Map<String, Object> stats = neo4jHelper.getDatabaseStats();
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取数据库统计信息失败", e);
            return Result.fail("获取数据库统计信息失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<Map<String, String>> getRangeValueClasses() {
        log.info("获取范围值类信息");
        
        try {
            Map<String, String> rangeValueClasses = kgEnhancementService.getRangeValueClassesInfo();
            return Result.success(rangeValueClasses);
        } catch (Exception e) {
            log.error("获取范围值类信息失败", e);
            return Result.fail("获取范围值类信息失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<List<InstanceVO>> getInstancesByClass(QueryInstancesParam param) {
        log.info("获取类的实例列表 - 参数: {}", param);
        String className = param.getClassName();
        
        try {
            List<InstanceVO> allInstances = new ArrayList<>();
            
            // 1. 查询instance_generation_record表中未审核通过的实例（待审核0、已拒绝2）
            List<InstanceGenerationRecordPO> unimportedRecords = 
                generationRecordService.getUnimportedInstanceRecords(className);
            
            for (InstanceGenerationRecordPO record : unimportedRecords) {
                InstanceVO vo = new InstanceVO();
                vo.setRecordId(record.getId());
                vo.setName(record.getInstanceName());
                vo.setDescription(record.getDescription());
                vo.setClassName(record.getClassName());
                vo.setReviewStatus(record.getReviewStatus()); // PENDING-待审核，REJECTED-已拒绝
                vo.setReviewComment(record.getReviewComment());
                vo.setReviewer(record.getReviewer());
                vo.setReviewTime(record.getReviewTime());
                vo.setDataSourceId(record.getDataSourceId());
                
                allInstances.add(vo);
            }
            
            // 2. 查询Neo4j中已导入的实例（审核通过的）
            List<Map<String, Object>> importedInstances = neo4jHelper.getInstancesByClassOptimized(className);
            List<InstanceVO> importedVOs = importedInstances.stream()
                .map(instance -> {
                    InstanceVO vo = new InstanceVO();
                    vo.setClassName(className);
                    vo.setName((String) instance.get("name"));
                    vo.setDescription((String) instance.get("description"));
                    vo.setDataSourceId((String) instance.get("dataSourceId"));
                    vo.setReviewStatus(ReviewStatus.APPROVED.getCode()); // 已导入 = 审核通过
                    return vo;
                })
                .collect(Collectors.toList());
            allInstances.addAll(importedVOs);
            
            log.info("查询到{}个已导入实例，{}个未导入实例", importedVOs.size(), unimportedRecords.size());
            return Result.success(allInstances);
        } catch (Exception e) {
            log.error("获取类实例列表失败", e);
            return Result.fail("获取类实例列表失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<InstanceVO> manualAddInstance(ManualAddInstanceParam param) {
        log.info("手动添加实例 - 参数: {}", param);
        
        try {
            // 验证类是否存在
            if (!schemaLoaderHelper.classExists(param.getClassName())) {
                throw new IllegalArgumentException("类 " + param.getClassName() + " 不存在于Schema定义中");
            }
            
            // 检查实例是否已存在于Neo4j中
            List<String> existingInstances = neo4jHelper.getExistingInstances(param.getClassName());
            if (existingInstances.contains(param.getName())) {
                throw new IllegalArgumentException("实例 " + param.getName() + " 已存在于图谱中");
            }
            
            // 检查实例是否已存在于记录表中（待审核或已拒绝的）
            if (generationRecordService.instanceExistsInRecord(param.getClassName(), param.getName())) {
                throw new IllegalArgumentException("实例 " + param.getName() + " 已存在于待审核记录中");
            }
            
            // 调用Service生成完整实例数据
            Map<String, String> instanceData = kgEnhancementService.manualAddInstance(
                param.getClassName(),
                param.getName(),
                param.getProperties()
            );
            
            // 保存到待审核记录表（与批量添加流程一致）
            String batchNo = generationRecordHelper.saveSingleInstance(
                param.getClassName(),
                instanceData.get("name"),
                instanceData.get("description"),
                instanceData,
                param.getDataSourceId()
            );
            log.info("手动添加实例已保存到待审核记录表，批次号: {}, 实例名: {}", batchNo, param.getName());
            
            // 构建返回结果
            InstanceVO result = new InstanceVO();
            result.setClassName(param.getClassName());
            result.setName(instanceData.get("name"));
            result.setDescription(instanceData.get("description"));
            
            return Result.success(result);
        } catch (Exception e) {
            log.error("手动添加实例失败", e);
            return Result.fail("手动添加实例失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<RelationshipInstanceVO> manualAddRelationshipInstance(ManualAddRelationshipInstanceParam param) {
        log.info("手动添加关系实例 - 参数: {}", param);
        
        try {
            // 验证起始类和结束类是否存在
            if (!schemaLoaderHelper.classExists(param.getStartClass())) {
                throw new IllegalArgumentException("起始类 " + param.getStartClass() + " 不存在于Schema定义中");
            }
            if (!schemaLoaderHelper.classExists(param.getEndClass())) {
                throw new IllegalArgumentException("结束类 " + param.getEndClass() + " 不存在于Schema定义中");
            }
            
            // 验证关系类型是否存在
            if (!schemaLoaderHelper.relationshipExists(param.getStartClass(), param.getEndClass(), param.getRelationshipType())) {
                throw new IllegalArgumentException("关系 " + param.getStartClass() + " -[" + param.getRelationshipType() + "]-> " + param.getEndClass() + " 不存在于Schema定义中");
            }
            
            // 验证起始实例和结束实例是否存在
            List<String> startInstances = neo4jHelper.getExistingInstances(param.getStartClass());
            if (!startInstances.contains(param.getStartInstanceName())) {
                throw new IllegalArgumentException("起始实例 " + param.getStartInstanceName() + " 不存在");
            }
            List<String> endInstances = neo4jHelper.getExistingInstances(param.getEndClass());
            if (!endInstances.contains(param.getEndInstanceName())) {
                throw new IllegalArgumentException("结束实例 " + param.getEndInstanceName() + " 不存在");
            }
            
            // 检查关系实例是否已存在于Neo4j中
            boolean relationshipExists = neo4jHelper.checkRelationshipInstanceExists(
                param.getStartClass(), 
                param.getEndClass(), 
                param.getRelationshipType(),
                param.getStartInstanceName(),
                param.getEndInstanceName()
            );
            if (relationshipExists) {
                throw new IllegalArgumentException("关系实例 " + param.getStartInstanceName() + " -[" + param.getRelationshipType() + "]-> " + param.getEndInstanceName() + " 已存在于图谱中");
            }
            
            // 检查关系实例是否已存在于记录表中（待审核或已拒绝的）
            if (generationRecordService.relationshipInstanceExistsInRecord(
                    param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                    param.getStartInstanceName(), param.getEndInstanceName())) {
                throw new IllegalArgumentException("关系实例 " + param.getStartInstanceName() + " -[" + param.getRelationshipType() + "]-> " + param.getEndInstanceName() + " 已存在于待审核记录中");
            }
            
            // 调用Service生成完整关系数据
            Map<String, String> relationshipData = kgEnhancementService.manualAddRelationshipInstance(
                param.getStartClass(),
                param.getEndClass(),
                param.getRelationshipType(),
                param.getStartInstanceName(),
                param.getEndInstanceName(),
                param.getProperties()
            );
            
            // 保存到待审核记录表（与批量添加流程一致）
            String batchNo = generationRecordHelper.saveSingleRelationship(
                param.getStartClass(),
                param.getStartInstanceName(),
                param.getEndClass(),
                param.getEndInstanceName(),
                param.getRelationshipType(),
                relationshipData,
                param.getDataSourceId()
            );
            log.info("手动添加关系实例已保存到待审核记录表，批次号: {}, 关系: {} -[{}]-> {}", 
                batchNo, param.getStartInstanceName(), param.getRelationshipType(), param.getEndInstanceName());
            
            // 构建返回结果
            RelationshipInstanceVO result = new RelationshipInstanceVO();
            result.setStartName(param.getStartInstanceName());
            result.setEndName(param.getEndInstanceName());
            result.setRelationshipType(param.getRelationshipType());
            result.setProperties((Map<String, Object>) (Object) relationshipData);
            
            return Result.success(result);
        } catch (Exception e) {
            log.error("手动添加关系实例失败", e);
            return Result.fail("手动添加关系实例失败: " + e.getMessage());
        }
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public Result<List<RelationshipInstanceVO>> getRelationshipInstances(QueryRelationshipInstancesParam param) {
        log.info("获取关系实例对列表 - 参数: {}", param);
        String startClass = param.getStartClass();
        String endClass = param.getEndClass();
        String relationshipType = param.getRelationshipType();
        
        try {
            List<RelationshipInstanceVO> allInstances = new ArrayList<>();
            // 1. 查询generation_record表中未审核通过的实例（待审核0、已拒绝2）
            List<RelationshipGenerationRecordPO> unimportedRecords = 
                generationRecordService.getUnimportedRelationshipRecords(startClass, endClass, relationshipType);
            
            for (RelationshipGenerationRecordPO record : unimportedRecords) {
                RelationshipInstanceVO vo = new RelationshipInstanceVO();
                vo.setRecordId(record.getId());
                vo.setStartName(record.getStartInstance());
                vo.setEndName(record.getEndInstance());
                vo.setRelationshipType(record.getRelationshipType());
                vo.setReviewStatus(record.getReviewStatus()); // PENDING-待审核，REJECTED-已拒绝
                vo.setReviewComment(record.getReviewComment());
                vo.setReviewer(record.getReviewer());
                vo.setReviewTime(record.getReviewTime());
                vo.setDataSourceId(record.getDataSourceId());
                
                // 解析properties JSON字符串
                if (record.getProperties() != null && !record.getProperties().isEmpty()) {
                    try {
                        Map<String, Object> props = objectMapper.readValue(
                            record.getProperties(), 
                            new TypeReference<Map<String, Object>>() {}
                        );
                        vo.setProperties(props);
                    } catch (Exception e) {
                        log.warn("解析关系实例属性失败: {}", record.getProperties(), e);
                        vo.setProperties(new HashMap<>());
                    }
                } else {
                    vo.setProperties(new HashMap<>());
                }
                
                // 查询知识关联数量
                try {
                    List<?> provenanceRecords = knowledgeProvenanceService.getRelationshipProvenanceRecords(
                        startClass, endClass, relationshipType, 
                        record.getStartInstance(), record.getEndInstance());
                    vo.setProvenanceCount(provenanceRecords.size());
                    vo.setHasProvenance(provenanceRecords.size() > 0);
                } catch (Exception e) {
                    log.debug("查询知识关联失败: {}", e.getMessage());
                    vo.setProvenanceCount(0);
                    vo.setHasProvenance(false);
                }
                
                allInstances.add(vo);
            }
            
            // 2. 查询Neo4j中已导入的实例（审核通过的）
            List<Map<String, Object>> importedInstances = neo4jHelper.getRelationshipInstancesOptimized(startClass, endClass, relationshipType);
            for (Map<String, Object> rel : importedInstances) {
                RelationshipInstanceVO vo = new RelationshipInstanceVO();
                String relStartName = (String) rel.get("startName");
                String relEndName = (String) rel.get("endName");
                vo.setStartName(relStartName);
                vo.setEndName(relEndName);
                vo.setRelationshipType(relationshipType);
                vo.setProperties((Map<String, Object>) rel.get("properties"));
                vo.setReviewStatus(ReviewStatus.APPROVED.getCode()); // 已导入 = 审核通过
                
                // 从属性中获取dataSourceId
                Map<String, Object> props = (Map<String, Object>) rel.get("properties");
                if (props != null && props.containsKey("dataSourceId")) {
                    vo.setDataSourceId((String) props.get("dataSourceId"));
                }
                
                // 查询知识关联数量
                try {
                    List<?> provenanceRecords = knowledgeProvenanceService.getRelationshipProvenanceRecords(
                        startClass, endClass, relationshipType, relStartName, relEndName);
                    vo.setProvenanceCount(provenanceRecords.size());
                    vo.setHasProvenance(provenanceRecords.size() > 0);
                } catch (Exception e) {
                    log.debug("查询知识关联失败: {}", e.getMessage());
                    vo.setProvenanceCount(0);
                    vo.setHasProvenance(false);
                }
                
                allInstances.add(vo);
            }
            
            
            log.info("查询到{}个已导入实例，{}个未导入实例", importedInstances.size(), unimportedRecords.size());
            return Result.success(allInstances);
        } catch (Exception e) {
            log.error("获取关系实例对列表失败", e);
            return Result.fail("获取关系实例对列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 处理生成结果
     */
    private GenerationResultVO processGenerationResult(GenerationResult genResult) {
        GenerationResultVO vo = new GenerationResultVO();
        
        if (genResult != null) {
            vo.setSuccess(genResult.isSuccess());
            vo.setFileName(genResult.getOutputFileName());
            vo.setErrorMessage(genResult.getErrorMessage());
            
            if (genResult.getStatistics() != null) {
                GenerationResult.Statistics stats = genResult.getStatistics();
                vo.setGeneratedCount(stats.getGeneratedCount());
                vo.setSkippedCount(stats.getSkippedCount());
                vo.setFailedCount(stats.getFailedCount());
                vo.setProcessingTime(stats.getProcessingTime());
            }
            
            // 构建结果消息
            if (genResult.isSuccess()) {
                vo.setResultMessage(String.format(
                    "生成成功，批次号: %s，生成数量: %d",
                    genResult.getOutputFileName(),
                    genResult.getStatistics().getGeneratedCount()
                ));
            }
        } else {
            vo.setSuccess(false);
            vo.setErrorMessage("执行失败，无返回结果");
        }
        
        return vo;
    }
    
    /**
     * 处理导入结果
     */
    private Result<GenerationResultVO> processImportResult(String importResult) {
        GenerationResultVO vo = new GenerationResultVO();
        
        if (importResult != null && !importResult.isEmpty()) {
            vo.setSuccess(true);
            vo.setResultMessage(importResult);
            
            // 尝试解析统计信息
            parseImportStatistics(importResult, vo);
        } else {
            vo.setSuccess(false);
            vo.setErrorMessage("执行失败，无返回结果");
        }
        
        return Result.success(vo);
    }
    
    /**
     * 解析导入统计信息
     */
    private void parseImportStatistics(String importResult, GenerationResultVO vo) {
        try {
            String[] lines = importResult.split("\n");
            for (String line : lines) {
                if (line.contains("总数:")) {
                    String count = line.split(":")[1].trim();
                    vo.setTargetCount(Integer.parseInt(count));
                } else if (line.contains("成功导入:")) {
                    String count = line.split(":")[1].trim();
                    vo.setGeneratedCount(Integer.parseInt(count));
                } else if (line.contains("跳过:")) {
                    String count = line.split(":")[1].trim();
                    vo.setSkippedCount(Integer.parseInt(count));
                } else if (line.contains("处理时间:")) {
                    String time = line.split(":")[1].replace("ms", "").trim();
                    vo.setProcessingTime(Long.parseLong(time));
                }
            }
        } catch (Exception e) {
            log.warn("解析导入统计信息失败", e);
        }
    }
    
    @Override
    public Result<DeletionValidationVO> validateNodeDeletion(ValidateNodeDeletionParam param) {
        log.info("校验删除节点 - 参数: {}", param);
        String className = param.getClassName();
        
        // 验证类是否存在
        if (!schemaLoaderHelper.classExists(className)) {
            throw new IllegalArgumentException("类 " + className + " 不存在于Schema定义中");
        }
        
        // 调用Neo4jHelper进行校验
        Map<String, Object> validationResult = neo4jHelper.validateNodeDeletion(className);
        
        // 转换为VO
        DeletionValidationVO vo = new DeletionValidationVO();
        vo.setCanDeleteSafely((Boolean) validationResult.get("canDeleteSafely"));
        vo.setInstanceCount((Integer) validationResult.get("instanceCount"));
        vo.setRelationshipCount((Integer) validationResult.get("relationshipCount"));
        @SuppressWarnings("unchecked")
        List<String> warnings = (List<String>) validationResult.get("warnings");
        vo.setWarnings(warnings);
        
        if (!vo.getCanDeleteSafely()) {
            vo.setSuggestion("建议先删除相关实例和关系，或使用级联删除");
            vo.setConfirmationMessage("该类存在 " + vo.getInstanceCount() + " 个实例和 " + vo.getRelationshipCount() + " 个关系，是否确认删除？");
        }
        
        return Result.success(vo);
    }
    
    @Override
    public Result<DeletionValidationVO> validateRelationshipDeletion(ValidateRelationshipDeletionParam param) {
        log.info("校验删除关系 - 参数: {}", param);
        String startClass = param.getStartClass();
        String endClass = param.getEndClass();
        String relationshipType = param.getRelationshipType();

        // 转换为VO
        DeletionValidationVO vo = new DeletionValidationVO();
        
        // 验证关系是否存在于Schema定义中
        boolean schemaExists = schemaLoaderHelper.relationshipExists(startClass, endClass, relationshipType);
        
        // 调用Neo4jHelper进行校验（无论Schema中是否存在，都要检查Neo4j中的实例连接）
        Map<String, Object> validationResult = neo4jHelper.validateRelationshipDeletion(startClass, endClass, relationshipType);
        
        vo.setCanDeleteSafely((Boolean) validationResult.get("canDeleteSafely"));
        vo.setRelationshipCount((Integer) validationResult.get("relationshipCount"));
        @SuppressWarnings("unchecked")
        List<String> warnings = (List<String>) validationResult.get("warnings");
        vo.setWarnings(warnings);
        
        if (!vo.getCanDeleteSafely()) {
            vo.setSuggestion("建议先删除相关实例连接，或使用级联删除");
            vo.setConfirmationMessage("该关系类型存在 " + vo.getRelationshipCount() + " 个实例连接，是否确认删除？");
        }
        
        // 如果关系不在Schema中，添加警告信息
        if (!schemaExists && vo.getRelationshipCount() > 0) {
            if (vo.getWarnings() == null) {
                vo.setWarnings(new java.util.ArrayList<>());
            }
            vo.getWarnings().add("注意：该关系类型不存在于Schema定义中，但Neo4j中仍有实例连接");
        }
        
        return Result.success(vo);
    }
    
    @Override
    public Result<DeletionResultVO> deleteNode(DeleteNodeParam param) {
        log.info("删除节点 - 参数: {}", param);
        
        // 验证类是否存在
        if (!schemaLoaderHelper.classExists(param.getClassName())) {
            throw new IllegalArgumentException("类 " + param.getClassName() + " 不存在于Schema定义中");
        }
        
        // 先进行校验
        Map<String, Object> validationResult = neo4jHelper.validateNodeDeletion(param.getClassName());
        boolean canDeleteSafely = (Boolean) validationResult.get("canDeleteSafely");
        if (!canDeleteSafely && !param.getCascadeDelete()) {
            throw new IllegalArgumentException("该类存在实例或关系，请使用级联删除");
        }
        
        // 执行删除Neo4j中的实例数据
        Map<String, Object> deleteResult = neo4jHelper.deleteNode(param.getClassName(), param.getCascadeDelete());
        
        // 转换为VO
        DeletionResultVO vo = new DeletionResultVO();
        vo.setDeletionType("node");
        vo.setTargetName(param.getClassName());
        vo.setSuccess((Boolean) deleteResult.get("success"));
        vo.setDeletedInstances((Integer) deleteResult.get("deletedInstances"));
        vo.setDeletedRelationships((Integer) deleteResult.get("deletedRelationships"));
        vo.setDeletedVectorIndexes((Integer) deleteResult.get("deletedVectorIndexes"));
        vo.setMessage((String) deleteResult.get("message"));
        
        if (!vo.getSuccess()) {
            vo.setMessage("删除失败: " + deleteResult.get("error"));
        } else {
            // Neo4j删除成功后，删除本地数据库中的schema定义
            try {
                SchemaDefinitionService.ClassDefinitionWithProperties classDefinition =
                        schemaDefinitionService.getClassDefinitionByName(param.getClassName());
                
                if (classDefinition != null) {
                    String classId = classDefinition.getClassDefinition().getId();
                    schemaDefinitionService.deleteClassDefinition(classId);
                    log.info("已删除本地数据库中的类定义: {}, ID: {}", param.getClassName(), classId);
                    
                    // 刷新Schema缓存
                    schemaLoaderHelper.reloadSchema();
                    log.info("Schema缓存已刷新");
                    
                    vo.setMessage(vo.getMessage() + "；已删除本地schema定义");
                }
            } catch (Exception e) {
                log.error("删除本地schema定义失败", e);
                vo.setMessage(vo.getMessage() + "；但删除本地schema定义失败: " + e.getMessage());
            }
            
            // 删除实例生成记录
            try {
                int deletedRecords = generationRecordService.deleteInstanceRecordsByClassName(param.getClassName());
                log.info("已删除实例生成记录: {}, 删除数量: {}", param.getClassName(), deletedRecords);
                if (deletedRecords > 0) {
                    vo.setMessage(vo.getMessage() + "；已删除" + deletedRecords + "条生成记录");
                }
            } catch (Exception e) {
                log.error("删除实例生成记录失败", e);
                vo.setMessage(vo.getMessage() + "；但删除生成记录失败: " + e.getMessage());
            }
        }
        
        return Result.success(vo);
    }
    
    @Override
    public Result<DeletionResultVO> deleteRelationship(DeleteRelationshipParam param) {
        log.info("删除关系 - 参数: {}", param);
        // 先进行校验
        Map<String, Object> validationResult = neo4jHelper.validateRelationshipDeletion(param.getStartClass(), param.getEndClass(), param.getRelationshipType());
        boolean canDeleteSafely = (Boolean) validationResult.get("canDeleteSafely");
        if (!canDeleteSafely && !param.getCascadeDelete()) {
            throw new IllegalArgumentException("该关系类型存在实例连接，请使用级联删除");
        }
        
        // 执行删除Neo4j中的关系实例数据
        Map<String, Object> deleteResult = neo4jHelper.deleteRelationship(param.getStartClass(), param.getEndClass(), param.getRelationshipType(), param.getCascadeDelete());
        
        // 转换为VO
        DeletionResultVO vo = new DeletionResultVO();
        vo.setDeletionType("relationship");
        vo.setTargetName(param.getStartClass() + " -[" + param.getRelationshipType() + "]-> " + param.getEndClass());
        vo.setSuccess((Boolean) deleteResult.get("success"));
        vo.setDeletedRelationships((Integer) deleteResult.get("deletedRelationships"));
        vo.setMessage((String) deleteResult.get("message"));
        
        if (!vo.getSuccess()) {
            vo.setMessage("删除失败: " + deleteResult.get("error"));
        } else {
            // Neo4j删除成功后，删除本地数据库中的关系schema定义
            try {
                // 获取起始类和结束类的ID
                SchemaDefinitionService.ClassDefinitionWithProperties startClass =
                        schemaDefinitionService.getClassDefinitionByName(param.getStartClass());
                SchemaDefinitionService.ClassDefinitionWithProperties endClass =
                        schemaDefinitionService.getClassDefinitionByName(param.getEndClass());
                
                if (startClass != null && endClass != null) {
                    String startClassId = startClass.getClassDefinition().getId();
                    String endClassId = endClass.getClassDefinition().getId();
                    
                    // 查找匹配的关系定义
                    List<SchemaDefinitionService.RelationshipDefinitionWithProperties> relationships =
                            schemaDefinitionService.getRelationshipsByClassIds(startClassId, endClassId);
                    
                    for (SchemaDefinitionService.RelationshipDefinitionWithProperties rel : relationships) {
                        if (param.getRelationshipType().equals(rel.getRelationshipDefinition().getRelationshipLabel())) {
                            String relationshipId = rel.getRelationshipDefinition().getId();
                            schemaDefinitionService.deleteRelationshipDefinition(relationshipId);
                            log.info("已删除本地数据库中的关系定义: {} -[{}]-> {}, ID: {}", 
                                    param.getStartClass(), param.getRelationshipType(), param.getEndClass(), relationshipId);
                            
                            // 刷新Schema缓存
                            schemaLoaderHelper.reloadSchema();
                            log.info("Schema缓存已刷新");
                            
                            vo.setMessage(vo.getMessage() + "；已删除本地schema定义");
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                log.error("删除本地关系schema定义失败", e);
                vo.setMessage(vo.getMessage() + "；但删除本地schema定义失败: " + e.getMessage());
            }
            
            // 删除关系生成记录
            try {
                int deletedRecords = generationRecordService.deleteRelationshipRecordsByType(
                        param.getStartClass(), param.getEndClass(), param.getRelationshipType());
                log.info("已删除关系生成记录: {} -[{}]-> {}, 删除数量: {}", 
                        param.getStartClass(), param.getRelationshipType(), param.getEndClass(), deletedRecords);
                if (deletedRecords > 0) {
                    vo.setMessage(vo.getMessage() + "；已删除" + deletedRecords + "条生成记录");
                }
            } catch (Exception e) {
                log.error("删除关系生成记录失败", e);
                vo.setMessage(vo.getMessage() + "；但删除生成记录失败: " + e.getMessage());
            }
        }
        
        return Result.success(vo);
    }
    
    @Override
    public Result<ClassInfoVO> saveClassDefinition(SaveClassDefinitionParam param) {
        log.info("保存类定义 - 参数: {}", param);
        
        try {
            // 自动检查类名是否已存在，判断应该使用新增还是更新模式
            SchemaDefinitionService.ClassDefinitionWithProperties existingClass =
                    schemaDefinitionService.getClassDefinitionByName(param.getClassName());
            
            // 构建ClassDefinitionPO
            ClassDefinitionPO classPO = new ClassDefinitionPO();
            classPO.setClassName(param.getClassName());
            classPO.setDescription(param.getDescription());
            classPO.setSpecialPrompt(param.getSpecialPrompt());
            classPO.setIsScope(param.getIsScope() != null ? param.getIsScope() : false);
            classPO.setColor(param.getColor() != null ? param.getColor() : "#0074D9");
            
            // 构建属性列表
            List<ClassPropertyDefinitionPO> properties = new ArrayList<>();
            if (param.getProperties() != null) {
                for (Map.Entry<String, String> entry : param.getProperties().entrySet()) {
                    ClassPropertyDefinitionPO property = new ClassPropertyDefinitionPO();
                    property.setPropertyKey(entry.getKey());
                    property.setPropertyDisplay(entry.getValue());
                    properties.add(property);
                }
            }
            
            // 根据类是否存在，自动选择新增或更新模式
            if (existingClass == null) {
                // 类不存在，使用新增模式
                log.info("类不存在，使用新增模式: {}", param.getClassName());
                schemaDefinitionService.createClassDefinition(classPO, properties);
            } else {
                // 类已存在，使用更新模式
                log.info("类已存在，使用更新模式: {}", param.getClassName());
                classPO.setId(existingClass.getClassDefinition().getId());
                schemaDefinitionService.updateClassDefinitionWithProperties(classPO, properties);
            }
            
            // 刷新Schema缓存
            schemaLoaderHelper.reloadSchema();
            
            // 构建返回VO
            ClassInfoVO vo = new ClassInfoVO();
            vo.setName(param.getClassName());
            vo.setDescription(param.getDescription());
            vo.setSpecialPrompt(param.getSpecialPrompt());
            vo.setColor(param.getColor());
            if (param.getProperties() != null) {
                vo.setProperties(param.getProperties());
            }
            
            log.info("类定义保存成功: {}", param.getClassName());
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("保存类定义失败", e);
            throw new RuntimeException("保存类定义失败: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Result<RelationshipInfoVO> saveRelationshipDefinition(SaveRelationshipDefinitionParam param) {
        log.info("保存关系定义 - 参数: {}", param);
        
        try {
            // 检查起始类和目标类是否存在
            SchemaDefinitionService.ClassDefinitionWithProperties startClass =
                    schemaDefinitionService.getClassDefinitionByName(param.getStartClass());
            SchemaDefinitionService.ClassDefinitionWithProperties endClass =
                    schemaDefinitionService.getClassDefinitionByName(param.getEndClass());
            
            if (startClass == null) {
                throw new IllegalArgumentException("起始类 " + param.getStartClass() + " 不存在");
            }
            if (endClass == null) {
                throw new IllegalArgumentException("目标类 " + param.getEndClass() + " 不存在");
            }
            
            // 自动检查关系是否已存在，判断应该使用新增还是更新模式
            SchemaDefinitionService.RelationshipDefinitionWithProperties existingRelationship =
                    schemaDefinitionService.getRelationshipDefinitionByTypeAndClasses(
                            startClass.getClassDefinition().getId(),
                            endClass.getClassDefinition().getId(),
                            param.getRelationshipType()
                    );
            
            // 构建RelationshipDefinitionPO
            RelationshipDefinitionPO relationshipPO = new RelationshipDefinitionPO();
            relationshipPO.setStartClassId(startClass.getClassDefinition().getId());
            relationshipPO.setEndClassId(endClass.getClassDefinition().getId());
            relationshipPO.setRelationshipLabel(param.getRelationshipType());
            relationshipPO.setDescription(param.getDescription());
            
            // 构建属性列表
            List<RelationshipPropertyDefinitionPO> properties = new ArrayList<>();
            if (param.getProperties() != null) {
                for (Map.Entry<String, String> entry : param.getProperties().entrySet()) {
                    RelationshipPropertyDefinitionPO property = new RelationshipPropertyDefinitionPO();
                    property.setPropertyKey(entry.getKey());
                    property.setPropertyDisplay(entry.getValue());
                    properties.add(property);
                }
            }
            
            // 根据关系是否存在，自动选择新增或更新模式
            if (existingRelationship == null) {
                // 关系不存在，使用新增模式
                log.info("关系不存在，使用新增模式: {} -[{}]-> {}", 
                        param.getStartClass(), param.getRelationshipType(), param.getEndClass());
                schemaDefinitionService.createRelationshipDefinition(relationshipPO, properties);
            } else {
                // 关系已存在，使用更新模式
                log.info("关系已存在，使用更新模式: {} -[{}]-> {}", 
                        param.getStartClass(), param.getRelationshipType(), param.getEndClass());
                relationshipPO.setId(existingRelationship.getRelationshipDefinition().getId());
                schemaDefinitionService.updateRelationshipDefinitionWithProperties(relationshipPO, properties);
            }
            
            // 刷新Schema缓存
            schemaLoaderHelper.reloadSchema();
            
            // 构建返回VO
            RelationshipInfoVO vo = new RelationshipInfoVO();
            vo.setStart(param.getStartClass());
            vo.setEnd(param.getEndClass());
            
            RelationshipTypeVO typeVO = new RelationshipTypeVO();
            typeVO.setType(param.getRelationshipType());
            typeVO.setDescription(param.getDescription());
            if (param.getProperties() != null) {
                typeVO.setProperties(param.getProperties());
            }
            vo.setTypes(Collections.singletonList(typeVO));
            
            log.info("关系定义保存成功: {} -[{}]-> {}", param.getStartClass(), param.getRelationshipType(), param.getEndClass());
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("保存关系定义失败", e);
            throw new RuntimeException("保存关系定义失败: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Result<Void> reloadSchema() {
        log.info("手动刷新Schema缓存");
        try {
            schemaLoaderHelper.reloadSchema();
            log.info("Schema缓存刷新成功");
            return Result.success(null);
        } catch (Exception e) {
            log.error("刷新Schema缓存失败", e);
            throw new RuntimeException("刷新Schema缓存失败: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Result<DeletionResultVO> deleteInstance(DeleteInstanceParam param) {
        log.info("删除实例 - 参数: {}", param);
        
        try {
            // 验证类是否存在
            if (!schemaLoaderHelper.classExists(param.getClassName())) {
                throw new IllegalArgumentException("类 " + param.getClassName() + " 不存在于Schema定义中");
            }
            
            // 检查实例是否存在
            List<String> existingInstances = neo4jHelper.getExistingInstances(param.getClassName());
            if (!existingInstances.contains(param.getInstanceName())) {
                throw new IllegalArgumentException("实例 " + param.getInstanceName() + " 不存在");
            }
            
            // 执行删除Neo4j中的实例数据
            Map<String, Object> deleteResult = neo4jHelper.deleteInstance(
                param.getClassName(), 
                param.getInstanceName(), 
                param.getCascadeDelete() != null ? param.getCascadeDelete() : true
            );
            
            // 转换为VO
            DeletionResultVO vo = new DeletionResultVO();
            vo.setDeletionType("instance");
            vo.setTargetName(param.getClassName() + "." + param.getInstanceName());
            vo.setSuccess((Boolean) deleteResult.get("success"));
            vo.setDeletedInstances((Integer) deleteResult.get("deletedInstances"));
            vo.setDeletedRelationships((Integer) deleteResult.get("deletedRelationships"));
            vo.setMessage((String) deleteResult.get("message"));
            
            if (!vo.getSuccess()) {
                vo.setMessage("删除失败: " + deleteResult.get("error"));
            }
            
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("删除实例失败", e);
            return Result.fail("删除实例失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<DeletionResultVO> deleteRelationshipInstance(DeleteRelationshipInstanceParam param) {
        log.info("删除关系实例 - 参数: {}", param);
        
        try {
            // 验证关系是否存在
            if (!schemaLoaderHelper.relationshipExists(param.getStartClass(), param.getEndClass(), param.getRelationshipType())) {
                throw new IllegalArgumentException("关系 " + param.getStartClass() + " -[" + param.getRelationshipType() + "]-> " + param.getEndClass() + " 不存在于Schema定义中");
            }
            
            // 执行删除Neo4j中的关系实例数据
            Map<String, Object> deleteResult = neo4jHelper.deleteRelationshipInstance(
                param.getStartClass(),
                param.getEndClass(), 
                param.getRelationshipType(),
                param.getStartInstanceName(),
                param.getEndInstanceName()
            );
            
            // 转换为VO
            DeletionResultVO vo = new DeletionResultVO();
            vo.setDeletionType("relationship_instance");
            vo.setTargetName(param.getStartInstanceName() + " -[" + param.getRelationshipType() + "]-> " + param.getEndInstanceName());
            vo.setSuccess((Boolean) deleteResult.get("success"));
            vo.setDeletedRelationships((Integer) deleteResult.get("deletedRelationships"));
            vo.setMessage((String) deleteResult.get("message"));
            
            if (!vo.getSuccess()) {
                vo.setMessage("删除失败: " + deleteResult.get("error"));
            }
            
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("删除关系实例失败", e);
            return Result.fail("删除关系实例失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<RelationshipInstanceVO> updateRelationshipInstanceProperties(UpdateRelationshipInstancePropertiesParam param) {
        log.info("更新关系实例属性 - 参数: {}", param);
        // 验证关系是否存在
        if (!schemaLoaderHelper.relationshipExists(param.getStartClass(), param.getEndClass(), param.getRelationshipType())) {
            throw new IllegalArgumentException("关系 " + param.getStartClass() + " -[" + param.getRelationshipType() + "]-> " + param.getEndClass() + " 不存在于Schema定义中");
        }

        // 执行更新Neo4j中的关系实例属性
        Map<String, Object> updateResult = neo4jHelper.updateRelationshipInstanceProperties(
                param.getStartClass(),
                param.getEndClass(),
                param.getRelationshipType(),
                param.getStartInstanceName(),
                param.getEndInstanceName(),
                param.getProperties()
        );

        // 转换为VO
        RelationshipInstanceVO vo = new RelationshipInstanceVO();
        vo.setStartName(param.getStartInstanceName());
        vo.setEndName(param.getEndInstanceName());
        vo.setRelationshipType(param.getRelationshipType());
        // 转换Map<String, String>为Map<String, Object>
        Map<String, Object> properties = new HashMap<>();
        if (param.getProperties() != null) {
            properties.putAll(param.getProperties());
        }
        vo.setProperties(properties);

        Boolean success = (Boolean) updateResult.get("success");
        if (success != null && success) {
            log.info("关系实例属性更新成功: {} -[{}]-> {}", param.getStartInstanceName(), param.getRelationshipType(), param.getEndInstanceName());
            return Result.success(vo);
        } else {
            String error = (String) updateResult.get("error");
            log.error("关系实例属性更新失败: {}", error);
            return Result.fail("更新失败: " + error);
        }

    }

    @Override
    public Result<List<SimilarNodeVO>> querySimilarNodes(VectorSimilarityQueryParam param) {
        log.info("向量相似度查询 - 参数: {}", param);
        
        // 调用Service层执行向量查询
        List<Map<String, Object>> results = kgEnhancementService.querySimilarNodes(
            param.getQueryText(),
            param.getClassName(),
            param.getTopK() != null ? param.getTopK() : 10,
            param.getThreshold() != null ? param.getThreshold() : 0.8
        );

        // 转换为VO
        List<SimilarNodeVO> voList = results.stream()
            .map(result -> {
                SimilarNodeVO vo = new SimilarNodeVO();
                vo.setName((String) result.get("name"));
                vo.setDescription((String) result.get("description"));
                vo.setClassName((String) result.get("className"));
                Object scoreObj = result.get("score");
                if (scoreObj instanceof Number) {
                    vo.setScore(((Number) scoreObj).doubleValue());
                }
                return vo;
            })
            .collect(Collectors.toList());

        log.info("向量相似度查询完成，找到{}个相似节点", voList.size());
        return Result.success(voList);
            
    }

    @Override
    public Result<Void> reviewRelationshipInstances(ReviewRelationshipInstanceParam param) {
        log.info("审核关系实例 - 参数: {}", param);
        
        try {
            ReviewStatus reviewStatus = param.getReviewStatusEnum();
            
            // 1. 验证审核状态
            if (reviewStatus == null || reviewStatus == ReviewStatus.PENDING) {
                return Result.fail("审核状态必须为APPROVED（通过）或REJECTED（拒绝）");
            }
            
            // 2. 如果审核通过，先导入到图谱，再更新审核状态
            if (reviewStatus == ReviewStatus.APPROVED) {
                List<String> successIds = new ArrayList<>();
                
                for (String recordId : param.getRecordIds()) {
                    try {
                        // 查询记录详情
                        RelationshipGenerationRecordPO record = generationRecordService.getRelationshipRecordById(recordId);
                        if (record == null) {
                            log.warn("关系实例记录不存在: {}", recordId);
                            continue;
                        }
                        
                        // 解析properties
                        Map<String, String> properties = new HashMap<>();
                        if (record.getProperties() != null && !record.getProperties().isEmpty()) {
                            try {
                                properties = objectMapper.readValue(
                                    record.getProperties(), 
                                    new TypeReference<Map<String, String>>() {}
                                );
                            } catch (Exception e) {
                                log.warn("解析关系属性失败: {}", record.getProperties(), e);
                            }
                        }
                        
                        // 添加数据来源ID到属性中
                        if (record.getDataSourceId() != null) {
                            properties.put("dataSourceId", record.getDataSourceId());
                        }
                        
                        // 导入到Neo4j
                        neo4jHelper.importSingleRelationshipInstance(
                            record.getStartClass(),
                            record.getEndClass(),
                            record.getRelationshipType(),
                            record.getStartInstance(),
                            record.getEndInstance(),
                            properties
                        );
                        
                        successIds.add(recordId);
                        log.info("关系实例导入成功: {} -[{}]-> {}", 
                            record.getStartInstance(), record.getRelationshipType(), record.getEndInstance());
                        
                    } catch (Exception e) {
                        log.error("导入关系实例失败，recordId: {}", recordId, e);
                        // 导入失败就不更新审核状态，继续处理下一条
                    }
                }
                
                // 3. 只更新成功导入的记录的审核状态为通过
                if (!successIds.isEmpty()) {
                    int updatedCount = generationRecordService.batchReviewRelationshipRecords(
                        successIds,
                        ReviewStatus.APPROVED.getCode(),
                        param.getReviewer() != null ? param.getReviewer() : "系统",
                        param.getReviewComment()
                    );
                    
                    // 同时更新imported字段（保持数据一致性）
                    generationRecordService.batchUpdateRelationshipImportStatus(successIds, 1);
                    
                    log.info("审核通过并导入{}条关系实例", updatedCount);
                }
                
            } else {
                // 4. 审核拒绝，只更新审核状态，不导入
                int updatedCount = generationRecordService.batchReviewRelationshipRecords(
                    param.getRecordIds(),
                    ReviewStatus.REJECTED.getCode(),
                    param.getReviewer() != null ? param.getReviewer() : "系统",
                    param.getReviewComment()
                );
                log.info("已拒绝{}条关系实例", updatedCount);
            }
            
            return Result.success();
        } catch (Exception e) {
            log.error("审核关系实例失败", e);
            return Result.fail("审核失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<Void> updateGenerationRecordProperties(UpdateGenerationRecordPropertiesParam param) {
        log.info("更新生成记录属性 - recordId: {}", param.getRecordId());
        
        try {
            // 将properties转换为JSON字符串
            String propertiesJson = objectMapper.writeValueAsString(param.getProperties());
            
            // 更新记录
            int updatedCount = generationRecordService.updateRelationshipRecordProperties(
                param.getRecordId(), 
                propertiesJson
            );
            
            if (updatedCount > 0) {
                log.info("成功更新生成记录属性，recordId: {}", param.getRecordId());
                return Result.success();
            } else {
                return Result.fail("更新失败，记录不存在");
            }
        } catch (Exception e) {
            log.error("更新生成记录属性失败", e);
            return Result.fail("更新失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<BatchReviewSuggestionVO> singleReviewByAI(BatchReviewByAiParam param) {
        log.info("单个关系实例AI审核 - 记录ID: {}, 起始节点: {}, 目标节点: {}", 
            param.getRecordId(), param.getStartName(), param.getEndName());
        
        try {
            String startName;
            String endName;
            Map<String, Object> properties = new HashMap<>();
            String recordId = param.getRecordId();
            
            // 判断数据来源：有recordId从审核记录表查询，无recordId从图谱直接查询
            if (recordId != null && !recordId.isEmpty()) {
                // 从审核记录表查询
                RelationshipGenerationRecordPO record = generationRecordService.getRelationshipRecordById(recordId);
                if (record == null) {
                    return Result.fail("记录不存在");
                }
                startName = record.getStartInstance();
                endName = record.getEndInstance();
                
                // 解析properties
                if (record.getProperties() != null && !record.getProperties().isEmpty()) {
                    try {
                        properties = objectMapper.readValue(
                            record.getProperties(), 
                            new TypeReference<Map<String, Object>>() {}
                        );
                    } catch (Exception e) {
                        log.warn("解析关系属性失败: {}", record.getProperties(), e);
                    }
                }
            } else {
                // 从图谱直接查询
                if (param.getStartName() == null || param.getStartName().isEmpty() ||
                    param.getEndName() == null || param.getEndName().isEmpty()) {
                    return Result.fail("从图谱查询时，起始节点名称和目标节点名称不能为空");
                }
                startName = param.getStartName();
                endName = param.getEndName();
                
                // 从Neo4j查询关系属性
                try {
                    Map<String, Object> relationshipData = neo4jHelper.getRelationshipProperties(
                        param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                        startName, endName
                    );
                    if (relationshipData != null) {
                        properties = relationshipData;
                    }
                } catch (Exception e) {
                    log.warn("从图谱查询关系属性失败: {} -[{}]-> {}", startName, param.getRelationshipType(), endName, e);
                }
            }
            
            // 准备AI审核所需的数据
            Map<String, Object> recordMap = new HashMap<>();
            recordMap.put("recordId", recordId != null ? recordId : "graph-" + startName + "-" + endName);
            recordMap.put("startName", startName);
            recordMap.put("endName", endName);
            recordMap.put("properties", properties);
            
            // 调用AI模型进行单个审核
            List<Map<String, Object>> recordsList = new ArrayList<>();
            recordsList.add(recordMap);
            
            List<Map<String, Object>> aiResults = kgEnhancementService.batchReviewRelationshipInstances(
                param.getStartClass(),
                param.getEndClass(),
                param.getRelationshipType(),
                recordsList,
                param.getAdditionalPrompt()
            );
            
            if (aiResults.isEmpty()) {
                return Result.fail("AI审核失败，未返回结果");
            }
            
            // 转换为VO对象
            Map<String, Object> aiResult = aiResults.get(0);
            BatchReviewSuggestionVO suggestion = new BatchReviewSuggestionVO();
            suggestion.setRecordId(recordId);
            suggestion.setStartName(startName);
            suggestion.setEndName(endName);
            suggestion.setProperties(properties);
            
            // AI审核结果
            Object statusObj = aiResult.get("suggestedStatus");
            if (statusObj instanceof Integer) {
                suggestion.setSuggestedStatus((Integer) statusObj);
            } else if (statusObj instanceof Number) {
                suggestion.setSuggestedStatus(((Number) statusObj).intValue());
            } else if (statusObj instanceof String) {
                // 处理LLM可能返回字符串类型的情况（如 "1" 而非 1）
                try {
                    suggestion.setSuggestedStatus(Integer.parseInt((String) statusObj));
                } catch (NumberFormatException e) {
                    log.warn("无法解析suggestedStatus字符串: {}", statusObj);
                }
            }
            
            // 检查是否成功获取审核状态
            if (suggestion.getSuggestedStatus() == null) {
                log.error("AI审核结果中缺少有效的suggestedStatus，原始值: {}，类型: {}", 
                    statusObj, statusObj != null ? statusObj.getClass().getName() : "null");
                return Result.fail("AI审核失败，未返回有效的审核状态");
            }
            
            suggestion.setSuggestedComment((String) aiResult.get("suggestedComment"));
            suggestion.setReviewReason((String) aiResult.get("reviewReason"));
            
            // ============ 知识溯源集成 ============
            // 仅当AI审核通过且配置了自动联网搜索时，才进行知识溯源处理
            if (suggestion.getSuggestedStatus() == 1 && provenanceConfig.isAutoWebSearchEnabled()) {
                log.info("AI审核通过，开始检查知识溯源 - 实例: {} -[{}]-> {}", 
                    startName, param.getRelationshipType(), endName);
                
                // 检查是否已有关联的知识溯源记录
                boolean hasProvenance = knowledgeProvenanceService.hasRelationshipProvenance(
                    param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                    startName, endName);
                suggestion.setHasProvenance(hasProvenance);
                suggestion.setProvenanceCount(hasProvenance ? 
                    knowledgeProvenanceService.getRelationshipProvenanceCount(
                        param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                        startName, endName) : 0);
                
                // 如果没有关联的知识溯源记录，自动进行联网搜索
                if (!hasProvenance) {
                    log.info("当前关系实例没有关联知识库，开始联网搜索知识溯源");
                    
                    // 构建实例描述用于联网搜索
                    String instanceDesc = buildRelationshipInstanceDesc(
                        param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                        startName, endName, properties);
                    
                    // 执行联网搜索
                    List<KnowledgeProvenanceService.ProvenanceSearchResult> searchResults =
                        knowledgeProvenanceService.searchFromWeb(
                            com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceSourceMappingPO.TYPE_RELATIONSHIP, 
                            instanceDesc);
                    
                    // 转换搜索结果为VO
                    List<ProvenanceSearchResultVO> provenanceResultVOs = searchResults.stream()
                        .map(this::convertToSearchResultVO)
                        .collect(Collectors.toList());
                    suggestion.setProvenanceResults(provenanceResultVOs);
                    
                    // 筛选超过阈值的结果
                    java.math.BigDecimal threshold = provenanceConfig.getRelevanceThreshold();
                    List<KnowledgeProvenanceService.ProvenanceSearchResult> qualifiedResults =
                        searchResults.stream()
                            .filter(r -> r.getRelevanceScore() != null && r.getRelevanceScore().compareTo(threshold) >= 0)
                            .sorted((a, b) -> b.getRelevanceScore().compareTo(a.getRelevanceScore())) // 按相关度降序
                            .limit(provenanceConfig.getMaxAutoLinks()) // 取前N条
                            .collect(Collectors.toList());
                    
                    if (!qualifiedResults.isEmpty()) {
                        // 有符合条件的搜索结果，自动关联
                        List<String> autoLinkedIds = new ArrayList<>();
                        for (var result : qualifiedResults) {
                            try {
                                String mappingId = knowledgeProvenanceService.saveRelationshipProvenance(
                                    param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                                    startName, endName, result);
                                autoLinkedIds.add(mappingId);
                                log.info("自动关联知识溯源成功 - 映射ID: {}, 相关度: {}", 
                                    mappingId, result.getRelevanceScore());
                            } catch (Exception e) {
                                log.error("自动关联知识溯源失败", e);
                            }
                        }
                        suggestion.setAutoLinkedProvenanceIds(autoLinkedIds);
                        suggestion.setHasProvenance(true);
                        suggestion.setProvenanceCount(autoLinkedIds.size());
                        suggestion.setRejectedDueToNoProvenance(false);
                        
                        log.info("成功自动关联{}条知识溯源记录", autoLinkedIds.size());
                    } else {
                        // 没有找到符合条件的知识溯源，根据配置决定是否拒绝
                        if (provenanceConfig.isRejectWithoutProvenance()) {
                            suggestion.setSuggestedStatus(2); // 审核拒绝
                            suggestion.setRejectedDueToNoProvenance(true);
                            
                            // 更新审核理由
                            String originalReason = suggestion.getReviewReason();
                            String noProvenanceReason = "【知识溯源不通过】联网搜索未找到符合阈值(" + threshold + ")的相关知识依据";
                            if (searchResults.isEmpty()) {
                                noProvenanceReason = "【知识溯源不通过】联网搜索未找到任何相关知识依据";
                            }
                            suggestion.setReviewReason(noProvenanceReason + 
                                (originalReason != null ? "；原AI审核意见：" + originalReason : ""));
                            suggestion.setSuggestedComment("缺少知识溯源依据");
                            
                            log.info("因缺少知识溯源依据，审核结果变更为拒绝 - 实例: {} -[{}]-> {}", 
                                startName, param.getRelationshipType(), endName);
                        } else {
                            suggestion.setRejectedDueToNoProvenance(false);
                            log.info("未找到符合条件的知识溯源，但配置允许无溯源通过");
                        }
                    }
                } else {
                    suggestion.setRejectedDueToNoProvenance(false);
                    log.info("当前关系实例已有关联知识库，跳过联网搜索");
                }
            } else if (suggestion.getSuggestedStatus() == 1) {
                // AI审核通过但未启用自动联网搜索，也检查一下是否有关联
                boolean hasProvenance = knowledgeProvenanceService.hasRelationshipProvenance(
                    param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                    startName, endName);
                suggestion.setHasProvenance(hasProvenance);
                suggestion.setProvenanceCount(hasProvenance ? 
                    knowledgeProvenanceService.getRelationshipProvenanceCount(
                        param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                        startName, endName) : 0);
            }
            
            log.info("单个AI审核完成，起始节点: {}, 目标节点: {}, 审核状态: {}, 是否因无溯源拒绝: {}", 
                startName, endName, suggestion.getSuggestedStatus(), suggestion.getRejectedDueToNoProvenance());
            return Result.success(suggestion);
            
        } catch (Exception e) {
            log.error("单个AI审核失败", e);
            return Result.fail("AI审核失败: " + e.getMessage());
        }
    }
    
    /**
     * 构建关系实例描述，用于联网搜索知识溯源
     */
    private String buildRelationshipInstanceDesc(String startClass, String endClass, String relationshipType,
            String startName, String endName, Map<String, Object> properties) {
        StringBuilder desc = new StringBuilder();
        desc.append("在医学知识图谱中，");
        desc.append("【").append(startClass).append("】").append(startName);
        desc.append(" 与 ");
        desc.append("【").append(endClass).append("】").append(endName);
        desc.append(" 之间存在 【").append(relationshipType).append("】 的关系。");
        
        // 添加关系属性描述
        if (properties != null && !properties.isEmpty()) {
            desc.append("关系属性：");
            properties.forEach((key, value) -> {
                if (value != null && !key.equals("dataSourceId")) {
                    desc.append(key).append("=").append(value).append("；");
                }
            });
        }
        
        return desc.toString();
    }
    
    @Override
    public Result<Void> reviewNodeInstances(ReviewNodeInstanceParam param) {
        log.info("审核节点实例 - 参数: {}", param);
        
        try {
            ReviewStatus reviewStatus = param.getReviewStatusEnum();
            
            // 1. 验证审核状态
            if (reviewStatus == null || reviewStatus == ReviewStatus.PENDING) {
                return Result.fail("审核状态必须为APPROVED（通过）或REJECTED（拒绝）");
            }
            
            // 2. 如果审核通过，先导入到图谱，再更新审核状态
            if (reviewStatus == ReviewStatus.APPROVED) {
                List<String> successIds = new ArrayList<>();
                
                for (String recordId : param.getRecordIds()) {
                    try {
                        // 查询记录详情
                        InstanceGenerationRecordPO record = generationRecordService.getInstanceRecordById(recordId);
                        if (record == null) {
                            log.warn("节点实例记录不存在: {}", recordId);
                            continue;
                        }
                        
                        // 构建实例数据Map
                        Map<String, String> instanceData = new HashMap<>();
                        instanceData.put("name", record.getInstanceName());
                        if (record.getDescription() != null && !record.getDescription().isEmpty()) {
                            instanceData.put("description", record.getDescription());
                        }
                        
                        // 解析并添加其他属性
                        if (record.getProperties() != null && !record.getProperties().isEmpty()) {
                            try {
                                Map<String, String> properties = objectMapper.readValue(
                                    record.getProperties(), 
                                    new TypeReference<Map<String, String>>() {}
                                );
                                instanceData.putAll(properties);
                            } catch (Exception e) {
                                log.warn("解析节点实例属性失败: {}", record.getProperties(), e);
                            }
                        }
                        
                        // 添加数据来源ID
                        if (record.getDataSourceId() != null) {
                            instanceData.put("dataSourceId", record.getDataSourceId());
                        }
                        
                        // 导入到Neo4j
                        neo4jHelper.importSingleInstance(
                            record.getClassName(),
                            instanceData
                        );
                        
                        successIds.add(recordId);
                        log.info("节点实例导入成功: {} [{}]",
                            record.getClassName(), record.getInstanceName());
                        
                    } catch (Exception e) {
                        log.error("导入节点实例失败，recordId: {}", recordId, e);
                    }
                }
                
                // 批量更新导入状态
                if (!successIds.isEmpty()) {
                    generationRecordService.batchUpdateInstanceImportStatus(successIds, 1);
                }
            }
            
            // 3. 批量更新审核状态
            int updatedCount = generationRecordService.batchReviewInstanceRecords(
                param.getRecordIds(),
                reviewStatus.getCode(),
                param.getReviewer(),
                param.getReviewComment()
            );
            
            if (updatedCount > 0) {
                log.info("成功审核{}条节点实例记录", updatedCount);
                return Result.success();
            } else {
                return Result.fail("审核失败，记录不存在或已审核");
            }
            
        } catch (Exception e) {
            log.error("审核节点实例失败", e);
            return Result.fail("审核失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<Void> updateNodeGenerationRecordProperties(UpdateNodeGenerationRecordPropertiesParam param) {
        log.info("更新节点生成记录属性 - recordId: {}", param.getRecordId());
        
        try {
            // 将properties转换为JSON字符串
            String propertiesJson = objectMapper.writeValueAsString(param.getProperties());
            
            // 更新数据库
            int updatedCount = generationRecordService.updateInstanceRecordProperties(
                param.getRecordId(), 
                propertiesJson
            );
            
            if (updatedCount > 0) {
                log.info("成功更新节点生成记录属性，recordId: {}", param.getRecordId());
                return Result.success();
            } else {
                return Result.fail("更新失败，记录不存在");
            }
        } catch (Exception e) {
            log.error("更新节点生成记录属性失败", e);
            return Result.fail("更新失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<NodeBatchReviewSuggestionVO> singleNodeReviewByAI(NodeBatchReviewByAiParam param) {
        log.info("单个节点实例AI审核 - 记录ID: {}, 实例名称: {}", param.getRecordId(), param.getInstanceName());
        
        try {
            String instanceName;
            String description = null;
            Map<String, Object> properties = new HashMap<>();
            String recordId = param.getRecordId();
            
            // 判断数据来源：有recordId从审核记录表查询，无recordId从图谱直接查询
            if (recordId != null && !recordId.isEmpty()) {
                // 从审核记录表查询
                InstanceGenerationRecordPO record = generationRecordService.getInstanceRecordById(recordId);
                if (record == null) {
                    return Result.fail("记录不存在");
                }
                instanceName = record.getInstanceName();
                description = record.getDescription();
                
                // 解析properties
                if (record.getProperties() != null && !record.getProperties().isEmpty()) {
                    try {
                        properties = objectMapper.readValue(
                            record.getProperties(), 
                            new TypeReference<Map<String, Object>>() {}
                        );
                    } catch (Exception e) {
                        log.warn("解析节点实例属性失败: {}", record.getProperties(), e);
                    }
                }
            } else {
                // 从图谱直接查询
                if (param.getInstanceName() == null || param.getInstanceName().isEmpty()) {
                    return Result.fail("从图谱查询时，实例名称不能为空");
                }
                instanceName = param.getInstanceName();
                
                // 从Neo4j查询节点属性
                try {
                    Map<String, Object> nodeData = neo4jHelper.getNodeProperties(param.getClassName(), instanceName);
                    if (nodeData != null) {
                        properties = nodeData;
                        // 尝试获取description
                        if (properties.containsKey("description")) {
                            description = String.valueOf(properties.get("description"));
                        }
                    }
                } catch (Exception e) {
                    log.warn("从图谱查询节点属性失败: {}", instanceName, e);
                }
            }
            
            // 准备AI审核所需的数据
            Map<String, Object> recordMap = new HashMap<>();
            recordMap.put("recordId", recordId != null ? recordId : "graph-" + instanceName);
            recordMap.put("instanceName", instanceName);
            recordMap.put("description", description);
            recordMap.put("properties", properties);
            
            // 调用AI模型进行单个审核
            List<Map<String, Object>> recordsList = new ArrayList<>();
            recordsList.add(recordMap);
            
            List<Map<String, Object>> aiResults = kgEnhancementService.batchReviewNodeInstances(
                param.getClassName(),
                recordsList,
                param.getAdditionalPrompt()
            );
            
            if (aiResults.isEmpty()) {
                return Result.fail("AI审核失败，未返回结果");
            }
            
            // 转换为VO对象
            Map<String, Object> aiResult = aiResults.get(0);
            NodeBatchReviewSuggestionVO suggestion = new NodeBatchReviewSuggestionVO();
            suggestion.setRecordId(recordId);
            suggestion.setInstanceName(instanceName);
            suggestion.setDescription(description);
            suggestion.setProperties(properties);
            
            // AI审核结果
            Object statusObj = aiResult.get("suggestedStatus");
            if (statusObj instanceof Integer) {
                suggestion.setSuggestedStatus((Integer) statusObj);
            } else if (statusObj instanceof Number) {
                suggestion.setSuggestedStatus(((Number) statusObj).intValue());
            } else if (statusObj instanceof String) {
                // 处理LLM可能返回字符串类型的情况（如 "1" 而非 1）
                try {
                    suggestion.setSuggestedStatus(Integer.parseInt((String) statusObj));
                } catch (NumberFormatException e) {
                    log.warn("无法解析suggestedStatus字符串: {}", statusObj);
                }
            }
            
            // 检查是否成功获取审核状态
            if (suggestion.getSuggestedStatus() == null) {
                log.error("AI审核结果中缺少有效的suggestedStatus，原始值: {}，类型: {}", 
                    statusObj, statusObj != null ? statusObj.getClass().getName() : "null");
                return Result.fail("AI审核失败，未返回有效的审核状态");
            }
            
            suggestion.setSuggestedComment((String) aiResult.get("suggestedComment"));
            suggestion.setReviewReason((String) aiResult.get("reviewReason"));
            
            log.info("单个AI审核完成，实例名称: {}, 审核状态: {}", instanceName, suggestion.getSuggestedStatus());
            return Result.success(suggestion);
            
        } catch (Exception e) {
            log.error("单个AI审核失败", e);
            return Result.fail("AI审核失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<InstanceVO> updateNodeInstanceProperties(UpdateNodeInstancePropertiesParam param) {
        log.info("更新节点实例属性 - className: {}, instanceName: {}", 
            param.getClassName(), param.getInstanceName());
        
        try {
            // 转换properties为Map<String, String>
            Map<String, String> properties = new HashMap<>();
            for (Map.Entry<String, Object> entry : param.getProperties().entrySet()) {
                properties.put(entry.getKey(), entry.getValue() != null ? entry.getValue().toString() : null);
            }
            
            // 使用knowledgeGraphOps更新Neo4j中的节点属性
            String labelWithNamespace = neo4jHelper.getLabelWithNamespace(param.getClassName());
            StringBuilder cypher = new StringBuilder("MATCH (n:`" + labelWithNamespace + "` {name: $name}) SET ");
            
            Map<String, Object> params = new HashMap<>();
            params.put("name", param.getInstanceName());
            
            int propIndex = 0;
            for (Map.Entry<String, String> entry : properties.entrySet()) {
                if (propIndex > 0) {
                    cypher.append(", ");
                }
                String propKey = "prop" + propIndex;
                cypher.append("n.`").append(entry.getKey()).append("` = $").append(propKey);
                params.put(propKey, entry.getValue());
                propIndex++;
            }
            
            cypher.append(" RETURN n");
            
            List<WriteOperation> operations = new ArrayList<>();
            operations.add(new WriteOperation(cypher.toString(), params));
            int result = knowledgeGraphOps.executeBatchWrite(operations);
            
            if (result > 0) {
                // 构建返回VO
                InstanceVO vo = new InstanceVO();
                vo.setClassName(param.getClassName());
                vo.setName(param.getInstanceName());
                
                log.info("成功更新节点实例属性");
                return Result.success(vo);
            } else {
                return Result.fail("更新失败，节点不存在");
            }
            
        } catch (Exception e) {
            log.error("更新节点实例属性失败", e);
            return Result.fail("更新失败: " + e.getMessage());
        }
    }

    @Override
    public Result<DeletionResultVO> deleteGenerationRecord(DeleteGenerationRecordParam param) {
        log.info("删除生成记录 - 参数: {}", param);
        
        try {
            DeletionResultVO vo = new DeletionResultVO();
            vo.setSuccess(true);
            
            String recordType = param.getRecordType();
            boolean isRelationship = "relationship".equalsIgnoreCase(recordType);
            
            // 1. 查询记录，判断是否已导入图谱
            boolean needDeleteFromGraph = false;
            if (isRelationship) {
                RelationshipGenerationRecordPO record = generationRecordService.getRelationshipRecordById(param.getRecordId());
                if (record == null) {
                    return Result.fail("关系记录不存在: " + param.getRecordId());
                }
                // 如果已审核通过（imported=1），需要从图谱删除
                needDeleteFromGraph = record.getImported() != null && record.getImported() == 1;
                vo.setTargetName(record.getStartInstance() + " -[" + record.getRelationshipType() + "]-> " + record.getEndInstance());
                vo.setDeletionType("relationship_generation_record");
                
                // 保存记录信息用于删除图谱数据
                if (needDeleteFromGraph && Boolean.TRUE.equals(param.getDeleteFromGraph())) {
                    param.setStartClass(record.getStartClass());
                    param.setEndClass(record.getEndClass());
                    param.setRelationshipType(record.getRelationshipType());
                    param.setStartInstanceName(record.getStartInstance());
                    param.setEndInstanceName(record.getEndInstance());
                }
            } else {
                InstanceGenerationRecordPO record = generationRecordService.getInstanceRecordById(param.getRecordId());
                if (record == null) {
                    return Result.fail("实例记录不存在: " + param.getRecordId());
                }
                // 如果已审核通过（imported=1），需要从图谱删除
                needDeleteFromGraph = record.getImported() != null && record.getImported() == 1;
                vo.setTargetName(record.getInstanceName());
                vo.setDeletionType("instance_generation_record");
                
                // 保存记录信息用于删除图谱数据
                if (needDeleteFromGraph && Boolean.TRUE.equals(param.getDeleteFromGraph())) {
                    param.setClassName(record.getClassName());
                    param.setInstanceName(record.getInstanceName());
                }
            }
            
            // 2. 如果需要从图谱删除且用户选择删除图谱数据
            int deletedFromGraph = 0;
            if (needDeleteFromGraph && Boolean.TRUE.equals(param.getDeleteFromGraph())) {
                try {
                    if (isRelationship) {
                        Map<String, Object> deleteResult = neo4jHelper.deleteRelationshipInstance(
                            param.getStartClass(),
                            param.getEndClass(),
                            param.getRelationshipType(),
                            param.getStartInstanceName(),
                            param.getEndInstanceName()
                        );
                        deletedFromGraph = (Integer) deleteResult.getOrDefault("deletedRelationships", 0);
                        log.info("从图谱删除关系实例: {}", deletedFromGraph);
                    } else {
                        Map<String, Object> deleteResult = neo4jHelper.deleteInstance(
                            param.getClassName(),
                            param.getInstanceName(),
                            true // 级联删除
                        );
                        deletedFromGraph = (Integer) deleteResult.getOrDefault("deletedInstances", 0);
                        log.info("从图谱删除节点实例: {}", deletedFromGraph);
                    }
                } catch (Exception e) {
                    log.warn("从图谱删除数据失败，继续删除generation_record记录: {}", e.getMessage());
                }
            }
            
            // 3. 删除 generation_record 记录
            int deletedRecords;
            if (isRelationship) {
                deletedRecords = generationRecordService.deleteRelationshipRecordById(param.getRecordId());
            } else {
                deletedRecords = generationRecordService.deleteInstanceRecordById(param.getRecordId());
            }
            
            if (deletedRecords > 0) {
                vo.setDeletedInstances(deletedRecords);
                vo.setDeletedRelationships(deletedFromGraph);
                vo.setMessage("删除成功" + (needDeleteFromGraph && deletedFromGraph > 0 ? "，同时从图谱中删除了数据" : ""));
                return Result.success(vo);
            } else {
                return Result.fail("删除失败，记录不存在或已被删除");
            }
            
        } catch (Exception e) {
            log.error("删除生成记录失败", e);
            return Result.fail("删除失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Void> saveGraphLayout(SaveGraphLayoutParam param) {
        log.info("保存图谱布局 - 命名空间: {}", param.getNamespaceName());
        
        try {
            // 1. 查询命名空间
            NamespacePO namespace = namespaceMapper.selectByName(param.getNamespaceName());
            if (namespace == null) {
                return Result.fail("命名空间不存在: " + param.getNamespaceName());
            }
            
            // 2. 将位置信息转换为JSON
            String layoutDataJson = objectMapper.writeValueAsString(param.getPositions());
            
            // 3. 查询是否已有布局记录
            GraphLayoutPO existingLayout = graphLayoutMapper.selectByNamespaceId(namespace.getId());
            
            LocalDateTime now = LocalDateTime.now();
            
            if (existingLayout != null) {
                // 更新现有记录
                existingLayout.setLayoutData(layoutDataJson);
                existingLayout.setGmtModified(now);
                graphLayoutMapper.updateById(existingLayout);
                log.info("更新图谱布局成功 - 命名空间: {}", param.getNamespaceName());
            } else {
                // 创建新记录
                GraphLayoutPO newLayout = GraphLayoutPO.builder()
                        .id(IdGeneratorUtils.getUlid())
                        .namespaceId(namespace.getId())
                        .layoutData(layoutDataJson)
                        .gmtCreated(now)
                        .gmtModified(now)
                        .gmtDeleted(LocalDateTime.of(9999, 12, 31, 23, 59, 59))
                        .isDeleted(0)
                        .build();
                graphLayoutMapper.insert(newLayout);
                log.info("创建图谱布局成功 - 命名空间: {}", param.getNamespaceName());
            }
            
            return Result.success();
            
        } catch (Exception e) {
            log.error("保存图谱布局失败", e);
            return Result.fail("保存失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<GraphLayoutVO> getGraphLayout(GetGraphLayoutParam param) {
        log.info("获取图谱布局 - 命名空间: {}", param.getNamespaceName());
        
        try {
            // 1. 查询命名空间
            NamespacePO namespace = namespaceMapper.selectByName(param.getNamespaceName());
            if (namespace == null) {
                // 命名空间不存在时返回空布局而不是报错
                GraphLayoutVO emptyLayout = new GraphLayoutVO();
                emptyLayout.setNamespaceName(param.getNamespaceName());
                emptyLayout.setPositions(new HashMap<>());
                return Result.success(emptyLayout);
            }
            
            // 2. 查询布局记录
            GraphLayoutPO layout = graphLayoutMapper.selectByNamespaceId(namespace.getId());
            
            GraphLayoutVO vo = new GraphLayoutVO();
            vo.setNamespaceName(param.getNamespaceName());
            
            if (layout != null && layout.getLayoutData() != null) {
                // 解析布局数据
                Map<String, GraphLayoutVO.Position> positions = objectMapper.readValue(
                    layout.getLayoutData(),
                    new TypeReference<Map<String, GraphLayoutVO.Position>>() {}
                );
                vo.setPositions(positions);
                log.info("获取图谱布局成功 - 命名空间: {}, 节点数: {}", param.getNamespaceName(), positions.size());
            } else {
                vo.setPositions(new HashMap<>());
                log.info("命名空间没有保存的布局: {}", param.getNamespaceName());
            }
            
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("获取图谱布局失败", e);
            return Result.fail("获取失败: " + e.getMessage());
        }
    }
    
    // ============ 知识溯源相关实现 ============
    
    @Resource
    private KnowledgeProvenanceService knowledgeProvenanceService;
    
    @Resource
    private ProvenanceConfig provenanceConfig;
    
    @Override
    public Result<List<ProvenanceSearchResultVO>> searchProvenanceFromFile(SearchProvenanceFromFileParam param) {
        log.info("从文件中搜索知识溯源依据 - 实例类型: {}, 实例描述: {}", param.getInstanceType(), param.getInstanceDesc());
        
        try {
            List<KnowledgeProvenanceService.ProvenanceSearchResult> results =
                knowledgeProvenanceService.searchFromFile(
                    param.getInstanceType(),
                    param.getInstanceDesc(),
                    param.getFileContent(),
                    param.getFileName()
                );
            
            List<ProvenanceSearchResultVO> voList = results.stream()
                .map(this::convertToSearchResultVO)
                .collect(Collectors.toList());
            
            return Result.success(voList);
            
        } catch (Exception e) {
            log.error("从文件搜索知识溯源依据失败", e);
            return Result.fail("搜索失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<List<ProvenanceSearchResultVO>> searchProvenanceFromWeb(SearchProvenanceFromWebParam param) {
        log.info("联网搜索知识溯源依据 - 实例类型: {}, 实例描述: {}", param.getInstanceType(), param.getInstanceDesc());
        
        try {
            List<KnowledgeProvenanceService.ProvenanceSearchResult> results =
                knowledgeProvenanceService.searchFromWeb(
                    param.getInstanceType(),
                    param.getInstanceDesc()
                );
            
            List<ProvenanceSearchResultVO> voList = results.stream()
                .map(this::convertToSearchResultVO)
                .collect(Collectors.toList());
            
            return Result.success(voList);
            
        } catch (Exception e) {
            log.error("联网搜索知识溯源依据失败", e);
            return Result.fail("搜索失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<String> saveProvenance(SaveProvenanceParam param) {
        log.info("保存知识溯源记录 - 实例类型: {}", param.getInstanceType());
        
        try {
            // 构建搜索结果对象
            KnowledgeProvenanceService.ProvenanceSearchResult searchResult =
                new KnowledgeProvenanceService.ProvenanceSearchResult();
            searchResult.setContent(param.getContent());
            searchResult.setSummary(param.getSummary());
            searchResult.setSearchType(param.getSearchType());
            searchResult.setRelevanceScore(param.getRelevanceScore());
            searchResult.setSourceName(param.getSourceName());
            searchResult.setSourceUrl(param.getSourceUrl());
            
            String mappingId;
            if ("node".equals(param.getInstanceType())) {
                mappingId = knowledgeProvenanceService.saveNodeProvenance(
                    param.getClassName(),
                    param.getInstanceName(),
                    searchResult
                );
            } else {
                mappingId = knowledgeProvenanceService.saveRelationshipProvenance(
                    param.getStartClass(),
                    param.getEndClass(),
                    param.getRelationshipType(),
                    param.getStartInstance(),
                    param.getEndInstance(),
                    searchResult
                );
            }
            
            return Result.success(mappingId);
            
        } catch (Exception e) {
            log.error("保存知识溯源记录失败", e);
            return Result.fail("保存失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<List<ProvenanceRecordVO>> queryProvenance(QueryProvenanceParam param) {
        log.info("查询知识溯源记录 - 实例类型: {}", param.getInstanceType());
        
        try {
            List<KnowledgeProvenanceService.ProvenanceRecord> records;
            
            if ("node".equals(param.getInstanceType())) {
                records = knowledgeProvenanceService.getNodeProvenanceRecords(
                    param.getClassName(),
                    param.getInstanceName()
                );
            } else {
                records = knowledgeProvenanceService.getRelationshipProvenanceRecords(
                    param.getStartClass(),
                    param.getEndClass(),
                    param.getRelationshipType(),
                    param.getStartInstance(),
                    param.getEndInstance()
                );
            }
            
            List<ProvenanceRecordVO> voList = records.stream()
                .map(this::convertToRecordVO)
                .collect(Collectors.toList());
            
            return Result.success(voList);
            
        } catch (Exception e) {
            log.error("查询知识溯源记录失败", e);
            return Result.fail("查询失败: " + e.getMessage());
        }
    }
    
    @Override
    public Result<Boolean> deleteProvenance(DeleteProvenanceParam param) {
        log.info("删除知识溯源记录 - 映射ID: {}", param.getMappingId());
        
        try {
            boolean success = knowledgeProvenanceService.deleteProvenance(param.getMappingId());
            return Result.success(success);
            
        } catch (Exception e) {
            log.error("删除知识溯源记录失败", e);
            return Result.fail("删除失败: " + e.getMessage());
        }
    }
    
    private ProvenanceSearchResultVO convertToSearchResultVO(
            KnowledgeProvenanceService.ProvenanceSearchResult result) {
        ProvenanceSearchResultVO vo = new ProvenanceSearchResultVO();
        vo.setContent(result.getContent());
        vo.setSummary(result.getSummary());
        vo.setSearchType(result.getSearchType());
        vo.setRelevanceScore(result.getRelevanceScore());
        vo.setSourceName(result.getSourceName());
        vo.setSourceUrl(result.getSourceUrl());
        return vo;
    }
    
    private ProvenanceRecordVO convertToRecordVO(
            KnowledgeProvenanceService.ProvenanceRecord record) {
        ProvenanceRecordVO vo = new ProvenanceRecordVO();
        vo.setMappingId(record.getMappingId());
        vo.setEvidenceSummary(record.getEvidenceSummary());
        vo.setEvidenceContent(record.getEvidenceContent());
        vo.setSearchType(record.getSearchType());
        vo.setRelevanceScore(record.getRelevanceScore());
        vo.setGmtCreated(record.getGmtCreated());
        vo.setSourceId(record.getSourceId());
        vo.setSourceName(record.getSourceName());
        vo.setSourceType(record.getSourceType());
        vo.setSourceUrl(record.getSourceUrl());
        return vo;
    }
    
    @Override
    public Result<MigrationResultVO> migrateRelationshipWeight(MigrateWeightParam param) {
        log.info("开始迁移关系权重 - 参数: {}", param);
        
        try {
            // 验证命名空间参数
            if (param.getNamespaceName() == null || param.getNamespaceName().isEmpty()) {
                return Result.fail("命名空间名称不能为空");
            }
            
            int totalCount = 0;
            int migratedCount = 0;
            int skippedCount = 0;
            int failedCount = 0;
            
            boolean forceOverwrite = param.getForceOverwrite() != null && param.getForceOverwrite();
            String namespacePrefix = param.getNamespaceName() + "_";
            
            // 构建Cypher查询：查找指定命名空间下所有需要迁移的关系
            // 通过检查节点标签是否以命名空间前缀开头来过滤
            StringBuilder cypherBuilder = new StringBuilder();
            cypherBuilder.append("MATCH (a)-[r]->(b) ");
            cypherBuilder.append("WHERE any(label IN labels(a) WHERE label STARTS WITH $namespacePrefix) ");
            cypherBuilder.append("AND any(label IN labels(b) WHERE label STARTS WITH $namespacePrefix) ");
            
            if (!forceOverwrite) {
                cypherBuilder.append("AND r.weight IS NULL ");
            }
            
            if (param.getRelationshipType() != null && !param.getRelationshipType().isEmpty()) {
                cypherBuilder.append("AND type(r) = $relType ");
            }
            
            cypherBuilder.append("RETURN id(r) as relId, type(r) as relType, ");
            cypherBuilder.append("r.prevalence as prevalence, ");
            cypherBuilder.append("a.name as startName, b.name as endName");
            
            // 构建查询参数
            Map<String, Object> queryParams = new HashMap<>();
            queryParams.put("namespacePrefix", namespacePrefix);
            if (param.getRelationshipType() != null && !param.getRelationshipType().isEmpty()) {
                queryParams.put("relType", param.getRelationshipType());
            }
            
            List<Map<String, Object>> relationships = knowledgeGraphOps.executeQuery(cypherBuilder.toString(), queryParams);
            totalCount = relationships.size();
            log.info("找到{}个需要迁移权重的关系（命名空间: {}）", totalCount, param.getNamespaceName());
            
            // 批量更新权重
            for (Map<String, Object> rel : relationships) {
                try {
                    Object prevalenceObj = rel.get("prevalence");
                    
                    // 直接使用prevalence作为weight，如果没有prevalence则设置为1
                    double weight = parseDouble(prevalenceObj, 1.0);
                    
                    // 更新关系权重
                    Object relIdObj = rel.get("relId");
                    String updateCypher = "MATCH ()-[r]->() WHERE id(r) = $relId SET r.weight = $weight RETURN count(r) as updated";
                    Map<String, Object> updateParams = new HashMap<>();
                    updateParams.put("relId", relIdObj);
                    updateParams.put("weight", String.valueOf(weight));
                    
                    List<Map<String, Object>> updateResult = knowledgeGraphOps.executeQuery(updateCypher, updateParams);
                    
                    if (!updateResult.isEmpty() && ((Number) updateResult.get(0).get("updated")).intValue() > 0) {
                        migratedCount++;
                        log.debug("成功迁移关系权重: {} -[{}]-> {}, weight={}", 
                            rel.get("startName"), rel.get("relType"), rel.get("endName"), weight);
                    } else {
                        failedCount++;
                    }
                    
                } catch (Exception e) {
                    log.warn("迁移单个关系权重失败: {}", rel, e);
                    failedCount++;
                }
            }
            
            MigrationResultVO result = MigrationResultVO.builder()
                .success(true)
                .totalCount(totalCount)
                .migratedCount(migratedCount)
                .skippedCount(skippedCount)
                .failedCount(failedCount)
                .message(String.format("迁移完成：共%d个关系，成功迁移%d个，跳过%d个，失败%d个", 
                    totalCount, migratedCount, skippedCount, failedCount))
                .build();
            
            log.info("关系权重迁移完成: {}", result.getMessage());
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("迁移关系权重失败", e);
            return Result.fail("迁移失败: " + e.getMessage());
        }
    }
    
    /**
     * 解析double值
     */
    private double parseDouble(Object obj, double defaultValue) {
        if (obj == null) {
            return defaultValue;
        }
        if (obj instanceof Number) {
            return ((Number) obj).doubleValue();
        }
        try {
            return Double.parseDouble(obj.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
    
    @Override
    public Result<BatchProvenanceResultVO> batchProvenance(BatchProvenanceParam param) {
        log.info("批量知识溯源 - 起始类: {}, 目标类: {}, 关系类型: {}", 
            param.getStartClass(), param.getEndClass(), param.getRelationshipType());
        
        try {
            List<BatchProvenanceParam.RelationshipInstanceRef> instancesToProcess;
            
            // 如果没有指定实例列表，则查询该关系类型下所有实例
            if (param.getInstances() == null || param.getInstances().isEmpty()) {
                // 查询所有关系实例
                QueryRelationshipInstancesParam queryParam = new QueryRelationshipInstancesParam();
                queryParam.setStartClass(param.getStartClass());
                queryParam.setEndClass(param.getEndClass());
                queryParam.setRelationshipType(param.getRelationshipType());
                
                Result<List<RelationshipInstanceVO>> queryResult = getRelationshipInstances(queryParam);
                if (!queryResult.getSuccess() || queryResult.getData() == null) {
                    return Result.fail("查询关系实例失败: " + queryResult.getMessage());
                }
                
                // 转换为实例引用列表
                instancesToProcess = queryResult.getData().stream()
                    .map(vo -> {
                        BatchProvenanceParam.RelationshipInstanceRef ref = new BatchProvenanceParam.RelationshipInstanceRef();
                        ref.setStartInstance(vo.getStartName());
                        ref.setEndInstance(vo.getEndName());
                        return ref;
                    })
                    .collect(Collectors.toList());
            } else {
                instancesToProcess = param.getInstances();
            }
            
            int totalCount = instancesToProcess.size();
            int successCount = 0;
            int skippedCount = 0;
            int failedCount = 0;
            List<BatchProvenanceResultVO.ProvenanceItemResult> details = new ArrayList<>();
            
            boolean skipExisting = param.getSkipExisting() == null || param.getSkipExisting();
            
            for (BatchProvenanceParam.RelationshipInstanceRef instanceRef : instancesToProcess) {
                String startInstance = instanceRef.getStartInstance();
                String endInstance = instanceRef.getEndInstance();
                
                try {
                    // 检查是否已有溯源记录
                    boolean hasProvenance = knowledgeProvenanceService.hasRelationshipProvenance(
                        param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                        startInstance, endInstance);
                    
                    if (hasProvenance && skipExisting) {
                        // 跳过已有溯源的记录
                        int existingCount = knowledgeProvenanceService.getRelationshipProvenanceCount(
                            param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                            startInstance, endInstance);
                        
                        skippedCount++;
                        details.add(BatchProvenanceResultVO.ProvenanceItemResult.builder()
                            .startInstance(startInstance)
                            .endInstance(endInstance)
                            .status("skipped")
                            .message("已有" + existingCount + "条溯源记录")
                            .foundCount(existingCount)
                            .build());
                        
                        log.debug("跳过已有溯源的实例: {} -[{}]-> {}", 
                            startInstance, param.getRelationshipType(), endInstance);
                        continue;
                    }
                    
                    // 构建实例描述用于联网搜索
                    String instanceDesc = buildRelationshipInstanceDesc(
                        param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                        startInstance, endInstance, null);
                    
                    // 执行联网搜索
                    List<KnowledgeProvenanceService.ProvenanceSearchResult> searchResults =
                        knowledgeProvenanceService.searchFromWeb(
                            com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceSourceMappingPO.TYPE_RELATIONSHIP, 
                            instanceDesc);
                    
                    if (searchResults == null || searchResults.isEmpty()) {
                        // 没有找到相关依据
                        failedCount++;
                        details.add(BatchProvenanceResultVO.ProvenanceItemResult.builder()
                            .startInstance(startInstance)
                            .endInstance(endInstance)
                            .status("failed")
                            .message("未找到相关知识依据")
                            .foundCount(0)
                            .build());
                        
                        log.info("未找到相关依据: {} -[{}]-> {}", 
                            startInstance, param.getRelationshipType(), endInstance);
                        continue;
                    }
                    
                    // 筛选超过阈值的结果
                    java.math.BigDecimal threshold = provenanceConfig.getRelevanceThreshold();
                    List<KnowledgeProvenanceService.ProvenanceSearchResult> qualifiedResults =
                        searchResults.stream()
                            .filter(r -> r.getRelevanceScore() != null && r.getRelevanceScore().compareTo(threshold) >= 0)
                            .sorted((a, b) -> b.getRelevanceScore().compareTo(a.getRelevanceScore()))
                            .limit(provenanceConfig.getMaxAutoLinks())
                            .collect(Collectors.toList());
                    
                    if (qualifiedResults.isEmpty()) {
                        // 没有符合阈值的结果
                        failedCount++;
                        details.add(BatchProvenanceResultVO.ProvenanceItemResult.builder()
                            .startInstance(startInstance)
                            .endInstance(endInstance)
                            .status("failed")
                            .message("找到" + searchResults.size() + "条依据，但无符合阈值(" + threshold + ")的结果")
                            .foundCount(searchResults.size())
                            .build());
                        
                        log.info("无符合阈值的依据: {} -[{}]-> {}, 找到{}条, 阈值{}", 
                            startInstance, param.getRelationshipType(), endInstance, searchResults.size(), threshold);
                        continue;
                    }
                    
                    // 保存溯源记录
                    List<String> savedIds = new ArrayList<>();
                    for (var result : qualifiedResults) {
                        try {
                            String mappingId = knowledgeProvenanceService.saveRelationshipProvenance(
                                param.getStartClass(), param.getEndClass(), param.getRelationshipType(),
                                startInstance, endInstance, result);
                            savedIds.add(mappingId);
                        } catch (Exception e) {
                            log.error("保存溯源记录失败: {} -[{}]-> {}", 
                                startInstance, param.getRelationshipType(), endInstance, e);
                        }
                    }
                    
                    if (!savedIds.isEmpty()) {
                        successCount++;
                        details.add(BatchProvenanceResultVO.ProvenanceItemResult.builder()
                            .startInstance(startInstance)
                            .endInstance(endInstance)
                            .status("success")
                            .message("成功关联" + savedIds.size() + "条知识来源")
                            .provenanceIds(savedIds)
                            .foundCount(qualifiedResults.size())
                            .build());
                        
                        log.info("成功关联溯源: {} -[{}]-> {}, 关联{}条", 
                            startInstance, param.getRelationshipType(), endInstance, savedIds.size());
                    } else {
                        failedCount++;
                        details.add(BatchProvenanceResultVO.ProvenanceItemResult.builder()
                            .startInstance(startInstance)
                            .endInstance(endInstance)
                            .status("failed")
                            .message("保存溯源记录失败")
                            .foundCount(qualifiedResults.size())
                            .build());
                    }
                    
                } catch (Exception e) {
                    failedCount++;
                    details.add(BatchProvenanceResultVO.ProvenanceItemResult.builder()
                        .startInstance(startInstance)
                        .endInstance(endInstance)
                        .status("failed")
                        .message("处理异常: " + e.getMessage())
                        .build());
                    
                    log.error("处理实例溯源异常: {} -[{}]-> {}", 
                        startInstance, param.getRelationshipType(), endInstance, e);
                }
            }
            
            BatchProvenanceResultVO result = BatchProvenanceResultVO.builder()
                .success(true)
                .totalCount(totalCount)
                .successCount(successCount)
                .skippedCount(skippedCount)
                .failedCount(failedCount)
                .message(String.format("批量溯源完成：共%d个实例，成功%d个，跳过%d个，失败%d个", 
                    totalCount, successCount, skippedCount, failedCount))
                .details(details)
                .build();
            
            log.info("批量知识溯源完成: {}", result.getMessage());
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("批量知识溯源失败", e);
            return Result.fail("批量溯源失败: " + e.getMessage());
        }
    }

}

