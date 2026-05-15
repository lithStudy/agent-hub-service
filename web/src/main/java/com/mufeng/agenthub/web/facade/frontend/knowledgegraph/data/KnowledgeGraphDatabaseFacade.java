package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data;

import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.param.CypherQueryParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.CypherImportResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.CypherQueryResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.MySqlImportResultVO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface KnowledgeGraphDatabaseFacade {

    /**
     * 导出
     * @param namespace
     * @return
     */
    ResponseEntity<byte[]> exportToCypher(String namespace);
    /**
     * 导入Cypher脚本
     * 支持批量导入Cypher命令到Neo4j数据库
     */
    Result<CypherImportResultVO> importCypher(MultipartFile file, String namespace, Boolean validateScript);

    /**
     * 执行Cypher查询
     * 模拟Neo4j客户端，执行Cypher语句并返回图谱信息
     */
    Result<CypherQueryResultVO> executeCypherQuery(CypherQueryParam param);

    /**
     * 导入MySQL脚本
     * 支持批量导入INSERT语句到MySQL数据库，用于线上数据初始化
     */
    Result<MySqlImportResultVO> importMySqlScript(MultipartFile file);

}
