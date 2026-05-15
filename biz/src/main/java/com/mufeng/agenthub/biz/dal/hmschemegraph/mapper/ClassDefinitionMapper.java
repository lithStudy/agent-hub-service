package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.ClassDefinitionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 类定义Mapper
 *
 * @author System
 * @since 2025-10-04
 */
@Mapper
public interface ClassDefinitionMapper {
    
    /**
     * 插入类定义
     */
    int insert(ClassDefinitionPO po);
    
    /**
     * 根据ID更新
     */
    int updateById(ClassDefinitionPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据ID查询
     */
    ClassDefinitionPO selectById(@Param("id") String id);
    
    /**
     * 根据类名查询（仅查询未删除的）
     * @deprecated 请使用 selectByClassNameAndNamespaceId 
     */
    @Deprecated
    ClassDefinitionPO selectByClassName(@Param("className") String className);
    
    /**
     * 根据类名和命名空间ID查询
     */
    ClassDefinitionPO selectByClassNameAndNamespaceId(@Param("className") String className, @Param("namespaceId") String namespaceId);
    
    /**
     * 查询所有有效的类定义
     */
    List<ClassDefinitionPO> selectAll();
    
    /**
     * 查询所有范围值类
     */
    List<ClassDefinitionPO> selectAllScopeClasses();
    
    /**
     * 根据命名空间ID查询所有范围值类
     */
    List<ClassDefinitionPO> selectAllScopeClassesByNamespaceId(@Param("namespaceId") String namespaceId);
    
    /**
     * 检查类名是否存在（未删除）
     * @deprecated 请使用 existsByClassNameAndNamespaceId
     */
    @Deprecated
    boolean existsByClassName(@Param("className") String className);
    
    /**
     * 检查类名是否存在（在指定命名空间内，未删除）
     */
    boolean existsByClassNameAndNamespaceId(@Param("className") String className, @Param("namespaceId") String namespaceId);
    
    /**
     * 根据命名空间ID查询所有类定义
     */
    List<ClassDefinitionPO> selectByNamespaceId(@Param("namespaceId") String namespaceId);
    
    /**
     * 批量更新命名空间ID
     */
    int updateNamespaceId(@Param("newNamespaceId") String newNamespaceId, @Param("oldNamespaceId") String oldNamespaceId);
}

