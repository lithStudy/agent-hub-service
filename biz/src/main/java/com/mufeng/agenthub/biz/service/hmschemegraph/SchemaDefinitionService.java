package com.mufeng.agenthub.biz.service.hmschemegraph;

import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.ClassDefinitionMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.ClassPropertyDefinitionMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.NamespaceMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.RelationshipDefinitionMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.RelationshipPropertyDefinitionMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.ClassDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.ClassPropertyDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipPropertyDefinitionPO;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.context.NamespaceContext;
import com.mufeng.agenthub.infrastructure.util.IdGeneratorUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Schema定义DAO - 封装Schema相关的数据库操作
 *
 * @author System
 * @since 2025-10-04
 */
@Slf4j
@Repository
public class SchemaDefinitionService {
    
    @Resource
    private ClassDefinitionMapper classDefinitionMapper;
    
    @Resource
    private ClassPropertyDefinitionMapper classPropertyDefinitionMapper;
    
    @Resource
    private RelationshipDefinitionMapper relationshipDefinitionMapper;
    
    @Resource
    private RelationshipPropertyDefinitionMapper relationshipPropertyDefinitionMapper;
    
    @Resource
    private NamespaceMapper namespaceMapper;
    
    /**
     * 获取当前命名空间ID
     * 从NamespaceContext获取当前namespace名称，并转换为namespace_id
     * 如果namespace不存在，则自动创建
     */
    private String getCurrentNamespaceId() {
        String currentNamespace = NamespaceContext.getCurrentNamespace();
        NamespacePO namespacePO = namespaceMapper.selectByName(currentNamespace);
        
        if (namespacePO == null) {
            // 自动创建namespace
            log.info("命名空间不存在，自动创建: {}", currentNamespace);
            namespacePO = new NamespacePO();
            namespacePO.setId(IdGeneratorUtils.getUlid());
            namespacePO.setNamespaceName(currentNamespace);
            namespacePO.setDescription("自动创建的命名空间");
            LocalDateTime now = LocalDateTime.now();
            namespacePO.setGmtCreated(now);
            namespacePO.setGmtModified(now);
            namespacePO.setGmtDeleted(LocalDateTime.of(9999, 12, 31, 23, 59, 59));
            namespacePO.setIsDeleted(0);
            namespaceMapper.insert(namespacePO);
        }
        
        return namespacePO.getId();
    }
    
    /**
     * 查询所有类定义（包含属性）
     * @deprecated 使用 getAllClassDefinitionsByCurrentNamespace() 代替
     */
    @Deprecated
    public Map<String, ClassDefinitionWithProperties> getAllClassDefinitions() {
        List<ClassDefinitionPO> classList = classDefinitionMapper.selectAll();
        Map<String, ClassDefinitionWithProperties> result = new HashMap<>();
        
        for (ClassDefinitionPO classPO : classList) {
            List<ClassPropertyDefinitionPO> properties =
                    classPropertyDefinitionMapper.selectByClassId(classPO.getId());
            
            ClassDefinitionWithProperties withProperties = new ClassDefinitionWithProperties();
            withProperties.setClassDefinition(classPO);
            withProperties.setProperties(properties);
            
            result.put(classPO.getClassName(), withProperties);
        }
        
        return result;
    }
    
    /**
     * 根据命名空间ID查询所有类定义（包含属性）
     * 使用批量查询优化，避免N+1查询问题
     */
    public Map<String, ClassDefinitionWithProperties> getAllClassDefinitionsByNamespaceId(String namespaceId) {
        List<ClassDefinitionPO> classList = classDefinitionMapper.selectByNamespaceId(namespaceId);
        Map<String, ClassDefinitionWithProperties> result = new HashMap<>();
        
        if (classList.isEmpty()) {
            return result;
        }
        
        // 批量查询所有类的属性
        List<String> classIds = classList.stream()
                .map(ClassDefinitionPO::getId)
                .collect(Collectors.toList());
        List<ClassPropertyDefinitionPO> allProperties = classPropertyDefinitionMapper.selectByClassIds(classIds);
        
        // 按classId分组
        Map<String, List<ClassPropertyDefinitionPO>> propertiesMap = allProperties.stream()
                .collect(Collectors.groupingBy(ClassPropertyDefinitionPO::getClassId));
        
        // 组装结果
        for (ClassDefinitionPO classPO : classList) {
            ClassDefinitionWithProperties withProperties = new ClassDefinitionWithProperties();
            withProperties.setClassDefinition(classPO);
            withProperties.setProperties(propertiesMap.getOrDefault(classPO.getId(), List.of()));
            result.put(classPO.getClassName(), withProperties);
        }
        
        return result;
    }
    
