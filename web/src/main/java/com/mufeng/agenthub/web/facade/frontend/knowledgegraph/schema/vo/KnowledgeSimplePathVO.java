package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.schema.vo;

import lombok.Data;

import java.util.List;

@Data
public class KnowledgeSimplePathVO {

    private List<Path> paths;

    /**
     * 路径reason拼接
     */
    private String pathReasonString;



    @Data
    public static class Path{
        /**
         * 路径评分
         */
        private String pathScore;
        /**
         * 格式化的路径
         */
        private String pathString;
    }



}
