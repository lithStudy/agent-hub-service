package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.DataSourcePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据来源Mapper
 *
 * @author System
 * @since 2025-01-XX
 */
@Mapper
public interface DataSourceMapper {
    
    /**
     * 插入数据来源
     */
    int insert(DataSourcePO po);
    
    /**
     * 根据ID更新
     */
    int updateById(DataSourcePO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted, @Param("isDeleted") Integer isDeleted);
    
    /**
     * 根据ID查询
     */
    DataSourcePO selectById(@Param("id") String id);
    
    /**
     * 查询所有有效的数据来源
     */
    List<DataSourcePO> selectAll();
    
    /**
     * 根据来源类型查询
     */
    List<DataSourcePO> selectByType(@Param("sourceType") String sourceType);
    
    /**
     * 根据来源名称查询（模糊匹配）
     */
    List<DataSourcePO> selectByNameLike(@Param("sourceName") String sourceName);
}

