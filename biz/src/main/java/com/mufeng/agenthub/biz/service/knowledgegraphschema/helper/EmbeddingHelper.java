package com.mufeng.agenthub.biz.service.knowledgegraphschema.helper;

import com.alibaba.cloud.ai.dashscope.embedding.DashScopeEmbeddingOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 向量嵌入服务 - 使用text-embedding-v4模型生成向量
 *
 * @author System
 * @since 2025-09-28
 */
@Slf4j
@Service
public class EmbeddingHelper {
    
    @Autowired
    private EmbeddingModel embeddingModel;
    
    /**
     * 本地向量缓存 - 使用LRU策略
     */
    private final Map<String, double[]> vectorCache = new LinkedHashMap<String, double[]>(100, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, double[]> eldest) {
            return size() > 1000; // 最多缓存1000个向量
        }
    };
    
    /**
     * 将文本转换为向量
     *
     * @param text 输入文本
     * @return 向量数组
     */
    public double[] textToVector(String text) {
        if (text == null || text.trim().isEmpty()) {
            log.warn("输入文本为空，返回空向量");
            return new double[0];
        }
        
        // 先检查缓存
        synchronized (vectorCache) {
            if (vectorCache.containsKey(text)) {
                log.debug("从缓存中获取向量: {}", text);
                return vectorCache.get(text);
            }
        }
        
        log.debug("开始生成文本向量: {}", text);

        EmbeddingRequest request = new EmbeddingRequest(List.of(text), DashScopeEmbeddingOptions.builder().withModel("text-embedding-v4").withDimensions(1024).build());
        // 调用嵌入模型
        EmbeddingResponse response = embeddingModel.call(request);

        if (response.getResults().isEmpty()) {
            log.warn("嵌入模型返回空结果");
            return new double[0];
        }

        // 获取嵌入向量
        float[] embedding = response.getResults().get(0).getOutput();

        // 转换为double数组
        double[] vector = new double[embedding.length];
        for (int i = 0; i < embedding.length; i++) {
            vector[i] = embedding[i];
        }

        log.debug("成功生成向量，维度: {}", vector.length);
        
        // 将结果放入缓存
        synchronized (vectorCache) {
            vectorCache.put(text, vector);
            log.debug("向量已缓存，当前缓存大小: {}", vectorCache.size());
        }
        
        return vector;
    }
    
    /**
     * 为节点生成向量（包含类名、节点名、描述）
     *
     * @param className 类名
     * @param nodeName 节点名
     * @param description 节点描述
     * @return 向量数组
     */
    public double[] generateNodeEmbedding(String className, String nodeName, String description) {
        if (nodeName == null || nodeName.trim().isEmpty()) {
            log.warn("节点名为空，返回空向量");
            return new double[0];
        }
        
        // 构建完整的文本：类名\n节点名\n节点描述
        StringBuilder textBuilder = new StringBuilder();
        if (className != null && !className.trim().isEmpty()) {
            textBuilder.append(className).append("\n");
        }
        textBuilder.append(nodeName);
        if (description != null && !description.trim().isEmpty()) {
            textBuilder.append("\n").append(description);
        }
        
        String fullText = textBuilder.toString();
        log.debug("生成节点向量的完整文本: {}", fullText);
        
        return textToVector(fullText);
    }
    
    /**
     * 获取向量维度
     *
     * @return 向量维度
     */
    public int getVectorDimension() {
        try {
            // 使用测试文本获取向量维度
            double[] testVector = textToVector("test");
            return testVector.length;
        } catch (Exception e) {
            log.warn("无法获取向量维度，使用默认值", e);
            return 1024; // text-embedding-v4的默认维度
        }
    }
    
    /**
     * 清除缓存
     */
    public void clearCache() {
        synchronized (vectorCache) {
            int size = vectorCache.size();
            vectorCache.clear();
            log.info("向量缓存已清除，清除数量: {}", size);
        }
    }
    
    /**
     * 获取缓存大小
     *
     * @return 当前缓存的向量数量
     */
    public int getCacheSize() {
        synchronized (vectorCache) {
            return vectorCache.size();
        }
    }
    
    /**
     * 检查文本是否在缓存中
     *
     * @param text 待检查的文本
     * @return 是否在缓存中
     */
    public boolean isCached(String text) {
        if (text == null) {
            return false;
        }
        synchronized (vectorCache) {
            return vectorCache.containsKey(text);
        }
    }
}
