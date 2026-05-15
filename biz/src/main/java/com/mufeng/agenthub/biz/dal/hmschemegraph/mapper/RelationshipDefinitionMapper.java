package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipDefinitionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 关系定义Mapper
 *
 * @author System
 * @since 2025-10-04
 */
@Mapper
public interface RelationshipDefinitionMapper {
    
    /**
     * 插入关系定义
     */
    int insert(RelationshipDefinitionPO po);
    
    /**
     * 根据ID更新
     */
    int updateById(RelationshipDefinitionPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据ID查询
     */
    RelationshipDefinitionPO selectById(@Param("id") String id);
    
    /**
     * 查询所有有效的关系定义
     */
    List<RelationshipDefinitionPO> selectAll();
    
    /**
     * 根据起始类ID查询所有出边关系
     */
    List<RelationshipDefinitionPO> selectByStartClassId(@Param("startClassId") String startClassId);
    
    /**
     * 根据结束类ID查询所有入边关系
     */
    List<RelationshipDefinitionPO> selectByEndClassId(@Param("endClassId") String endClassId);
    
    /**
     * 根据起始类ID和结束类ID查询关系
     */
    List<RelationshipDefinitionPO> selectByStartAndEndClassId(
            @Param("startClassId") String startClassId,
            @Param("endClassId") String endClassId);
    
    /**
     * 检查关系是否存在
     * @deprecated 请使用 existsWithNamespaceId
     */
    @Deprecated
    boolean exists(@Param("startClassId") String startClassId,
                   @Param("endClassId") String endClassId,
                   @Param("relationshipLabel") String relationshipLabel);
    
    /**
     * 检查关系是否存在（在指定命名空间内）
     */
    boolean existsWithNamespaceId(@Param("startClassId") String startClassId,
                                   @Param("endClassId") String endClassId,
                                   @Param("relationshipLabel") String relationshipLabel,
                                   @Param("namespaceId") String namespaceId);
    
    /**
     * 根据命名空间ID查询所有关系定义
     */
    List<RelationshipDefinitionPO> selectByNamespaceId(@Param("namespaceId") String namespaceId);
    
    /**
     * 批量更新命名空间ID
     */
    int updateNamespaceId(@Param("newNamespaceId") String newNamespaceId, @Param("oldNamespaceId") String oldNamespaceId);
}

