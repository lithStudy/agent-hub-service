package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.impl;

import com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage.CypherExportService;
import com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage.CypherImportService;
import com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage.model.CypherImportResultModel;
import com.mufeng.agenthub.biz.service.hmschemegraph.KnowledgeGraphRepository;
import com.mufeng.agenthub.biz.service.hmschemegraph.MySqlScriptImportService;
import com.mufeng.agenthub.infrastructure.domain.Result;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.KnowledgeGraphDatabaseFacade;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.param.CypherQueryParam;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.CypherImportResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.CypherQueryResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.MySqlImportResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.transform.KgEnhancementTransform;
import io.micrometer.common.util.StringUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
public class KnowledgeGraphDatabaseFacadeImpl implements KnowledgeGraphDatabaseFacade {

    @Resource
    private CypherImportService cypherImportService;

    @Resource
    private CypherExportService cypherExportService;

    @Resource
    private KnowledgeGraphRepository knowledgeGraphRepository;

    @Resource
    private MySqlScriptImportService mySqlScriptImportService;

    @Override
    public ResponseEntity<byte[]> exportToCypher(String namespace) {
        log.info("开始导出Neo4j数据为Cypher脚本，命名空间: {}", namespace);

        // 调用服务层生成Cypher脚本
        String cypherScript = cypherExportService.exportToCypher(namespace);

        if (cypherScript == null || cypherScript.trim().isEmpty()) {
            log.warn("生成的Cypher脚本为空");
            return ResponseEntity.badRequest()
                    .body("导出失败：生成的脚本为空".getBytes(StandardCharsets.UTF_8));
        }

        // 生成文件名
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName;
        if (namespace != null && !namespace.trim().isEmpty()) {
            fileName = String.format("neo4j_export_%s_%s.cypher", namespace, timestamp);
        } else {
            fileName = String.format("neo4j_export_all_%s.cypher", timestamp);
        }

        // 设置响应头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", fileName);
        headers.setContentLength(cypherScript.getBytes(StandardCharsets.UTF_8).length);

        log.info("Cypher脚本导出成功，文件名: {}, 大小: {} 字节", fileName, cypherScript.length());

        return ResponseEntity.ok()
                .headers(headers)
                .body(cypherScript.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Result<CypherImportResultVO> importCypher(MultipartFile file, String namespace, Boolean validateScript) {
        log.info("Cypher脚本导入开始 - 命名空间: {}", namespace);

        if (file == null || file.isEmpty()) {
            return Result.fail("上传的文件不能为空");
        }

        log.info("收到Cypher文件导入请求，文件名: {}, 文件大小: {} 字节, 命名空间: {}",
                file.getOriginalFilename(), file.getSize(), namespace);

        // 检查文件大小（限制100MB）
        long maxFileSize = 100 * 1024 * 1024;
        if (file.getSize() > maxFileSize) {
            return Result.fail("文件过大，最大支持100MB");
        }

        // 读取文件内容
        String cypherContent = null;
        try {
            cypherContent = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        if (StringUtils.isEmpty(cypherContent)) {
            return Result.fail("没有文件内容");
        }
        // 调用Service层执行导入
        CypherImportResultModel cypherImportResultModel = cypherImportService.importCypher(cypherContent, namespace, validateScript);
        CypherImportResultVO result = KgEnhancementTransform.transImport(cypherImportResultModel);
        if (result.getSuccess() != null && result.getSuccess()) {
            log.info("Cypher脚本导入成功，成功语句数: {}", result.getSuccessCount());
            return Result.success(result);
        } else {
            log.warn("Cypher脚本导入失败或部分失败，成功: {}, 失败: {}", result.getSuccessCount(), result.getFailureCount());
            return Result.fail("Cypher脚本导入失败: " + (result.getErrors() != null && !result.getErrors().isEmpty()
                    ? result.getErrors().get(0).getErrorMessage()
                    : "未知错误"));
        }

    }

    @Override
    public Result<CypherQueryResultVO> executeCypherQuery(CypherQueryParam param) {
        log.info("执行Cypher语句: {}", param.getCypher());
        
        try {
            String cypher = param.getCypher();
            Map<String, Object> parameters = param.getParameters() != null ? param.getParameters() : Collections.emptyMap();
            
            // 分割多条命令（以分号分隔）
            String[] commands = splitCypherCommands(cypher);
            int commandCount = commands.length;
            
            log.info("检测到{}条Cypher命令", commandCount);
            
            // 分别处理每条命令
            List<Map<String, Object>> allRecords = new ArrayList<>();
            Set<CypherQueryResultVO.GraphNodeVO> nodeSet = new LinkedHashSet<>();
            Set<CypherQueryResultVO.GraphEdgeVO> edgeSet = new LinkedHashSet<>();
            int totalAffectedRows = 0;
            boolean hasWriteOperation = false;
            boolean hasQueryOperation = false;
            
            // 存储每个命令的单独结果
            List<CypherQueryResultVO.CommandResult> commandResults = new ArrayList<>();
            
            for (int i = 0; i < commands.length; i++) {
                String command = commands[i].trim();
                if (command.isEmpty()) {
                    continue;
                }
                
                boolean isWrite = isWriteOperation(command);
                
                if (isWrite) {
                    // 执行写操作
                    hasWriteOperation = true;
                    log.info("执行第{}条写操作命令: {}", i + 1, command);
                    int affectedRows = knowledgeGraphRepository.executeWrite(command, parameters);
                    totalAffectedRows += affectedRows;
                    log.info("第{}条命令影响{}行", i + 1, affectedRows);
                    
                    // 为写操作创建命令结果
                    CypherQueryResultVO.CommandResult commandResult = CypherQueryResultVO.CommandResult.builder()
                            .index(i + 1)
                            .command(command)
                            .isWriteOperation(true)
                            .affectedRows(affectedRows)
                            .records(Collections.emptyList())
                            .recordCount(0)
                            .nodes(Collections.emptyList())
                            .edges(Collections.emptyList())
                            .nodeCount(0)
                            .edgeCount(0)
                            .build();
                    commandResults.add(commandResult);
                } else {
                    // 执行查询操作
                    hasQueryOperation = true;
                    
                    // 确保查询命令有LIMIT限制（默认20）
                    String commandWithLimit = ensureQueryHasLimit(command, 20);
                    if (!commandWithLimit.equals(command)) {
                        log.info("为第{}条查询命令添加LIMIT限制: {}", i + 1, commandWithLimit);
                    }
                    
                    log.info("执行第{}条查询命令: {}", i + 1, commandWithLimit);
                    List<Map<String, Object>> rawRecords = knowledgeGraphRepository.executeQuery(commandWithLimit, parameters);
                    
                    // 为当前查询命令单独提取图谱元素
                    Set<CypherQueryResultVO.GraphNodeVO> commandNodeSet = new LinkedHashSet<>();
                    Set<CypherQueryResultVO.GraphEdgeVO> commandEdgeSet = new LinkedHashSet<>();
                    List<Map<String, Object>> commandRecords = new ArrayList<>();
                    
                    for (Map<String, Object> record : rawRecords) {
                        // 提取图谱元素（同时添加到全局集合和命令集合）
                        extractGraphElements(record, nodeSet, edgeSet);
                        extractGraphElements(record, commandNodeSet, commandEdgeSet);
                        
                        // 将记录中的 Neo4j 对象转换为可序列化的 Map
                        Map<String, Object> serializableRecord = convertRecordToSerializable(record);
                        allRecords.add(serializableRecord);
                        commandRecords.add(serializableRecord);
                    }
                    
                    // 为查询操作创建命令结果（保存添加了LIMIT后的命令）
                    CypherQueryResultVO.CommandResult commandResult = CypherQueryResultVO.CommandResult.builder()
                            .index(i + 1)
                            .command(commandWithLimit)
                            .isWriteOperation(false)
                            .affectedRows(null)
                            .records(commandRecords)
                            .recordCount(commandRecords.size())
                            .nodes(new ArrayList<>(commandNodeSet))
                            .edges(new ArrayList<>(commandEdgeSet))
                            .nodeCount(commandNodeSet.size())
                            .edgeCount(commandEdgeSet.size())
                            .build();
                    commandResults.add(commandResult);
                }
            }
            
            // 构建结果
            CypherQueryResultVO result = CypherQueryResultVO.builder()
                    .records(allRecords)
                    .nodes(new ArrayList<>(nodeSet))
                    .edges(new ArrayList<>(edgeSet))
                    .recordCount(allRecords.size())
                    .nodeCount(nodeSet.size())
                    .edgeCount(edgeSet.size())
                    .isWriteOperation(hasWriteOperation)
                    .affectedRows(hasWriteOperation ? totalAffectedRows : null)
                    .commandCount(commandCount)
                    .commandResults(commandResults)
                    .build();
            
            if (hasWriteOperation && hasQueryOperation) {
                log.info("Cypher混合操作完成，共{}条命令，影响{}行，返回{}条记录，{}个节点，{}条边", 
                        commandCount, totalAffectedRows, result.getRecordCount(), 
                        result.getNodeCount(), result.getEdgeCount());
            } else if (hasWriteOperation) {
                log.info("Cypher写操作完成，共{}条命令，影响{}行", commandCount, totalAffectedRows);
            } else {
                log.info("Cypher查询完成，共{}条命令，返回{}条记录，{}个节点，{}条边", 
                        commandCount, result.getRecordCount(), result.getNodeCount(), result.getEdgeCount());
            }
            
            return Result.success(result);
        } catch (Exception e) {
            log.error("执行Cypher语句失败", e);
            String errorMessage = extractDetailedErrorMessage(e);
            return Result.fail(errorMessage);
        }
    }
    
    /**
     * 分割Cypher命令（以分号分隔，但需要考虑字符串中的分号）
     * 如果分割后的片段只包含RETURN子句的后续部分（如LIMIT、ORDER BY、SKIP），会合并到前一条命令
     */
    private String[] splitCypherCommands(String cypher) {
        if (cypher == null || cypher.trim().isEmpty()) {
            return new String[0];
        }
        
        List<String> commands = new ArrayList<>();
        StringBuilder currentCommand = new StringBuilder();
        boolean inString = false;
        char stringChar = 0;
        
        for (int i = 0; i < cypher.length(); i++) {
            char c = cypher.charAt(i);
            
            // 检测字符串开始/结束
            if ((c == '\'' || c == '"') && (i == 0 || cypher.charAt(i - 1) != '\\')) {
                if (!inString) {
                    inString = true;
                    stringChar = c;
                } else if (c == stringChar) {
                    inString = false;
                    stringChar = 0;
                }
            }
            
            // 如果不在字符串中，遇到分号则分割命令
            if (!inString && c == ';') {
                String command = currentCommand.toString().trim();
                if (!command.isEmpty()) {
                    commands.add(command);
                }
                currentCommand = new StringBuilder();
            } else {
                currentCommand.append(c);
            }
        }
        
        // 添加最后一条命令
        String lastCommand = currentCommand.toString().trim();
        if (!lastCommand.isEmpty()) {
            commands.add(lastCommand);
        }
        
        // 合并RETURN子句的后续部分（LIMIT、ORDER BY、SKIP等）
        return mergeReturnClauses(commands);
    }
    
    /**
     * 合并RETURN子句的后续部分（LIMIT、ORDER BY、SKIP等）到前一条命令
     */
    private String[] mergeReturnClauses(List<String> commands) {
        if (commands.isEmpty()) {
            return new String[0];
        }
        
        List<String> mergedCommands = new ArrayList<>();
        String[] returnClauseKeywords = {"LIMIT", "ORDER", "SKIP"};
        
        for (int i = 0; i < commands.size(); i++) {
            String command = commands.get(i).trim();
            String upperCommand = command.toUpperCase();
            
            // 检查是否以RETURN子句的后续关键字开头
            boolean isReturnClause = false;
            for (String keyword : returnClauseKeywords) {
                if (upperCommand.startsWith(keyword)) {
                    isReturnClause = true;
                    break;
                }
            }
            
            // 如果是RETURN子句的后续部分，且前一条命令存在，则合并
            if (isReturnClause && !mergedCommands.isEmpty()) {
                String lastCommand = mergedCommands.get(mergedCommands.size() - 1);
                mergedCommands.set(mergedCommands.size() - 1, lastCommand + " " + command);
            } else {
                mergedCommands.add(command);
            }
        }
        
        return mergedCommands.toArray(new String[0]);
    }
    
    /**
     * 为查询命令添加LIMIT限制（如果还没有的话）
     * 默认LIMIT为20
     */
    private String ensureQueryHasLimit(String command, int defaultLimit) {
        if (command == null || command.trim().isEmpty()) {
            return command;
        }
        
        String trimmedCommand = command.trim();
        
        // 如果是写操作，不添加LIMIT
        if (isWriteOperation(trimmedCommand)) {
            return trimmedCommand;
        }
        
        // 检查是否已经有LIMIT子句（不区分大小写）
        // 匹配格式：LIMIT 数字（可能在末尾，可能有分号）
        java.util.regex.Pattern limitPattern = java.util.regex.Pattern.compile(
            "\\s+LIMIT\\s+\\d+\\s*$", 
            java.util.regex.Pattern.CASE_INSENSITIVE
        );
        
        if (limitPattern.matcher(trimmedCommand).find()) {
            // 已经有LIMIT，直接返回
            return trimmedCommand;
        }
        
        // 检查是否有ORDER BY子句
        java.util.regex.Pattern orderByPattern = java.util.regex.Pattern.compile(
            "\\s+ORDER\\s+BY\\s+.*$", 
            java.util.regex.Pattern.CASE_INSENSITIVE
        );
        
        java.util.regex.Matcher orderByMatcher = orderByPattern.matcher(trimmedCommand);
        if (orderByMatcher.find()) {
            // 有ORDER BY，检查ORDER BY之后是否有LIMIT
            String orderByPart = orderByMatcher.group();
            if (limitPattern.matcher(orderByPart).find()) {
                // ORDER BY之后已经有LIMIT，直接返回
                return trimmedCommand;
            }
            // ORDER BY之后没有LIMIT，在末尾添加
            return trimmedCommand + " LIMIT " + defaultLimit;
        }
        
        // 没有ORDER BY，直接在末尾添加LIMIT
        return trimmedCommand + " LIMIT " + defaultLimit;
    }
    
    /**
     * 检测是否为写操作
     */
    private boolean isWriteOperation(String cypher) {
        if (cypher == null || cypher.trim().isEmpty()) {
            return false;
        }
        
        // 转换为大写以便匹配（但保留原始字符串用于执行）
        String upperCypher = cypher.toUpperCase();
        
        // 检测写操作关键字（排除在注释和字符串中的情况）
        String[] writeKeywords = {"CREATE", "DELETE", "DETACH DELETE", "SET", "REMOVE", "MERGE", "DROP"};
        
        for (String keyword : writeKeywords) {
            // 使用正则表达式匹配关键字，确保不在字符串或注释中
            String pattern = "\\b" + keyword + "\\b";
            if (java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.CASE_INSENSITIVE)
                    .matcher(cypher).find()) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 从查询结果记录中提取节点和边
     * Neo4j查询结果可能包含Node、Relationship、Path对象，需要通过反射或类型检查来识别
     */
    private void extractGraphElements(Map<String, Object> record, 
                                     Set<CypherQueryResultVO.GraphNodeVO> nodeSet,
                                     Set<CypherQueryResultVO.GraphEdgeVO> edgeSet) {
        for (Map.Entry<String, Object> entry : record.entrySet()) {
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            
            String className = value.getClass().getName();
            
            // 检查是否是Neo4j Node对象（通过类名判断）
            if (className.contains("InternalNode") || className.contains("Node")) {
                extractNodeFromObject(value, nodeSet);
            }
            // 检查是否是Neo4j Relationship对象
            else if (className.contains("InternalRelationship") || className.contains("Relationship")) {
                extractEdgeFromObject(value, edgeSet);
            }
            // 检查是否是Neo4j Path对象
            else if (className.contains("Path")) {
                extractPathFromObject(value, nodeSet, edgeSet);
            }
            // 处理集合（可能包含节点或关系）
            else if (value instanceof Collection) {
                Collection<?> collection = (Collection<?>) value;
                for (Object item : collection) {
                    extractGraphElementsFromValue(item, nodeSet, edgeSet);
                }
            }
            // 处理Map（可能包含节点或关系）
            else if (value instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) value;
                for (Object mapValue : map.values()) {
                    extractGraphElementsFromValue(mapValue, nodeSet, edgeSet);
                }
            }
        }
    }
    
    /**
     * 从值中提取图谱元素（递归处理）
     */
    private void extractGraphElementsFromValue(Object value, 
                                              Set<CypherQueryResultVO.GraphNodeVO> nodeSet,
                                              Set<CypherQueryResultVO.GraphEdgeVO> edgeSet) {
        if (value == null) {
            return;
        }
        
        String className = value.getClass().getName();
        if (className.contains("InternalNode") || className.contains("Node")) {
            extractNodeFromObject(value, nodeSet);
        } else if (className.contains("InternalRelationship") || className.contains("Relationship")) {
            extractEdgeFromObject(value, edgeSet);
        } else if (className.contains("Path")) {
            extractPathFromObject(value, nodeSet, edgeSet);
        }
    }
    
    /**
     * 从Node对象中提取节点信息（使用反射）
     */
    private void extractNodeFromObject(Object nodeObj, Set<CypherQueryResultVO.GraphNodeVO> nodeSet) {
        try {
            // 使用反射获取节点信息
            java.lang.reflect.Method idMethod = nodeObj.getClass().getMethod("id");
            Object idObj = idMethod.invoke(nodeObj);
            String nodeId = String.valueOf(idObj);
            
            // 获取标签
            java.lang.reflect.Method labelsMethod = nodeObj.getClass().getMethod("labels");
            Object labelsObj = labelsMethod.invoke(nodeObj);
            String label = "Unknown";
            if (labelsObj instanceof Iterable) {
                Iterable<?> labels = (Iterable<?>) labelsObj;
                if (labels.iterator().hasNext()) {
                    label = String.valueOf(labels.iterator().next());
                }
            }
            
            // 获取属性
            java.lang.reflect.Method asMapMethod = nodeObj.getClass().getMethod("asMap");
            @SuppressWarnings("unchecked")
            Map<String, Object> properties = (Map<String, Object>) asMapMethod.invoke(nodeObj);
            
            // 获取显示名称
            String displayLabel = properties.containsKey("name") 
                    ? String.valueOf(properties.get("name"))
                    : label;
            
            CypherQueryResultVO.GraphNodeVO nodeVO = CypherQueryResultVO.GraphNodeVO.builder()
                    .id(nodeId)
                    .label(displayLabel)
                    .type(label)
                    .properties(new HashMap<>(properties))
                    .build();
            
            nodeSet.add(nodeVO);
        } catch (Exception e) {
            log.warn("提取节点信息失败: {}", e.getMessage());
        }
    }
    
    /**
     * 从Relationship对象中提取边信息（使用反射）
     */
    private void extractEdgeFromObject(Object relObj, Set<CypherQueryResultVO.GraphEdgeVO> edgeSet) {
        try {
            // 使用反射获取关系信息
            java.lang.reflect.Method idMethod = relObj.getClass().getMethod("id");
            Object idObj = idMethod.invoke(relObj);
            String edgeId = String.valueOf(idObj);
            
            java.lang.reflect.Method startNodeIdMethod = relObj.getClass().getMethod("startNodeId");
            Object startIdObj = startNodeIdMethod.invoke(relObj);
            String sourceId = String.valueOf(startIdObj);
            
            java.lang.reflect.Method endNodeIdMethod = relObj.getClass().getMethod("endNodeId");
            Object endIdObj = endNodeIdMethod.invoke(relObj);
            String targetId = String.valueOf(endIdObj);
            
            java.lang.reflect.Method typeMethod = relObj.getClass().getMethod("type");
            String type = String.valueOf(typeMethod.invoke(relObj));
            
            // 获取属性
            java.lang.reflect.Method asMapMethod = relObj.getClass().getMethod("asMap");
            @SuppressWarnings("unchecked")
            Map<String, Object> properties = (Map<String, Object>) asMapMethod.invoke(relObj);
            
            CypherQueryResultVO.GraphEdgeVO edgeVO = CypherQueryResultVO.GraphEdgeVO.builder()
                    .id(edgeId)
                    .source(sourceId)
                    .target(targetId)
                    .type(type)
                    .properties(new HashMap<>(properties))
                    .build();
            
            edgeSet.add(edgeVO);
        } catch (Exception e) {
            log.warn("提取边信息失败: {}", e.getMessage());
        }
    }
    
    /**
     * 从Path对象中提取节点和边（使用反射）
     */
    private void extractPathFromObject(Object pathObj, 
                                      Set<CypherQueryResultVO.GraphNodeVO> nodeSet,
                                      Set<CypherQueryResultVO.GraphEdgeVO> edgeSet) {
        try {
            // 获取路径中的节点
            java.lang.reflect.Method nodesMethod = pathObj.getClass().getMethod("nodes");
            Object nodesObj = nodesMethod.invoke(pathObj);
            if (nodesObj instanceof Iterable) {
                Iterable<?> nodes = (Iterable<?>) nodesObj;
                for (Object node : nodes) {
                    extractNodeFromObject(node, nodeSet);
                }
            }
            
            // 获取路径中的关系
            java.lang.reflect.Method relationshipsMethod = pathObj.getClass().getMethod("relationships");
            Object relsObj = relationshipsMethod.invoke(pathObj);
            if (relsObj instanceof Iterable) {
                Iterable<?> rels = (Iterable<?>) relsObj;
                for (Object rel : rels) {
                    extractEdgeFromObject(rel, edgeSet);
                }
            }
        } catch (Exception e) {
            log.warn("提取路径信息失败: {}", e.getMessage());
        }
    }
    
    /**
     * 将记录中的 Neo4j 对象转换为可序列化的 Map
     * 这样前端才能正确显示表格数据
     */
    private Map<String, Object> convertRecordToSerializable(Map<String, Object> record) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        for (Map.Entry<String, Object> entry : record.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            
            if (value == null) {
                result.put(key, null);
            } else {
                String className = value.getClass().getName();
                
                // 处理 Neo4j Node 对象
                if (className.contains("InternalNode") || className.contains("Node")) {
                    result.put(key, convertNodeToMap(value));
                }
                // 处理 Neo4j Relationship 对象
                else if (className.contains("InternalRelationship") || className.contains("Relationship")) {
                    result.put(key, convertRelationshipToMap(value));
                }
                // 处理 Neo4j Path 对象
                else if (className.contains("Path")) {
                    result.put(key, convertPathToMap(value));
                }
                // 处理集合
                else if (value instanceof Collection) {
                    Collection<?> collection = (Collection<?>) value;
                    List<Object> list = new ArrayList<>();
                    for (Object item : collection) {
                        list.add(convertValueToSerializable(item));
                    }
                    result.put(key, list);
                }
                // 处理 Map
                else if (value instanceof Map) {
                    Map<?, ?> map = (Map<?, ?>) value;
                    Map<String, Object> serializableMap = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> mapEntry : map.entrySet()) {
                        serializableMap.put(String.valueOf(mapEntry.getKey()), 
                                          convertValueToSerializable(mapEntry.getValue()));
                    }
                    result.put(key, serializableMap);
                }
                // 其他基本类型直接使用
                else {
                    result.put(key, value);
                }
            }
        }
        
        return result;
    }
    
    /**
     * 将值转换为可序列化的对象
     */
    private Object convertValueToSerializable(Object value) {
        if (value == null) {
            return null;
        }
        
        String className = value.getClass().getName();
        if (className.contains("InternalNode") || className.contains("Node")) {
            return convertNodeToMap(value);
        } else if (className.contains("InternalRelationship") || className.contains("Relationship")) {
            return convertRelationshipToMap(value);
        } else if (className.contains("Path")) {
            return convertPathToMap(value);
        } else if (value instanceof Collection) {
            Collection<?> collection = (Collection<?>) value;
            List<Object> list = new ArrayList<>();
            for (Object item : collection) {
                list.add(convertValueToSerializable(item));
            }
            return list;
        } else if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.put(String.valueOf(entry.getKey()), convertValueToSerializable(entry.getValue()));
            }
            return result;
        } else {
            return value;
        }
    }
    
    /**
     * 将 Node 对象转换为 Map
     */
    private Map<String, Object> convertNodeToMap(Object nodeObj) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            // 获取节点ID
            java.lang.reflect.Method idMethod = nodeObj.getClass().getMethod("id");
            Object idObj = idMethod.invoke(nodeObj);
            result.put("_id", String.valueOf(idObj));
            
            // 获取标签
            java.lang.reflect.Method labelsMethod = nodeObj.getClass().getMethod("labels");
            Object labelsObj = labelsMethod.invoke(nodeObj);
            List<String> labels = new ArrayList<>();
            if (labelsObj instanceof Iterable) {
                Iterable<?> labelIterable = (Iterable<?>) labelsObj;
                for (Object label : labelIterable) {
                    labels.add(String.valueOf(label));
                }
            }
            result.put("_labels", labels);
            
            // 获取属性
            java.lang.reflect.Method asMapMethod = nodeObj.getClass().getMethod("asMap");
            @SuppressWarnings("unchecked")
            Map<String, Object> properties = (Map<String, Object>) asMapMethod.invoke(nodeObj);
            result.putAll(properties);
            
            // 添加显示名称
            String displayLabel = properties.containsKey("name") 
                    ? String.valueOf(properties.get("name"))
                    : (labels.isEmpty() ? "Node" : labels.get(0));
            result.put("_displayLabel", displayLabel);
        } catch (Exception e) {
            log.warn("转换Node对象失败: {}", e.getMessage());
            result.put("_error", "无法转换节点对象: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 将 Relationship 对象转换为 Map
     */
    private Map<String, Object> convertRelationshipToMap(Object relObj) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            // 获取关系ID
            java.lang.reflect.Method idMethod = relObj.getClass().getMethod("id");
            Object idObj = idMethod.invoke(relObj);
            result.put("_id", String.valueOf(idObj));
            
            // 获取起始节点ID
            java.lang.reflect.Method startNodeIdMethod = relObj.getClass().getMethod("startNodeId");
            Object startIdObj = startNodeIdMethod.invoke(relObj);
            result.put("_startNodeId", String.valueOf(startIdObj));
            
            // 获取结束节点ID
            java.lang.reflect.Method endNodeIdMethod = relObj.getClass().getMethod("endNodeId");
            Object endIdObj = endNodeIdMethod.invoke(relObj);
            result.put("_endNodeId", String.valueOf(endIdObj));
            
            // 获取关系类型
            java.lang.reflect.Method typeMethod = relObj.getClass().getMethod("type");
            String type = String.valueOf(typeMethod.invoke(relObj));
            result.put("_type", type);
            
            // 获取属性
            java.lang.reflect.Method asMapMethod = relObj.getClass().getMethod("asMap");
            @SuppressWarnings("unchecked")
            Map<String, Object> properties = (Map<String, Object>) asMapMethod.invoke(relObj);
            result.putAll(properties);
        } catch (Exception e) {
            log.warn("转换Relationship对象失败: {}", e.getMessage());
            result.put("_error", "无法转换关系对象: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 将 Path 对象转换为 Map
     */
    private Map<String, Object> convertPathToMap(Object pathObj) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            // 获取路径中的节点
            java.lang.reflect.Method nodesMethod = pathObj.getClass().getMethod("nodes");
            Object nodesObj = nodesMethod.invoke(pathObj);
            List<Map<String, Object>> nodes = new ArrayList<>();
            if (nodesObj instanceof Iterable) {
                Iterable<?> nodeIterable = (Iterable<?>) nodesObj;
                for (Object node : nodeIterable) {
                    nodes.add(convertNodeToMap(node));
                }
            }
            result.put("_nodes", nodes);
            
            // 获取路径中的关系
            java.lang.reflect.Method relationshipsMethod = pathObj.getClass().getMethod("relationships");
            Object relsObj = relationshipsMethod.invoke(pathObj);
            List<Map<String, Object>> relationships = new ArrayList<>();
            if (relsObj instanceof Iterable) {
                Iterable<?> relIterable = (Iterable<?>) relsObj;
                for (Object rel : relIterable) {
                    relationships.add(convertRelationshipToMap(rel));
                }
            }
            result.put("_relationships", relationships);
            
            result.put("_length", relationships.size());
        } catch (Exception e) {
            log.warn("转换Path对象失败: {}", e.getMessage());
            result.put("_error", "无法转换路径对象: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 提取详细的错误信息，包括异常链中的所有关键信息
     */
    private String extractDetailedErrorMessage(Throwable e) {
        if (e == null) {
            return "未知错误";
        }
        
        StringBuilder errorMsg = new StringBuilder();
        Throwable current = e;
        int depth = 0;
        final int MAX_DEPTH = 5; // 最多遍历5层异常链
        
        // 遍历异常链，找到最底层的Neo4j异常
        while (current != null && depth < MAX_DEPTH) {
            String message = current.getMessage();
            String className = current.getClass().getSimpleName();
            
            // 优先提取Neo4j相关的异常信息
            if (className.contains("ClientException") || 
                className.contains("DatabaseException") ||
                className.contains("Neo4j") ||
                message != null && (message.contains("Invalid input") || 
                                   message.contains("SyntaxError") ||
                                   message.contains("Variable") ||
                                   message.contains("not defined"))) {
                
                if (message != null && !message.trim().isEmpty()) {
                    errorMsg.append(message);
                    // 如果找到了Neo4j异常，就不再继续遍历
                    break;
                }
            }
            
            current = current.getCause();
            depth++;
        }
        
        // 如果没有找到Neo4j异常，使用最外层异常的消息
        if (errorMsg.length() == 0) {
            String message = e.getMessage();
            if (message != null && !message.trim().isEmpty()) {
                errorMsg.append(message);
            } else {
                errorMsg.append(e.getClass().getSimpleName());
            }
        }
        
        // 如果错误信息太长，截取前1000个字符
        String result = errorMsg.toString();
        if (result.length() > 1000) {
            result = result.substring(0, 1000) + "...";
        }
        
        return result;
    }

    @Override
    public Result<MySqlImportResultVO> importMySqlScript(MultipartFile file) {
        log.info("MySQL脚本导入开始");

        if (file == null || file.isEmpty()) {
            return Result.fail("上传的文件不能为空");
        }

        log.info("收到MySQL脚本文件导入请求，文件名: {}, 文件大小: {} 字节",
                file.getOriginalFilename(), file.getSize());

        // 检查文件大小（限制100MB）
        long maxFileSize = 100 * 1024 * 1024;
        if (file.getSize() > maxFileSize) {
            return Result.fail("文件过大，最大支持100MB");
        }

        // 读取文件内容
        String sqlContent = null;
        try {
            sqlContent = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("读取SQL文件失败", e);
            return Result.fail("读取文件失败: " + e.getMessage());
        }

        if (StringUtils.isEmpty(sqlContent)) {
            return Result.fail("文件内容为空");
        }

        // 调用Service层执行导入
        MySqlScriptImportService.SqlExecutionResult executionResult = 
                mySqlScriptImportService.importSqlScript(sqlContent);

        // 转换为VO
        MySqlImportResultVO result = new MySqlImportResultVO();
        result.setSuccess(executionResult.getSuccess());
        result.setSuccessCount(executionResult.getSuccessCount());
        result.setFailureCount(executionResult.getFailureCount());
        result.setTotalCount(executionResult.getTotalCount());
        result.setStartTime(executionResult.getStartTime());
        result.setEndTime(executionResult.getEndTime());
        result.setDuration(executionResult.getDuration());

        // 转换错误信息
        if (executionResult.getErrors() != null && !executionResult.getErrors().isEmpty()) {
            List<MySqlImportResultVO.SqlError> errorList = new ArrayList<>();
            for (MySqlScriptImportService.SqlError error : executionResult.getErrors()) {
                MySqlImportResultVO.SqlError voError = new MySqlImportResultVO.SqlError();
                voError.setIndex(error.getIndex());
                voError.setSql(error.getSql());
                voError.setErrorMessage(error.getErrorMessage());
                errorList.add(voError);
            }
            result.setErrors(errorList);
        }

        if (result.getSuccess() != null && result.getSuccess()) {
            log.info("MySQL脚本导入成功，成功语句数: {}", result.getSuccessCount());
            return Result.success(result);
        } else {
            log.warn("MySQL脚本导入失败或部分失败，成功: {}, 失败: {}", 
                    result.getSuccessCount(), result.getFailureCount());
            return Result.fail("MySQL脚本导入失败: " + 
                    (result.getErrors() != null && !result.getErrors().isEmpty()
                            ? result.getErrors().get(0).getErrorMessage()
                            : "未知错误"));
        }
    }
}
