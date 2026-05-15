package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.GraphLayoutPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 图谱布局Mapper
 *
 * @author System
 * @since 2025-11-26
 */
@Mapper
public interface GraphLayoutMapper {
    
    /**
     * 插入布局
     */
    int insert(GraphLayoutPO po);
    
    /**
     * 根据ID更新布局数据
     */
    int updateById(GraphLayoutPO po);
    
    /**
     * 根据命名空间ID查询布局
     */
    GraphLayoutPO selectByNamespaceId(@Param("namespaceId") String namespaceId);
    
    /**
     * 根据命名空间ID删除布局（逻辑删除）
     */
    int deleteByNamespaceId(@Param("namespaceId") String namespaceId, 
                            @Param("gmtDeleted") LocalDateTime gmtDeleted, 
                            @Param("isDeleted") Integer isDeleted);
}








