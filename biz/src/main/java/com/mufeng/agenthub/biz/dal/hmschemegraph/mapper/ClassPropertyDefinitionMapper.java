package com.mufeng.agenthub.biz.dal.hmschemegraph.mapper;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.ClassPropertyDefinitionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 类属性定义Mapper
 *
 * @author System
 * @since 2025-10-04
 */
@Mapper
public interface ClassPropertyDefinitionMapper {
    
    /**
     * 插入类属性定义
     */
    int insert(ClassPropertyDefinitionPO po);
    
    /**
     * 根据ID更新
     */
    int updateById(ClassPropertyDefinitionPO po);
    
    /**
     * 根据ID逻辑删除
     */
    int deleteById(@Param("id") String id, @Param("gmtDeleted") LocalDateTime gmtDeleted);
    
    /**
     * 根据ID查询
     */
    ClassPropertyDefinitionPO selectById(@Param("id") String id);
    
    /**
     * 根据类ID查询所有属性
     */
    List<ClassPropertyDefinitionPO> selectByClassId(@Param("classId") String classId);
    
    /**
     * 根据多个类ID批量查询所有属性
     */
    List<ClassPropertyDefinitionPO> selectByClassIds(@Param("classIds") List<String> classIds);
    
    /**
     * 批量插入
     */
    int batchInsert(@Param("list") List<ClassPropertyDefinitionPO> list);
}

