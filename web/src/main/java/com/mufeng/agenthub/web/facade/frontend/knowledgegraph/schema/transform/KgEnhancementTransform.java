package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.transform;

import com.mufeng.agenthub.biz.service.knowledgegraphdatabasemanage.model.CypherImportResultModel;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.PathResult;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SmartQueryResult;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo.CypherImportResultVO;
import com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo.KnowledgeGraphQueryResultVO;

import java.util.*;
import java.util.stream.Collectors;

public class KgEnhancementTransform {


    /**
     * 将Service层结果转换为VO
     */
    public static KnowledgeGraphQueryResultVO convertToVO(
            SmartQueryResult serviceResult) {

        // 转换路径列表
        List<KnowledgeGraphQueryResultVO.KnowledgePath> pathVOs = serviceResult.getPaths().stream()
                .map(KgEnhancementTransform::convertPathToVO)
                .collect(Collectors.toList());


        // 构建返回的VO
        return KnowledgeGraphQueryResultVO.builder()
                .entities(serviceResult.getEntities())
                .paths(pathVOs)
                .build();
    }

    /**
     * 转换单个路径为VO
     */
    private static KnowledgeGraphQueryResultVO.KnowledgePath convertPathToVO(
            PathResult pathResult) {

        // 转换节点列表
        List<KnowledgeGraphQueryResultVO.PathNode> nodeVOs = null;
        if (pathResult.getNodes() != null) {
            nodeVOs = pathResult.getNodes().stream()
                    .map(node -> KnowledgeGraphQueryResultVO.PathNode.builder()
                            .name(node.getName())
                            .type(node.getType())
                            .label(node.getLabel())
                            .build())
                    .collect(Collectors.toList());
        }

        return KnowledgeGraphQueryResultVO.KnowledgePath.builder()
                .startNode(pathResult.getStartNode())
                .startNodeType(pathResult.getStartNodeType())
                .endNode(pathResult.getEndNode())
                .endNodeType(pathResult.getEndNodeType())
                .pathLength(pathResult.getPathLength())
                .credibilityScore(pathResult.getCredibilityScore())
                .popularityScore(pathResult.getPopularityScore())
                .nodes(nodeVOs)
                .relationships(pathResult.getRelationships())
                .pathText(pathResult.getPathText())
                .reasonText(pathResult.getReasonText())
                .build();
    }


    public static CypherImportResultVO transImport(CypherImportResultModel bo) {
        if (bo == null) {
            return null;
        }
        CypherImportResultVO cypherImportResultVO = new CypherImportResultVO();
        cypherImportResultVO.setSuccess(bo.getSuccess());
        cypherImportResultVO.setSuccessCount(bo.getSuccessCount());
        cypherImportResultVO.setFailureCount(bo.getFailureCount());
        cypherImportResultVO.setTotalCount(bo.getTotalCount());
        cypherImportResultVO.setErrors(bo.getErrors());
        cypherImportResultVO.setStatistics(bo.getStatistics());
        cypherImportResultVO.setStartTime(bo.getStartTime());
        cypherImportResultVO.setEndTime(bo.getEndTime());
        cypherImportResultVO.setDuration(bo.getDuration());
        cypherImportResultVO.setNamespace(bo.getNamespace());
        return cypherImportResultVO;
    }
}
