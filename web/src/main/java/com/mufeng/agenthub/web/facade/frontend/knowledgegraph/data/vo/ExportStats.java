package com.mufeng.agenthub.web.facade.frontend.knowledgegraph.data.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ExportStats {
    private int nodeCount;
    private int relationshipCount;
    private int scriptLength;
    private String namespace;
    private LocalDateTime generatedTime;

}
