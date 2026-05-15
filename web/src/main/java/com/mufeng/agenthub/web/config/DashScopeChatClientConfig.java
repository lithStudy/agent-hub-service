package com.mufeng.agenthub.web.config;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 为业务侧按 {@link org.springframework.beans.factory.annotation.Qualifier} 声明的多个
 * {@link org.springframework.ai.chat.client.ChatClient} 提供 Bean。
 * <p>
 * DashScope Starter 默认注册 {@link org.springframework.ai.chat.model.ChatModel}，
 * 不会自动注册上述限定名的 ChatClient，因此在此集中声明。
 */
@Configuration
public class DashScopeChatClientConfig {

    /**
     * qwen-max大模型配置
     * 1.可以根据代码写死的方式配置
     *
     * @param chatClientBuilder
     * @return
     */
    @Bean("qWenMaxClient")
    public ChatClient qWenMaxClient(ChatClient.Builder chatClientBuilder)
    {
        return chatClientBuilder.defaultOptions(
                DashScopeChatOptions.builder().withModel("deepseek-v4-pro")
                        .withTemperature(0.7d).build()).build();
    }

    @Bean("deepseekThinkClient")
    public ChatClient deepseekThinkClient(ChatClient.Builder chatClientBuilder)
    {
        return chatClientBuilder.defaultOptions(
                DashScopeChatOptions.builder().withEnableThinking(true).withModel("deepseek-r1").withTemperature(0.1d).withMaxToken(130000).build()).build();
    }

    /**
     * qwen-plus大模型配置
     * 2.可以根据application.properties的配置进行配置
     *
     * @param chatClientBuilder
     * @return
     */
    @Bean("qWenPlusClient")
    public ChatClient qWenPlusClient(ChatClient.Builder chatClientBuilder)
    {
        return chatClientBuilder.defaultOptions(
                DashScopeChatOptions.builder().withModel("qwen-plus").build()).build();
    }

    /**
     * qwen3-32b大模型配置
     * 3.用于方案生成模块
     *
     * @param chatClientBuilder
     * @return
     */
    @Bean("qWen32bClient")
    public ChatClient qWen32bClient(ChatClient.Builder chatClientBuilder)
    {
        return chatClientBuilder.defaultOptions(
                DashScopeChatOptions.builder().withModel("qwen3-32b").withTemperature(0.7)
                        .withTopP(0.9).build()).build();
    }

    /**
     * qwen-max大模型配置（支持联网搜索）
     * 4.用于知识溯源模块，启用联网搜索功能
     *
     * @param chatClientBuilder
     * @return
     */
    @Bean("qWenMaxWebSearchClient")
    public ChatClient qWenMaxWebSearchClient(ChatClient.Builder chatClientBuilder)
    {
        return chatClientBuilder.defaultOptions(
                DashScopeChatOptions.builder()
                        .withModel("qwen-max")
                        .withTemperature(0.3d)
                        .withEnableSearch(true)  // 启用联网搜索
                        .build()).build();
    }


}
