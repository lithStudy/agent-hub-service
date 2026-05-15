package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 命名空间Mapper
 *
 * @author System
 * @since 2025-10-20
 */
@Mapper
public interface NamespaceMapper {
    
    /**
     * 插入命名空间
     */
    int insert(NamespacePO po);
    
    /**
     * 根据ID更新
     */
    int updateById(NamespacePO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted, @Param("isDeleted") Integer isDeleted);
    
    /**
     * 根据ID查询
     */
    NamespacePO selectById(@Param("id") String id);
    
    /**
     * 根据命名空间名称查询（仅查询未删除的）
     */
    NamespacePO selectByName(@Param("namespaceName") String namespaceName);
    
    /**
     * 查询所有有效的命名空间
     */
    List<NamespacePO> selectAll();
    
    /**
     * 查询所有命名空间（包括已删除的）
     */
    List<NamespacePO> selectAllIncludingDeleted();
    
    /**
     * 检查命名空间名称是否存在
     */
    int countByName(@Param("namespaceName") String namespaceName);
}
