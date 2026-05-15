package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipPropertyDefinitionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 关系属性定义Mapper
 *
 * @author System
 * @since 2025-10-04
 */
@Mapper
public interface RelationshipPropertyDefinitionMapper {
    
    /**
     * 插入关系属性定义
     */
    int insert(RelationshipPropertyDefinitionPO po);
    
    /**
     * 根据ID更新
     */
    int updateById(RelationshipPropertyDefinitionPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据ID查询
     */
    RelationshipPropertyDefinitionPO selectById(@Param("id") String id);
    
    /**
     * 根据关系ID查询所有属性
     */
    List<RelationshipPropertyDefinitionPO> selectByRelationshipId(@Param("relationshipId") String relationshipId);
    
    /**
     * 根据多个关系ID批量查询所有属性
     */
    List<RelationshipPropertyDefinitionPO> selectByRelationshipIds(@Param("relationshipIds") List<String> relationshipIds);
    
    /**
     * 批量插入
     */
    int batchInsert(@Param("list") List<RelationshipPropertyDefinitionPO> list);
}

