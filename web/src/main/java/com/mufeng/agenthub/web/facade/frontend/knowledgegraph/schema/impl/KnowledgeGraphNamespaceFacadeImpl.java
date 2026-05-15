package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.impl;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.helper.NamespaceMigrationHelper;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.service.NamespaceService;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.MigrationSummary;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.infrastructure.util.AssertUtils;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.KnowledgeGraphNamespaceFacade;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 命名空间业务外观实现
 *
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@Service
public class KnowledgeGraphNamespaceFacadeImpl implements KnowledgeGraphNamespaceFacade {

    @Resource
    private NamespaceService namespaceService;
    
    @Resource
    private NamespaceMigrationHelper migrationHelper;

    @Override
    public Result<NamespacePO> createNamespace(String namespaceName, String description) {
        AssertUtils.hasText(namespaceName,"命名空间不能为空");
        NamespacePO po = namespaceService.createNamespace(namespaceName, description);
        log.info("创建命名空间成功: {}", namespaceName);
        return Result.success(po);
    }

    @Override
    public Result<List<NamespacePO>> getAllNamespaces() {
        List<NamespacePO> list = namespaceService.getAllNamespaces();
        log.debug("获取所有命名空间，共{}个", list.size());
        return Result.success(list);
    }

    @Override
    public Result<NamespacePO> getNamespaceById(String id) {
        NamespacePO po = namespaceService.getNamespaceById(id);
        if (po == null) {
            return Result.fail("命名空间不存在");
        }
        return Result.success(po);
    }

    @Override
    public Result<NamespacePO> getNamespaceByName(String namespaceName) {
        NamespacePO po = namespaceService.getNamespaceByName(namespaceName);
        if (po == null) {
            return Result.fail("命名空间不存在");
        }
        return Result.success(po);
    }

    @Override
    public Result<NamespacePO> updateNamespace(String id, String namespaceName, String description) {
        NamespacePO po = namespaceService.updateNamespace(id, namespaceName, description);
        log.info("更新命名空间成功: id={}", id);
        return Result.success(po);
    }

    @Override
    public Result<Object> validateNamespaceDeletion(String id) {
        NamespaceService.NamespaceDeletionValidation validation = namespaceService.validateDeletion(id);

        // 构建返回对象
        Map<String, Object> result = new HashMap<>();
        result.put("namespace", validation.getNamespace());
        result.put("hasClasses", validation.isHasClasses());
        result.put("hasRelationships", validation.isHasRelationships());
        result.put("classCount", validation.getClassCount());
        result.put("relationshipCount", validation.getRelationshipCount());
        result.put("canDelete", !validation.isHasClasses() && !validation.isHasRelationships());

        return Result.success(result);
    }

    @Override
    public Result<String> deleteNamespace(String id) {
        namespaceService.deleteNamespace(id);
        log.info("删除命名空间成功: id={}", id);
        return Result.success("命名空间删除成功");
    }
    
    @Override
    public Result<List<String>> previewMigration() {
        log.info("预览命名空间迁移");
        List<String> labels = migrationHelper.getUnmigratedLabels();
        return Result.success(labels);
    }
    
    @Override
    public Result<MigrationSummary> executeMigration() {
        log.info("执行命名空间迁移");
        MigrationSummary summary = migrationHelper.migrateAllToNamespace();
        return Result.success(summary);
    }
}
