package com.mufeng.agenthub.biz.service.hmschemegraph;

import com.mufeng.agenthub.biz.dal.hmschemegraph.enums.ReviewStatus;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.InstanceGenerationRecordMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.RelationshipGenerationRecordMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceGenerationRecordPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipGenerationRecordPO;
import com.mufeng.agenthub.infrastructure.util.IdGeneratorUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 生成记录DAO - 封装实例和关系生成记录的数据库操作
 *
 * @author System
 * @since 2025-10-08
 */
@Slf4j
@Repository
public class GenerationRecordService {
    
    @Resource
    private InstanceGenerationRecordMapper instanceRecordMapper;
    
    @Resource
    private RelationshipGenerationRecordMapper relationshipRecordMapper;
    
    // ==================== 实例生成记录操作 ====================
    
    /**
     * 批量创建实例生成记录
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchCreateInstanceRecords(List<InstanceGenerationRecordPO> records) {
        if (records == null || records.isEmpty()) {
            return 0;
        }
        
        LocalDateTime now = LocalDateTime.now();
        for (InstanceGenerationRecordPO record : records) {
            record.setId(IdGeneratorUtils.getUlid()); // 生成业务ID
            record.setGmtCreated(now);
            record.setGmtModified(now);
            if (record.getReviewStatus() == null) {
                record.setReviewStatus(ReviewStatus.PENDING.getCode()); // 默认待审核
            }
            if (record.getImported() == null) {
                record.setImported(0); // 默认未导入
            }
        }
        
        return instanceRecordMapper.batchInsert(records);
    }
    
    /**
     * 根据批次号查询实例记录
     */
    public List<InstanceGenerationRecordPO> getInstanceRecordsByBatchNo(String batchNo) {
        return instanceRecordMapper.selectByBatchNo(batchNo);
    }
    
    /**
     * 根据类名查询实例记录
     */
    public List<InstanceGenerationRecordPO> getInstanceRecordsByClassName(String className) {
        return instanceRecordMapper.selectByClassName(className);
    }
    
    /**
     * 根据审核状态查询实例记录
     */
    public List<InstanceGenerationRecordPO> getInstanceRecordsByReviewStatus(Integer reviewStatus) {
        return instanceRecordMapper.selectByReviewStatus(reviewStatus);
    }
    
    /**
     * 分页查询实例记录
     */
    public List<InstanceGenerationRecordPO> pageInstanceRecords(Integer pageNum, Integer pageSize,
                                                                  String className, Integer reviewStatus) {
        int offset = (pageNum - 1) * pageSize;
        return instanceRecordMapper.selectPage(offset, pageSize, className, reviewStatus);
    }
    
    /**
     * 统计实例记录数量
     */
    public int countInstanceRecords(String className, Integer reviewStatus) {
        return instanceRecordMapper.count(className, reviewStatus);
    }
    
    /**
     * 批量审核实例记录
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchReviewInstanceRecords(List<String> ids, Integer reviewStatus, 
                                          String reviewer, String reviewComment) {
        LocalDateTime now = LocalDateTime.now();
        return instanceRecordMapper.batchUpdateReviewStatus(
                ids, reviewStatus, reviewer, reviewComment, now, now);
    }
    
    /**
     * 批量更新实例记录导入状态
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateInstanceImportStatus(List<String> ids, Integer imported) {
        LocalDateTime now = LocalDateTime.now();
        return instanceRecordMapper.batchUpdateImportStatus(ids, imported, now, now);
    }
    
    /**
     * 删除批次
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteInstanceBatch(String batchNo) {
        LocalDateTime now = LocalDateTime.now();
        return instanceRecordMapper.deleteByBatchNo(batchNo, now);
    }
    
    /**
     * 查询所有实例批次号
     */
    public List<String> getAllInstanceBatchNos() {
        return instanceRecordMapper.selectAllBatchNos();
    }
    
    /**
     * 查询指定类的未审核通过记录
     * reviewStatus = 0 表示未导入（待审核）
     */
    public List<InstanceGenerationRecordPO> getUnimportedInstanceRecords(String className) {
        return instanceRecordMapper.selectUnimportedByClassName(className);
    }
    
    /**
     * 根据ID查询实例记录
     */
    public InstanceGenerationRecordPO getInstanceRecordById(String id) {
        return instanceRecordMapper.selectById(id);
    }
    
    /**
     * 更新实例记录的属性
     */
    @Transactional(rollbackFor = Exception.class)
    public int updateInstanceRecordProperties(String id, String properties) {
        InstanceGenerationRecordPO record = new InstanceGenerationRecordPO();
        record.setId(id);
        record.setProperties(properties);
        record.setGmtModified(LocalDateTime.now());
        return instanceRecordMapper.updateById(record);
    }
    
    /**
     * 根据ID删除实例记录（逻辑删除）
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteInstanceRecordById(String id) {
        LocalDateTime now = LocalDateTime.now();
        return instanceRecordMapper.deleteById(id, now);
    }
    
    /**
     * 根据类名删除所有相关记录（逻辑删除）
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteInstanceRecordsByClassName(String className) {
        LocalDateTime now = LocalDateTime.now();
        return instanceRecordMapper.deleteByClassName(className, now);
    }
    
    /**
     * 检查实例是否已存在于记录表中（按类名和实例名）
     */
    public boolean instanceExistsInRecord(String className, String instanceName) {
        return instanceRecordMapper.existsByClassNameAndInstanceName(className, instanceName) > 0;
    }
    
