package com.mufeng.agenthub.biz.service.knowledgegraphschema.helper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.InstanceData;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.RelationshipData;
import com.mufeng.agenthub.biz.service.hmschemegraph.GenerationRecordService;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceGenerationRecordPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipGenerationRecordPO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 生成记录存储服务 - 负责将生成的实例和关系保存到数据库
 *
 * @author System
 * @since 2025-10-08
 */
@Slf4j
@Service
public class GenerationRecordHelper {
    
    @Resource
    private GenerationRecordService generationRecordService;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    
    /**
     * 保存实例到数据库
     * 
     * @param instances 实例列表
     * @param className 类名
     * @return 批次号
     */
    public String saveInstances(List<InstanceData> instances, String className) {
        String timestamp = LocalDateTime.now().format(dateTimeFormatter);
        String batchNo = String.format("%s_%s", timestamp, className);
        
        List<InstanceGenerationRecordPO> records = new ArrayList<>();
        for (InstanceData instance : instances) {
            InstanceGenerationRecordPO record = new InstanceGenerationRecordPO();
            record.setBatchNo(batchNo);
            record.setClassName(className);
            record.setInstanceName(instance.getName());
            record.setDescription(instance.getDescription());
            
            // 将properties转换为JSON字符串
            if (instance.getProperties() != null && !instance.getProperties().isEmpty()) {
                try {
                    record.setProperties(objectMapper.writeValueAsString(instance.getProperties()));
                } catch (JsonProcessingException e) {
                    log.error("序列化properties失败", e);
                    record.setProperties("{}");
                }
            }
            
            // 将embedding转换为JSON数组字符串
            if (instance.getEmbedding() != null && instance.getEmbedding().length > 0) {
                try {
                    record.setEmbedding(objectMapper.writeValueAsString(instance.getEmbedding()));
                } catch (JsonProcessingException e) {
                    log.error("序列化embedding失败", e);
                    record.setEmbedding("[]");
                }
            }
            
            // 设置数据来源ID
            record.setDataSourceId(instance.getDataSourceId());
            
            records.add(record);
        }
        
        int count = generationRecordService.batchCreateInstanceRecords(records);
        log.info("保存实例到数据库完成，批次号: {}, 数量: {}", batchNo, count);
        
        return batchNo;
    }
    
    /**
     * 保存关系到数据库
     * 
     * @param relationships 关系列表
     * @param startClass 起始类
     * @param endClass 结束类
     * @return 批次号
     */
    public String saveRelationships(List<RelationshipData> relationships, 
                                    String startClass, String endClass) {
        String timestamp = LocalDateTime.now().format(dateTimeFormatter);
        String batchNo = String.format("%s_%s_%s", timestamp, startClass, endClass);
        
        List<RelationshipGenerationRecordPO> records = new ArrayList<>();
        for (RelationshipData relationship : relationships) {
            RelationshipGenerationRecordPO record = new RelationshipGenerationRecordPO();
            record.setBatchNo(batchNo);
            record.setStartClass(relationship.getStartClass());
            record.setStartInstance(relationship.getStartInstance());
            record.setEndClass(relationship.getEndClass());
            record.setEndInstance(relationship.getEndInstance());
            record.setRelationshipType(relationship.getRelationshipType());
            
            // 将properties转换为JSON字符串
            if (relationship.getProperties() != null && !relationship.getProperties().isEmpty()) {
                try {
                    record.setProperties(objectMapper.writeValueAsString(relationship.getProperties()));
                } catch (JsonProcessingException e) {
                    log.error("序列化properties失败", e);
                    record.setProperties("{}");
                }
            }
            
            // 设置数据来源ID
            record.setDataSourceId(relationship.getDataSourceId());
            
            records.add(record);
        }
        
        int count = generationRecordService.batchCreateRelationshipRecords(records);
        log.info("保存关系到数据库完成，批次号: {}, 数量: {}", batchNo, count);
        
        return batchNo;
    }
    
    /**
     * 保存单个实例到数据库（手动添加使用）
     * 
     * @param className 类名
     * @param instanceName 实例名
     * @param description 描述
     * @param properties 属性Map
     * @param dataSourceId 数据来源ID
     * @return 批次号
     */
    public String saveSingleInstance(String className, String instanceName, String description, 
                                     Map<String, String> properties, String dataSourceId) {
        String timestamp = LocalDateTime.now().format(dateTimeFormatter);
        String batchNo = String.format("%s_MANUAL_%s", timestamp, className);
        
        InstanceGenerationRecordPO record = new InstanceGenerationRecordPO();
        record.setBatchNo(batchNo);
        record.setClassName(className);
        record.setInstanceName(instanceName);
        record.setDescription(description);
        record.setDataSourceId(dataSourceId);
        
        // 将properties转换为JSON字符串
        if (properties != null && !properties.isEmpty()) {
            try {
                record.setProperties(objectMapper.writeValueAsString(properties));
            } catch (JsonProcessingException e) {
                log.error("序列化properties失败", e);
                record.setProperties("{}");
            }
        }
        
        List<InstanceGenerationRecordPO> records = new ArrayList<>();
        records.add(record);
        
        int count = generationRecordService.batchCreateInstanceRecords(records);
        log.info("保存单个实例到数据库完成，批次号: {}, 数量: {}", batchNo, count);
        
        return batchNo;
    }
    