    /**
     * 根据类名查询类定义（包含属性）
     * 自动使用当前命名空间
     */
    public ClassDefinitionWithProperties getClassDefinitionByName(String className) {
        String namespaceId = getCurrentNamespaceId();
        ClassDefinitionPO classPO = classDefinitionMapper.selectByClassNameAndNamespaceId(className, namespaceId);
        if (classPO == null) {
            return null;
        }
        
        List<ClassPropertyDefinitionPO> properties = 
                classPropertyDefinitionMapper.selectByClassId(classPO.getId());
        
        ClassDefinitionWithProperties result = new ClassDefinitionWithProperties();
        result.setClassDefinition(classPO);
        result.setProperties(properties);
        
        return result;
    }
    
    /**
     * 查询所有关系定义（包含属性）
     * @deprecated 使用 getAllRelationshipDefinitionsByCurrentNamespace() 代替
     */
    @Deprecated
    public List<RelationshipDefinitionWithProperties> getAllRelationshipDefinitions() {
        List<RelationshipDefinitionPO> relationshipList = relationshipDefinitionMapper.selectAll();
        
        return relationshipList.stream().map(relationshipPO -> {
            List<RelationshipPropertyDefinitionPO> properties =
                    relationshipPropertyDefinitionMapper.selectByRelationshipId(relationshipPO.getId());
            
            RelationshipDefinitionWithProperties withProperties = new RelationshipDefinitionWithProperties();
            withProperties.setRelationshipDefinition(relationshipPO);
            withProperties.setProperties(properties);
            
            return withProperties;
        }).collect(Collectors.toList());
    }
    
    /**
     * 根据命名空间ID查询所有关系定义（包含属性）
     * 使用批量查询优化，避免N+1查询问题
     */
    public List<RelationshipDefinitionWithProperties> getAllRelationshipDefinitionsByNamespaceId(String namespaceId) {
        List<RelationshipDefinitionPO> relationshipList = relationshipDefinitionMapper.selectByNamespaceId(namespaceId);
        
        if (relationshipList.isEmpty()) {
            return List.of();
        }
        
        // 批量查询所有关系的属性
        List<String> relationshipIds = relationshipList.stream()
                .map(RelationshipDefinitionPO::getId)
                .collect(Collectors.toList());
        List<RelationshipPropertyDefinitionPO> allProperties = 
                relationshipPropertyDefinitionMapper.selectByRelationshipIds(relationshipIds);
        
        // 按relationshipId分组
        Map<String, List<RelationshipPropertyDefinitionPO>> propertiesMap = allProperties.stream()
                .collect(Collectors.groupingBy(RelationshipPropertyDefinitionPO::getRelationshipId));
        
        // 组装结果
        return relationshipList.stream().map(relationshipPO -> {
            RelationshipDefinitionWithProperties withProperties = new RelationshipDefinitionWithProperties();
            withProperties.setRelationshipDefinition(relationshipPO);
            withProperties.setProperties(propertiesMap.getOrDefault(relationshipPO.getId(), List.of()));
            return withProperties;
        }).collect(Collectors.toList());
    }
    
    /**
     * 根据起始和结束类ID查询关系定义（包含属性）
     */
    public List<RelationshipDefinitionWithProperties> getRelationshipsByClassIds(
            String startClassId, String endClassId) {
        List<RelationshipDefinitionPO> relationshipList = 
                relationshipDefinitionMapper.selectByStartAndEndClassId(startClassId, endClassId);
        
        return relationshipList.stream().map(relationshipPO -> {
            List<RelationshipPropertyDefinitionPO> properties = 
                    relationshipPropertyDefinitionMapper.selectByRelationshipId(relationshipPO.getId());
            
            RelationshipDefinitionWithProperties withProperties = new RelationshipDefinitionWithProperties();
            withProperties.setRelationshipDefinition(relationshipPO);
            withProperties.setProperties(properties);
            
            return withProperties;
        }).collect(Collectors.toList());
    }
    
