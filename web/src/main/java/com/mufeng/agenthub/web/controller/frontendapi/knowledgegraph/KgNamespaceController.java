package com.mufeng.agenthub.web.controller.frontendapi.knowledgegraph;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.MigrationSummary;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.KnowledgeGraphNamespaceFacade;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 命名空间管理Controller
 *
 * @author System
 * @since 2025-10-20
 */
@Slf4j
@RestController
@RequestMapping("/frontendapi/knowledgegraph/namespace")
public class KgNamespaceController {
    
    @Resource
    private KnowledgeGraphNamespaceFacade knowledgeGraphNamespaceFacade;
    
    /**
     * 创建命名空间
     */
    @PostMapping("/create")
    public Result<NamespacePO> createNamespace(@RequestBody Map<String, String> params) {
        log.info("创建命名空间: {}", params.get("namespaceName"));
        String namespaceName = params.get("namespaceName");
        String description = params.get("description");
        
        return knowledgeGraphNamespaceFacade.createNamespace(namespaceName, description);
    }
    
    /**
     * 获取所有命名空间
     */
    @PostMapping("/list")
    public Result<List<NamespacePO>> getNamespaceList() {
        log.info("获取所有命名空间");
        return knowledgeGraphNamespaceFacade.getAllNamespaces();
    }
    
    /**
     * 根据ID获取命名空间
     */
    @PostMapping("/getById")
    public Result<NamespacePO> getNamespaceById(@RequestBody Map<String, String> params) {
        String id = params.get("id");
        log.info("获取命名空间: id={}", id);
        return knowledgeGraphNamespaceFacade.getNamespaceById(id);
    }
    
    /**
     * 根据名称获取命名空间
     */
    @PostMapping("/getByName")
    public Result<NamespacePO> getNamespaceByName(@RequestBody Map<String, String> params) {
        String namespaceName = params.get("namespaceName");
        log.info("获取命名空间: namespaceName={}", namespaceName);
        return knowledgeGraphNamespaceFacade.getNamespaceByName(namespaceName);
    }
    
    /**
     * 更新命名空间
     */
    @PostMapping("/update")
    public Result<NamespacePO> updateNamespace(@RequestBody Map<String, String> params) {
        String id = params.get("id");
        String namespaceName = params.get("namespaceName");
        String description = params.get("description");
        
        log.info("更新命名空间: id={}, namespaceName={}", id, namespaceName);
        
        if (namespaceName == null || namespaceName.trim().isEmpty()) {
            return Result.fail("命名空间名称不能为空");
        }
        
        return knowledgeGraphNamespaceFacade.updateNamespace(id, namespaceName, description);
    }
    
    /**
     * 验证命名空间删除前的检查
     */
    @PostMapping("/validate-deletion")
    public Result<Object> validateNamespaceDeletion(@RequestBody Map<String, String> params) {
        String id = params.get("id");
        log.info("验证命名空间删除: id={}", id);
        return knowledgeGraphNamespaceFacade.validateNamespaceDeletion(id);
    }
    
    /**
     * 删除命名空间
     */
    @PostMapping("/delete")
    public Result<String> deleteNamespace(@RequestBody Map<String, String> params) {
        String id = params.get("id");
        log.info("删除命名空间: id={}", id);
        return knowledgeGraphNamespaceFacade.deleteNamespace(id);
    }
    
    /**
     * 预览迁移 - 获取待迁移的标签列表
     */
    @PostMapping("/migration/preview")
    public Result<List<String>> previewMigration() {
        log.info("预览命名空间迁移");
        return knowledgeGraphNamespaceFacade.previewMigration();
    }
    
    /**
     * 执行迁移 - 将所有旧标签迁移到新的命名空间格式
     */
    @PostMapping("/migration/execute")
    public Result<MigrationSummary> executeMigration() {
        log.info("执行命名空间迁移");
        return knowledgeGraphNamespaceFacade.executeMigration();
    }
}
