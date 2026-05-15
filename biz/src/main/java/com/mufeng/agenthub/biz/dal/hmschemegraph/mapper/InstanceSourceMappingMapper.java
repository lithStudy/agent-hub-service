package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceSourceMappingPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 实例来源关联Mapper（知识溯源）
 *
 * @author System
 * @since 2025-11-28
 */
@Mapper
public interface InstanceSourceMappingMapper {
    
    /**
     * 插入实例来源关联
     */
    int insert(InstanceSourceMappingPO po);
    
    /**
     * 根据ID更新
     */
    int updateById(InstanceSourceMappingPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, 
                   @Param("gmtDeleted") LocalDateTime gmtDeleted, 
                   @Param("isDeleted") Integer isDeleted);
    
    /**
     * 根据ID查询
     */
    InstanceSourceMappingPO selectById(@Param("id") String id);
    
    /**
     * 根据实例类型和实例标识查询所有关联
     */
    List<InstanceSourceMappingPO> selectByInstance(@Param("instanceType") String instanceType, 
                                                    @Param("instanceId") String instanceId);
    
    /**
     * 根据数据来源ID查询所有关联
     */
    List<InstanceSourceMappingPO> selectBySourceId(@Param("sourceId") String sourceId);
    
    /**
     * 检查实例与来源的关联是否存在
     */
    InstanceSourceMappingPO selectByInstanceAndSource(@Param("instanceType") String instanceType,
                                                       @Param("instanceId") String instanceId,
                                                       @Param("sourceId") String sourceId);
    
    /**
     * 批量删除某实例的所有关联
     */
    int deleteByInstance(@Param("instanceType") String instanceType,
                         @Param("instanceId") String instanceId,
                         @Param("gmtDeleted") LocalDateTime gmtDeleted,
                         @Param("isDeleted") Integer isDeleted);
}

