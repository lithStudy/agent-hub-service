package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.SolutionEvaluationRecordPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 方案评估记录Mapper
 *
 * @author System
 * @since 2025-10-13
 */
@Mapper
public interface SolutionEvaluationRecordMapper {
    
    /**
     * 插入
     */
    int insert(SolutionEvaluationRecordPO po);
    
    /**
     * 根据ID更新
     */
    int updateById(SolutionEvaluationRecordPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据ID查询
     */
    SolutionEvaluationRecordPO selectById(@Param("id") String id);
    
    /**
     * 根据生成记录ID查询
     */
    List<SolutionEvaluationRecordPO> selectByGenerationRecordId(@Param("generationRecordId") String generationRecordId);
    
    /**
     * 分页查询
     */
    List<SolutionEvaluationRecordPO> selectPage(@Param("offset") Integer offset, 
                                                  @Param("limit") Integer limit,
                                                  @Param("generationRecordId") String generationRecordId,
                                                  @Param("status") Integer status);
    
    /**
     * 查询总数
     */
    int count(@Param("generationRecordId") String generationRecordId, @Param("status") Integer status);
}

