package com.mufeng.agenthub.web.controller.frontendapi.knowledgegraph;

import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.KnowledgeGraphDatabaseFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.param.CypherQueryParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.CypherImportResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.CypherQueryResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.MySqlImportResultVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Neo4j数据导出控制器
 * 提供Neo4j数据导出为Cypher脚本的REST API接口
 *
 * @author System
 * @since 2025-01-21
 */
@Slf4j
@RestController
@RequestMapping("/frontendapi/knowledgegraph/data")
@CrossOrigin(origins = "*")
public class KgDataExportImportController {

    @Resource
    private KnowledgeGraphDatabaseFacade knowledgeGraphDatabaseFacade;
    
    /**
     * 导出Neo4j数据为Cypher脚本
     *
     * @param namespace 命名空间过滤，可选参数
     * @return Cypher脚本文件下载
     */
    @GetMapping("/cypher/export")
    public ResponseEntity<byte[]> exportToCypher(
            @RequestParam(value = "namespace", required = false) String namespace) {
        return knowledgeGraphDatabaseFacade.exportToCypher(namespace);
    }
    

    /**
     * 导入Cypher脚本
     * 支持批量导入Cypher命令到Neo4j数据库
     */
    @PostMapping("/cypher/import")
    @Operation(summary = "导入Cypher脚本",
            description = "支持导入一个较大的Cypher文件，文件内容为多条Cypher命令。" +
                    "每条命令以分号(;)结尾，支持基本的语法验证。")
    public Result<CypherImportResultVO> importCypher(@RequestParam("file") MultipartFile file,
                                                     @RequestParam(value = "namespace", required = false) String namespace,
                                                     @RequestParam(value = "validateScript", required = false, defaultValue = "true") Boolean validateScript) {
        return knowledgeGraphDatabaseFacade.importCypher(file,namespace,validateScript);
    }
    
    /**
     * 执行Cypher查询
     * 模拟Neo4j客户端，执行Cypher语句并返回图谱信息
     */
    @PostMapping("/cypher/query")
    @Operation(summary = "执行Cypher查询",
            description = "模拟Neo4j客户端，执行Cypher查询语句并返回图谱信息。" +
                    "支持查询节点、关系和路径，结果会自动转换为图谱格式。")
    public Result<CypherQueryResultVO> executeCypherQuery(@Valid @RequestBody CypherQueryParam param) {
        return knowledgeGraphDatabaseFacade.executeCypherQuery(param);
    }

    /**
     * 导入MySQL脚本
     * 支持批量导入INSERT语句到MySQL数据库，用于线上数据初始化
     */
    @PostMapping("/mysql/import")
    @Operation(summary = "导入MySQL脚本",
            description = "支持导入一个较大的SQL文件，文件内容为多条INSERT语句。" +
                    "每条语句以分号(;)结尾，仅执行INSERT语句，用于线上数据初始化。")
    public Result<MySqlImportResultVO> importMySqlScript(@RequestParam("file") MultipartFile file) {
        return knowledgeGraphDatabaseFacade.importMySqlScript(file);
    }
}
