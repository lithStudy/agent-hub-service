package com.mufeng.agenthub.infrastructure.domain.baseMessageModel;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.ai.chat.messages.MessageType;

import java.util.List;

/**
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-02-06 21:49
 **/
@Getter
@Setter
@Accessors(chain = true)
public class ChatMessage {
    /**
     * 消息id
     */
    private String messageId;
    /**
     * 会话id
     */
    private String conversationId;
    /**
     * 角色, 控制显示和操作
     * @see com.mufeng.agenthub.agent.mainagent.enums.RoleEnum
     */
    private String role;
    /**
     * 时间戳
     */
    private Long timestamp;
    /**
     *  一条消息可能包含多个块：比如先显示文本，再显示卡片
     */
    private List<ContentBlock> contents;
    /**
     * 扩展字段
     */
    private ChatMessageMeta meta;

    @Getter
    @Setter
    @Accessors(chain = true)
    public static class ChatMessageMeta {
        /**
         * 关于哪个消息的id
         */
        private String turnId;
        /**
         * 父亲节点id
         */
        private String parentId;
        /**
         * 节点
         */
        private String node;
        /**
         * 来源的消息id
         */
        private String sourceMessageId;
        /**
         * 模型
         */
        private String model;
        /**
         * 消息类型
         * @see MessageType
         */
        private String messageType;
        /**
         * 提示词消耗
         */
        private Integer promptTokens;
        /**
         * 模型消耗
         */
        private Integer completionTokens;
        /**
         * 总消耗
         */
        private Integer totalTokens;
        /**
         * 文件id集合
         */
        private List<String> fileIds;
    }
}
