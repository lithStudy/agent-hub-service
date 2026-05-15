package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.MigrationSummary;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import com.mufeng.agenthub.infrastructure.domain.Result;

import java.util.List;

/**
 * 命名空间业务外观接口
 *
 * @author System
 * @since 2025-10-20
 */
public interface KnowledgeGraphNamespaceFacade {
    
    /**
     * 创建命名空间
     */
    Result<NamespacePO> createNamespace(String namespaceName, String description);
    
    /**
     * 获取所有命名空间
     */
    Result<List<NamespacePO>> getAllNamespaces();
    
    /**
     * 根据ID获取命名空间
     */
    Result<NamespacePO> getNamespaceById(String id);
    
    /**
     * 根据名称获取命名空间
     */
    Result<NamespacePO> getNamespaceByName(String namespaceName);
    
    /**
     * 更新命名空间
     */
    Result<NamespacePO> updateNamespace(String id, String namespaceName, String description);
    
    /**
     * 验证命名空间删除前的检查
     */
    Result<Object> validateNamespaceDeletion(String id);
    
    /**
     * 删除命名空间
     */
    Result<String> deleteNamespace(String id);
    
    /**
     * 预览迁移 - 获取待迁移的标签列表
     */
    Result<List<String>> previewMigration();
    
    /**
     * 执行迁移 - 将所有旧标签迁移到新的命名空间格式
     */
    Result<MigrationSummary> executeMigration();
}