    // ==================== 关系生成记录操作 ====================
    
    /**
     * 批量创建关系生成记录
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchCreateRelationshipRecords(List<RelationshipGenerationRecordPO> records) {
        if (records == null || records.isEmpty()) {
            return 0;
        }
        
        LocalDateTime now = LocalDateTime.now();
        for (RelationshipGenerationRecordPO record : records) {
            record.setId(IdGeneratorUtils.getUlid()); // 生成业务ID
            record.setGmtCreated(now);
            record.setGmtModified(now);
            if (record.getReviewStatus() == null) {
                record.setReviewStatus(ReviewStatus.PENDING.getCode()); // 默认待审核
            }
            if (record.getImported() == null) {
                record.setImported(0); // 默认未导入
            }
        }
        
        return relationshipRecordMapper.batchInsert(records);
    }
    
    /**
     * 根据批次号查询关系记录
     */
    public List<RelationshipGenerationRecordPO> getRelationshipRecordsByBatchNo(String batchNo) {
        return relationshipRecordMapper.selectByBatchNo(batchNo);
    }
    
    /**
     * 根据起始类查询关系记录
     */
    public List<RelationshipGenerationRecordPO> getRelationshipRecordsByStartClass(String startClass) {
        return relationshipRecordMapper.selectByStartClass(startClass);
    }
    
    /**
     * 根据结束类查询关系记录
     */
    public List<RelationshipGenerationRecordPO> getRelationshipRecordsByEndClass(String endClass) {
        return relationshipRecordMapper.selectByEndClass(endClass);
    }
    
    /**
     * 根据审核状态查询关系记录
     */
    public List<RelationshipGenerationRecordPO> getRelationshipRecordsByReviewStatus(Integer reviewStatus) {
        return relationshipRecordMapper.selectByReviewStatus(reviewStatus);
    }
    
    /**
     * 分页查询关系记录
     */
    public List<RelationshipGenerationRecordPO> pageRelationshipRecords(Integer pageNum, Integer pageSize,
                                                                          String startClass, String endClass,
                                                                          Integer reviewStatus) {
        int offset = (pageNum - 1) * pageSize;
        return relationshipRecordMapper.selectPage(offset, pageSize, startClass, endClass, reviewStatus);
    }
    
    /**
     * 统计关系记录数量
     */
    public int countRelationshipRecords(String startClass, String endClass, Integer reviewStatus) {
        return relationshipRecordMapper.count(startClass, endClass, reviewStatus);
    }
    
    /**
     * 批量审核关系记录
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchReviewRelationshipRecords(List<String> ids, Integer reviewStatus,
                                              String reviewer, String reviewComment) {
        LocalDateTime now = LocalDateTime.now();
        return relationshipRecordMapper.batchUpdateReviewStatus(
                ids, reviewStatus, reviewer, reviewComment, now, now);
    }
    
    /**
     * 批量更新关系记录导入状态
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateRelationshipImportStatus(List<String> ids, Integer imported) {
        LocalDateTime now = LocalDateTime.now();
        return relationshipRecordMapper.batchUpdateImportStatus(ids, imported, now, now);
    }
    
    /**
     * 删除批次
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteRelationshipBatch(String batchNo) {
        LocalDateTime now = LocalDateTime.now();
        return relationshipRecordMapper.deleteByBatchNo(batchNo, now);
    }
    
    /**
     * 查询所有关系批次号
     */
    public List<String> getAllRelationshipBatchNos() {
        return relationshipRecordMapper.selectAllBatchNos();
    }
    
    /**
     * 查询指定关系类型的未审核通过记录
     * reviewStatus != 1 表示未导入（包括待审核0和已拒绝2）
     */
    public List<RelationshipGenerationRecordPO> getUnimportedRelationshipRecords(
            String startClass, String endClass, String relationshipType) {
        return relationshipRecordMapper.selectUnimportedByRelationship(startClass, endClass, relationshipType);
    }
    
    /**
     * 根据ID查询关系记录
     */
    public RelationshipGenerationRecordPO getRelationshipRecordById(String id) {
        return relationshipRecordMapper.selectById(id);
    }
    
    /**
     * 更新关系记录的属性
     */
    @Transactional(rollbackFor = Exception.class)
    public int updateRelationshipRecordProperties(String id, String properties) {
        RelationshipGenerationRecordPO record = new RelationshipGenerationRecordPO();
        record.setId(id);
        record.setProperties(properties);
        record.setGmtModified(LocalDateTime.now());
        return relationshipRecordMapper.updateById(record);
    }
    
    /**
     * 根据ID删除关系记录（逻辑删除）
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteRelationshipRecordById(String id) {
        LocalDateTime now = LocalDateTime.now();
        return relationshipRecordMapper.deleteById(id, now);
    }
    
    /**
     * 根据关系类型删除所有相关记录（逻辑删除）
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteRelationshipRecordsByType(String startClass, String endClass, String relationshipType) {
        LocalDateTime now = LocalDateTime.now();
        return relationshipRecordMapper.deleteByRelationshipType(startClass, endClass, relationshipType, now);
    }
    
    /**
     * 检查关系实例是否已存在于记录表中
     */
    public boolean relationshipInstanceExistsInRecord(String startClass, String endClass, 
                                                       String relationshipType, String startInstance, 
                                                       String endInstance) {
        return relationshipRecordMapper.existsByRelationshipInstance(
                startClass, endClass, relationshipType, startInstance, endInstance) > 0;
    }
}

