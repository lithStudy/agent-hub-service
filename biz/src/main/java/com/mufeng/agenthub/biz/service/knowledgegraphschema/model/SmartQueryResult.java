package com.mufeng.agenthub.biz.service.knowledgegraphschema.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SmartQueryResult {
    private List<String> entities = new ArrayList<>();
    private List<PathResult> paths = new ArrayList<>();
}
