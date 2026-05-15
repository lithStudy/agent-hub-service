package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceGenerationRecordPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 实例生成记录Mapper
 *
 * @author System
 * @since 2025-10-08
 */
@Mapper
public interface InstanceGenerationRecordMapper {
    
    /**
     * 批量插入
     */
    int batchInsert(@Param("list") List<InstanceGenerationRecordPO> list);
    
    /**
     * 根据ID更新
     */
    int updateById(InstanceGenerationRecordPO po);
    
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
    InstanceGenerationRecordPO selectById(@Param("id") String id);
    
    /**
     * 根据批次号查询
     */
    List<InstanceGenerationRecordPO> selectByBatchNo(@Param("batchNo") String batchNo);
    
    /**
     * 根据类名查询
     */
    List<InstanceGenerationRecordPO> selectByClassName(@Param("className") String className);
    
    /**
     * 根据审核状态查询
     */
    List<InstanceGenerationRecordPO> selectByReviewStatus(@Param("reviewStatus") Integer reviewStatus);
    
    /**
     * 分页查询
     */
    List<InstanceGenerationRecordPO> selectPage(@Param("offset") Integer offset, 
                                                  @Param("limit") Integer limit,
                                                  @Param("className") String className,
                                                  @Param("reviewStatus") Integer reviewStatus);
    
    /**
     * 查询总数
     */
    int count(@Param("className") String className, @Param("reviewStatus") Integer reviewStatus);
    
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
     * 查询指定类的未审核通过记录
     */
    List<InstanceGenerationRecordPO> selectUnimportedByClassName(@Param("className") String className);
    
    /**
     * 根据类名逻辑删除记录
     */
    int deleteByClassName(@Param("className") String className, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 检查实例是否已存在（按类名和实例名）
     */
    int existsByClassNameAndInstanceName(@Param("className") String className, @Param("instanceName") String instanceName);
}