    /**
     * 创建类定义（包含属性）
     * 自动设置当前命名空间
     */
    @Transactional(rollbackFor = Exception.class)
    public String createClassDefinition(ClassDefinitionPO classPO, 
                                      List<ClassPropertyDefinitionPO> properties) {
        LocalDateTime now = LocalDateTime.now();

        // 设置业务ID和时间字段和命名空间
        classPO.setId(IdGeneratorUtils.getUlid());
        classPO.setGmtCreated(now);
        classPO.setGmtModified(now);
        classPO.setNamespaceId(getCurrentNamespaceId());

        // 插入类定义
        classDefinitionMapper.insert(classPO);
        String classId = classPO.getId();
        
        // 插入属性定义
        if (properties != null && !properties.isEmpty()) {
            for (ClassPropertyDefinitionPO property : properties) {
                property.setId(IdGeneratorUtils.getUlid());
                property.setClassId(classId);
                property.setGmtCreated(now);
                property.setGmtModified(now);
            }
            classPropertyDefinitionMapper.batchInsert(properties);
        }
        
        return classId;
    }
    
    /**
     * 创建关系定义（包含属性）
     * 自动设置当前命名空间
     */
    @Transactional(rollbackFor = Exception.class)
    public String createRelationshipDefinition(RelationshipDefinitionPO relationshipPO,
                                             List<RelationshipPropertyDefinitionPO> properties) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime maxTime = LocalDateTime.of(9999, 12, 31, 23, 59, 59);
        
        // 设置业务ID和时间字段和命名空间
        relationshipPO.setId(IdGeneratorUtils.getUlid());
        relationshipPO.setGmtCreated(now);
        relationshipPO.setGmtModified(now);
        relationshipPO.setNamespaceId(getCurrentNamespaceId());
        if (relationshipPO.getGmtDeleted() == null) {
            relationshipPO.setGmtDeleted(maxTime);
        }
        
        // 插入关系定义
        relationshipDefinitionMapper.insert(relationshipPO);
        String relationshipId = relationshipPO.getId();
        
        // 插入属性定义
        if (properties != null && !properties.isEmpty()) {
            for (RelationshipPropertyDefinitionPO property : properties) {
                property.setId(IdGeneratorUtils.getUlid());
                property.setRelationshipId(relationshipId);
                property.setGmtCreated(now);
                property.setGmtModified(now);
                if (property.getGmtDeleted() == null) {
                    property.setGmtDeleted(maxTime);
                }
            }
            relationshipPropertyDefinitionMapper.batchInsert(properties);
        }
        
