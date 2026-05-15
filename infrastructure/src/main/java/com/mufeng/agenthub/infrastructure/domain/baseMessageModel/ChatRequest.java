package com.mufeng.agenthub.infrastructure.domain.baseMessageModel;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.List;

@Getter
@Setter
public class ChatRequest {
    /**
     * 消息id, 重试等场景的使用
     */
    private String messageId;
    /**
     * 会话id
     */
    private String conversationId;
    /**
     * TEXT (用户打字)
     * INTERACTIVE (用户点击卡片)
     * @see com.mufeng.agenthub.agent.mainagent.enums.ChatRequestInputTypeEnum
     */
    private String inputType;
    /**
     * 如果是打字
     */
    private String message;
    /**
     * 交互消息
     */
    private ChatRequestInteractiveValue interactiveMessage;
    /**
     * 文件id集合
     */
    private List<String> fileIds;


    @Getter
    @Setter
    @Accessors(chain = true)
    public static class ChatRequestInteractiveValue {
        /**
         * 从哪个消息过渡操作
         */
        private String messageId;
        /**
         * 类型
         * @see com.mufeng.agenthub.agent.mainagent.enums.InteractiveMessageTypeEnum
         */
        private String type;
        /**
         * 操作的结果，可能是个值，可能是个对象
         */
        private Object value;
    }

}