    /**
     * 保存单个关系到数据库（手动添加使用）
     * 
     * @param startClass 起始类
     * @param startInstance 起始实例
     * @param endClass 结束类
     * @param endInstance 结束实例
     * @param relationshipType 关系类型
     * @param properties 属性Map
     * @param dataSourceId 数据来源ID
     * @return 批次号
     */
    public String saveSingleRelationship(String startClass, String startInstance, 
                                         String endClass, String endInstance,
                                         String relationshipType,
                                         Map<String, String> properties, String dataSourceId) {
        String timestamp = LocalDateTime.now().format(dateTimeFormatter);
        String batchNo = String.format("%s_MANUAL_%s_%s", timestamp, startClass, endClass);
        
        RelationshipGenerationRecordPO record = new RelationshipGenerationRecordPO();
        record.setBatchNo(batchNo);
        record.setStartClass(startClass);
        record.setStartInstance(startInstance);
        record.setEndClass(endClass);
        record.setEndInstance(endInstance);
        record.setRelationshipType(relationshipType);
        record.setDataSourceId(dataSourceId);
        
        // 将properties转换为JSON字符串
        if (properties != null && !properties.isEmpty()) {
            try {
                record.setProperties(objectMapper.writeValueAsString(properties));
            } catch (JsonProcessingException e) {
                log.error("序列化properties失败", e);
                record.setProperties("{}");
            }
        }
        
        List<RelationshipGenerationRecordPO> records = new ArrayList<>();
        records.add(record);
        
        int count = generationRecordService.batchCreateRelationshipRecords(records);
        log.info("保存单个关系到数据库完成，批次号: {}, 数量: {}", batchNo, count);
        
        return batchNo;
    }
    
    /**
     * 从数据库加载实例（根据批次号）
     * 
     * @param batchNo 批次号
     * @return 实例列表
     */
    public List<InstanceData> loadInstances(String batchNo) {
        List<InstanceGenerationRecordPO> records = generationRecordService.getInstanceRecordsByBatchNo(batchNo);
        
        return records.stream().map(record -> {
            InstanceData instance = new InstanceData();
            instance.setClassName(record.getClassName());
            instance.setName(record.getInstanceName());
            instance.setDescription(record.getDescription());
            
            // 解析properties
            if (record.getProperties() != null && !record.getProperties().isEmpty()) {
                try {
                    instance.setProperties(objectMapper.readValue(record.getProperties(), objectMapper.getTypeFactory().constructMapType(
                            java.util.HashMap.class, String.class, Object.class)));
                } catch (JsonProcessingException e) {
                    log.error("反序列化properties失败", e);
                }
            }
            
            // 解析embedding
            if (record.getEmbedding() != null && !record.getEmbedding().isEmpty()) {
                try {
                    Double[] embeddingArray = objectMapper.readValue(record.getEmbedding(), Double[].class);
                    instance.setEmbedding(Arrays.stream(embeddingArray).mapToDouble(Double::doubleValue).toArray());
                } catch (JsonProcessingException e) {
                    log.error("反序列化embedding失败", e);
                }
            }
            
            // 设置数据来源ID
            instance.setDataSourceId(record.getDataSourceId());
            
            return instance;
        }).collect(Collectors.toList());
    }
    
    /**
     * 从数据库加载关系（根据批次号）
     * 
     * @param batchNo 批次号
     * @return 关系列表
     */
    public List<RelationshipData> loadRelationships(String batchNo) {
        List<RelationshipGenerationRecordPO> records = generationRecordService.getRelationshipRecordsByBatchNo(batchNo);
        
        return records.stream().map(record -> {
            RelationshipData relationship = new RelationshipData(
                    record.getStartClass(),
                    record.getStartInstance(),
                    record.getEndClass(),
                    record.getEndInstance(),
                    record.getRelationshipType()
            );
            
            // 解析properties
            if (record.getProperties() != null && !record.getProperties().isEmpty()) {
                try {
                    relationship.setProperties(objectMapper.readValue(record.getProperties(), objectMapper.getTypeFactory().constructMapType(
                            java.util.HashMap.class, String.class, Object.class)));
                } catch (JsonProcessingException e) {
                    log.error("反序列化properties失败", e);
                }
            }
            
            // 设置数据来源ID
            relationship.setDataSourceId(record.getDataSourceId());
            
            return relationship;
        }).collect(Collectors.toList());
    }
    

}

