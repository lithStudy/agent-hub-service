package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipGenerationRecordPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 关系生成记录Mapper
 *
 * @author System
 * @since 2025-10-08
 */
@Mapper
public interface RelationshipGenerationRecordMapper {
    
    /**
     * 批量插入
     */
    int batchInsert(@Param("list") List<RelationshipGenerationRecordPO> list);
    
    /**
     * 根据ID更新
     */
    int updateById(RelationshipGenerationRecordPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据批次号逻辑删除
     */
    int deleteByBatchNo(@Param("batchNo") String batchNo, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据ID查询
     */
    RelationshipGenerationRecordPO selectById(@Param("id") String id);
    
    /**
     * 根据批次号查询
     */
    List<RelationshipGenerationRecordPO> selectByBatchNo(@Param("batchNo") String batchNo);
    
    /**
     * 根据起始类查询
     */
    List<RelationshipGenerationRecordPO> selectByStartClass(@Param("startClass") String startClass);
    
    /**
     * 根据结束类查询
     */
    List<RelationshipGenerationRecordPO> selectByEndClass(@Param("endClass") String endClass);
    
    /**
     * 根据审核状态查询
     */
    List<RelationshipGenerationRecordPO> selectByReviewStatus(@Param("reviewStatus") Integer reviewStatus);
    
    /**
     * 分页查询
     */
    List<RelationshipGenerationRecordPO> selectPage(@Param("offset") Integer offset,
                                                      @Param("limit") Integer limit,
                                                      @Param("startClass") String startClass,
                                                      @Param("endClass") String endClass,
                                                      @Param("reviewStatus") Integer reviewStatus);
    
    /**
     * 查询总数
     */
    int count(@Param("startClass") String startClass,
             @Param("endClass") String endClass,
             @Param("reviewStatus") Integer reviewStatus);
    
    /**
     * 批量更新审核状态
     */
    int batchUpdateReviewStatus(@Param("ids") List<String> ids,
                                @Param("reviewStatus") Integer reviewStatus,
                                @Param("reviewer") String reviewer,
                                @Param("reviewComment") String reviewComment,
                                @Param("reviewTime") LocalDateTime reviewTime,
                                @Param("gmtModified") LocalDateTime gmtModified);
    
    /**
     * 批量更新导入状态
     */
    int batchUpdateImportStatus(@Param("ids") List<String> ids,
                               @Param("imported") Integer imported,
                               @Param("importTime") LocalDateTime importTime,
                               @Param("gmtModified") LocalDateTime gmtModified);
    
    /**
     * 查询所有批次号
     */
    List<String> selectAllBatchNos();
    
    /**
     * 查询指定关系类型的未审核通过记录（待审核和已拒绝的）
     * 审核通过(reviewStatus=1)的记录表示已导入，不需要查询
     */
    List<RelationshipGenerationRecordPO> selectUnimportedByRelationship(
            @Param("startClass") String startClass,
            @Param("endClass") String endClass,
            @Param("relationshipType") String relationshipType);
    
    /**
     * 根据关系类型逻辑删除记录
     */
    int deleteByRelationshipType(@Param("startClass") String startClass,
                                 @Param("endClass") String endClass,
                                 @Param("relationshipType") String relationshipType,
                                 @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 检查关系实例是否已存在
     */
    int existsByRelationshipInstance(@Param("startClass") String startClass,
                                     @Param("endClass") String endClass,
                                     @Param("relationshipType") String relationshipType,
                                     @Param("startInstance") String startInstance,
                                     @Param("endInstance") String endInstance);
}

