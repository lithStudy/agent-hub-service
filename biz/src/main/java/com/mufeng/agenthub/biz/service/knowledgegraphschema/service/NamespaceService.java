
package com.mufeng.agenthub.biz.service.knowledgegraphschema.service;

import com.mufeng.agenthub.biz.dal.hmschemegraph.po.ClassDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.NamespaceMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.ClassDefinitionMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.RelationshipDefinitionMapper;
import com.mufeng.agenthub.infrastructure.util.IdGeneratorUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 命名空间服务 - 提供命名空间的CRUD和验证逻辑
 *
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Service
public class NamespaceService {
    
    @Resource
    private NamespaceMapper namespaceMapper;
    
    @Resource
    private ClassDefinitionMapper classDefinitionMapper;
    
    @Resource
    private RelationshipDefinitionMapper relationshipDefinitionMapper;
    
    /**
     * 创建命名空间
     */
    public NamespacePO createNamespace(String namespaceName, String description) {
        // 检查命名空间名称是否已存在
        if (namespaceMapper.countByName(namespaceName) > 0) {
            throw new IllegalArgumentException("命名空间 '" + namespaceName + "' 已存在");
        }
        
        LocalDateTime now = LocalDateTime.now();
        NamespacePO po = NamespacePO.builder()
                .id(IdGeneratorUtils.getUlid())  // 生成业务ID
                .namespaceName(namespaceName)
                .description(description)
                .gmtCreated(now)
                .gmtModified(now)
                .gmtDeleted(LocalDateTime.of(9999, 12, 31, 23, 59, 59))
                .isDeleted(0)
                .build();
        
        int result = namespaceMapper.insert(po);
        if (result <= 0) {
            throw new RuntimeException("创建命名空间失败");
        }
        
        log.info("创建命名空间成功: {} (ID: {})", namespaceName, po.getId());
        return po;
    }
    
    /**
     * 更新命名空间
     */
    public NamespacePO updateNamespace(String id, String namespaceName, String description) {
        NamespacePO existing = namespaceMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("命名空间不存在");
        }
        
        // 如果修改了名称，检查新名称是否已存在
        if (!existing.getNamespaceName().equals(namespaceName) && 
            namespaceMapper.countByName(namespaceName) > 0) {
            throw new IllegalArgumentException("命名空间 '" + namespaceName + "' 已存在");
        }
        
        LocalDateTime now = LocalDateTime.now();
        NamespacePO po = NamespacePO.builder()
                .id(id)
                .namespaceName(namespaceName)
                .description(description)
                .gmtCreated(existing.getGmtCreated())
                .gmtModified(now)
                .gmtDeleted(existing.getGmtDeleted())
                .isDeleted(existing.getIsDeleted())
                .build();
        
        int result = namespaceMapper.updateById(po);
        if (result <= 0) {
            throw new RuntimeException("更新命名空间失败");
        }
        
        log.info("更新命名空间成功: {} -> {}", existing.getNamespaceName(), namespaceName);
        return po;
    }
    
    /**
     * 删除命名空间前的验证
     */
    public NamespaceDeletionValidation validateDeletion(String id) {
        NamespacePO namespace = namespaceMapper.selectById(id);
        if (namespace == null || namespace.getIsDeleted() == 1) {
            throw new IllegalArgumentException("命名空间不存在或已删除");
        }
        
        // 查询该命名空间下是否有类定义
        List<ClassDefinitionPO> classes = classDefinitionMapper.selectByNamespaceId(id);
        
        // 查询该命名空间下是否有关系定义
        List<RelationshipDefinitionPO> relationships = relationshipDefinitionMapper.selectByNamespaceId(id);
        
        NamespaceDeletionValidation validation = new NamespaceDeletionValidation();
        validation.setNamespace(namespace);
        validation.setHasClasses(classes != null && !classes.isEmpty());
        validation.setHasRelationships(relationships != null && !relationships.isEmpty());
        validation.setClassCount(classes != null ? classes.size() : 0);
        validation.setRelationshipCount(relationships != null ? relationships.size() : 0);
        
        return validation;
    }
    
    /**
     * 删除命名空间
     */
    public void deleteNamespace(String id) {
        NamespaceDeletionValidation validation = validateDeletion(id);
        
        if (validation.isHasClasses() || validation.isHasRelationships()) {
            throw new IllegalArgumentException(
                String.format("无法删除命名空间：包含 %d 个类定义和 %d 个关系定义", 
                    validation.getClassCount(), validation.getRelationshipCount())
            );
        }
        
        LocalDateTime now = LocalDateTime.now();
        int result = namespaceMapper.deleteById(id, now, 1);
        if (result <= 0) {
            throw new RuntimeException("删除命名空间失败");
        }
        
        log.info("删除命名空间成功: id={}", id);
    }
    
    /**
     * 获取所有命名空间
     */
    public List<NamespacePO> getAllNamespaces() {
        return namespaceMapper.selectAll();
    }
    
    /**
     * 根据ID获取命名空间
     */
    public NamespacePO getNamespaceById(String id) {
        return namespaceMapper.selectById(id);
    }
    
    /**
     * 根据名称获取命名空间
     */
    public NamespacePO getNamespaceByName(String namespaceName) {
        return namespaceMapper.selectByName(namespaceName);
    }
    
    /**
     * 检查命名空间是否存在
     */
    public boolean namespaceExists(String namespaceName) {
        return namespaceMapper.countByName(namespaceName) > 0;
    }
    
    /**
     * 命名空间删除前的验证信息
     */
    public static class NamespaceDeletionValidation {
        private NamespacePO namespace;
        private boolean hasClasses;
        private boolean hasRelationships;
        private int classCount;
        private int relationshipCount;
        
        // Getters and Setters
        public NamespacePO getNamespace() {
            return namespace;
        }
        
        public void setNamespace(NamespacePO namespace) {
            this.namespace = namespace;
        }
        
        public boolean isHasClasses() {
            return hasClasses;
        }
        
        public void setHasClasses(boolean hasClasses) {
            this.hasClasses = hasClasses;
        }
        
        public boolean isHasRelationships() {
            return hasRelationships;
        }
        
        public void setHasRelationships(boolean hasRelationships) {
            this.hasRelationships = hasRelationships;
        }
        
        public int getClassCount() {
            return classCount;
        }
        
        public void setClassCount(int classCount) {
            this.classCount = classCount;
        }
        
        public int getRelationshipCount() {
            return relationshipCount;
        }
        
        public void setRelationshipCount(int relationshipCount) {
            this.relationshipCount = relationshipCount;
        }
    }
}