        return relationshipId;
    }
    
    /**
     * 更新类定义
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateClassDefinition(ClassDefinitionPO classPO) {
        classPO.setGmtModified(LocalDateTime.now());
        classDefinitionMapper.updateById(classPO);
    }
    
    /**
     * 删除类的所有属性
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteClassProperties(String classId) {
        LocalDateTime now = LocalDateTime.now();
        List<ClassPropertyDefinitionPO> properties = 
                classPropertyDefinitionMapper.selectByClassId(classId);
        
        for (ClassPropertyDefinitionPO property : properties) {
            classPropertyDefinitionMapper.deleteById(property.getId(), now);
        }
    }
    
    /**
     * 更新类定义（包含属性）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateClassDefinitionWithProperties(ClassDefinitionPO classPO,
                                                    List<ClassPropertyDefinitionPO> properties) {
        // 更新类定义
        updateClassDefinition(classPO);
        
        // 删除旧属性
        deleteClassProperties(classPO.getId());
        
        // 插入新属性
        if (properties != null && !properties.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            
            for (ClassPropertyDefinitionPO property : properties) {
                property.setId(IdGeneratorUtils.getUlid());  // 生成业务ID
                property.setClassId(classPO.getId());
                property.setGmtCreated(now);
                property.setGmtModified(now);
            }
            classPropertyDefinitionMapper.batchInsert(properties);
        }
    }
    
    /**
     * 更新关系定义
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateRelationshipDefinition(RelationshipDefinitionPO relationshipPO) {
        relationshipPO.setGmtModified(LocalDateTime.now());
        relationshipDefinitionMapper.updateById(relationshipPO);
    }
    
    /**
     * 逻辑删除类定义
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteClassDefinition(String id) {
        LocalDateTime now = LocalDateTime.now();
        classDefinitionMapper.deleteById(id, now);
    }
    
    /**
     * 逻辑删除关系定义
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRelationshipDefinition(String id) {
        LocalDateTime now = LocalDateTime.now();
        relationshipDefinitionMapper.deleteById(id, now);
    }
    
    /**
     * 检查类名是否存在（在当前命名空间内）
     */
    public boolean classNameExists(String className) {
        String namespaceId = getCurrentNamespaceId();
        return classDefinitionMapper.existsByClassNameAndNamespaceId(className, namespaceId);
    }
    
    /**
     * 检查关系是否存在（在当前命名空间内）
     */
    public boolean relationshipExists(String startClassId, String endClassId, String relationshipLabel) {
        String namespaceId = getCurrentNamespaceId();
        return relationshipDefinitionMapper.existsWithNamespaceId(startClassId, endClassId, relationshipLabel, namespaceId);
    }
    
    /**
     * 根据类ID和关系标签查询关系定义（包含属性）
     */
    public RelationshipDefinitionWithProperties getRelationshipDefinitionByTypeAndClasses(
            String startClassId, String endClassId, String relationshipLabel) {
        List<RelationshipDefinitionWithProperties> relationships = getRelationshipsByClassIds(startClassId, endClassId);
        
        for (RelationshipDefinitionWithProperties rel : relationships) {
            if (relationshipLabel.equals(rel.getRelationshipDefinition().getRelationshipLabel())) {
                return rel;
            }
        }
        
        return null;
    }
    
    /**
     * 删除关系的所有属性
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRelationshipProperties(String relationshipId) {
        LocalDateTime now = LocalDateTime.now();
        List<RelationshipPropertyDefinitionPO> properties = 
                relationshipPropertyDefinitionMapper.selectByRelationshipId(relationshipId);
        
        for (RelationshipPropertyDefinitionPO property : properties) {
            relationshipPropertyDefinitionMapper.deleteById(property.getId(), now);
        }
    }
    
    /**
     * 更新关系定义（包含属性）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateRelationshipDefinitionWithProperties(RelationshipDefinitionPO relationshipPO,
                                                           List<RelationshipPropertyDefinitionPO> properties) {
        // 更新关系定义
        updateRelationshipDefinition(relationshipPO);
        
        // 删除旧属性
        deleteRelationshipProperties(relationshipPO.getId());
        
        // 插入新属性
        if (properties != null && !properties.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime maxTime = LocalDateTime.of(9999, 12, 31, 23, 59, 59);
            
            for (RelationshipPropertyDefinitionPO property : properties) {
                property.setId(IdGeneratorUtils.getUlid());  // 生成业务ID
                property.setRelationshipId(relationshipPO.getId());
                property.setGmtCreated(now);
                property.setGmtModified(now);
                if (property.getGmtDeleted() == null) {
                    property.setGmtDeleted(maxTime);
                }
            }
            relationshipPropertyDefinitionMapper.batchInsert(properties);
        }
    }
    
    /**
     * 查询所有范围值类（当前命名空间）
     */
    public List<ClassDefinitionPO> getAllScopeClasses() {
        String namespaceId = getCurrentNamespaceId();
        return classDefinitionMapper.selectAllScopeClassesByNamespaceId(namespaceId);
    }
    
    /**
     * 类定义（包含属性）
     */
    public static class ClassDefinitionWithProperties {
        private ClassDefinitionPO classDefinition;
        private List<ClassPropertyDefinitionPO> properties;
        
        public ClassDefinitionPO getClassDefinition() {
            return classDefinition;
        }
        
        public void setClassDefinition(ClassDefinitionPO classDefinition) {
            this.classDefinition = classDefinition;
        }
        
        public List<ClassPropertyDefinitionPO> getProperties() {
            return properties;
        }
        
        public void setProperties(List<ClassPropertyDefinitionPO> properties) {
            this.properties = properties;
        }
    }
    
    /**
     * 关系定义（包含属性）
     */
    public static class RelationshipDefinitionWithProperties {
        private RelationshipDefinitionPO relationshipDefinition;
        private List<RelationshipPropertyDefinitionPO> properties;
        
        public RelationshipDefinitionPO getRelationshipDefinition() {
            return relationshipDefinition;
        }
        
        public void setRelationshipDefinition(RelationshipDefinitionPO relationshipDefinition) {
            this.relationshipDefinition = relationshipDefinition;
        }
        
        public List<RelationshipPropertyDefinitionPO> getProperties() {
            return properties;
        }
        
        public void setProperties(List<RelationshipPropertyDefinitionPO> properties) {
            this.properties = properties;
        }
    }
}

