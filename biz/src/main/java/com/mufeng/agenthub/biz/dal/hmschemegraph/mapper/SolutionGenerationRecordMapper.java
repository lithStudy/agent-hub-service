package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.SolutionGenerationRecordPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 方案生成记录Mapper
 *
 * @author System
 * @since 2025-10-13
 */
@Mapper
public interface SolutionGenerationRecordMapper {
    
    /**
     * 插入
     */
    int insert(SolutionGenerationRecordPO po);
    
    /**
     * 根据ID更新
     */
    int updateById(SolutionGenerationRecordPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据ID查询
     */
    SolutionGenerationRecordPO selectById(@Param("id") String id);
    
    /**
     * 分页查询
     */
    List<SolutionGenerationRecordPO> selectPage(@Param("offset") Integer offset, 
                                                  @Param("limit") Integer limit,
                                                  @Param("status") Integer status);
    
    /**
     * 查询总数
     */
    int count(@Param("status") Integer status);
    
    /**
     * 查询所有记录（不分页）
     */
    List<SolutionGenerationRecordPO> selectAll();
}

