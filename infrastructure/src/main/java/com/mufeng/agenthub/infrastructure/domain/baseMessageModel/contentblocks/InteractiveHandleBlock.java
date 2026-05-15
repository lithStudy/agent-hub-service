package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks;

import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.ContentBlock;
import com.mufeng.agenthub.infrastructure.enums.modelchat.ContentBlockTypeEnum;
import lombok.Getter;
import lombok.Setter;

/**
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-03-06 14:47
 **/
@Getter
@Setter
public class InteractiveHandleBlock implements ContentBlock {
    /**
     * 从哪个交互消息操作过来的
     */
    private String messageId;
    /**
     * 消息类型
     * @See InteractiveMessageTypeEnum
     */
    private String messageType;
    /**
     * 值
     */
    private Object value;


    public InteractiveHandleBlock(String messageId, String messageType, Object value) {
        this.messageId = messageId;
        this.messageType = messageType;
        this.value = value;
    }

    public InteractiveHandleBlock() {
    }

    @Override
    public String getType() {
        return ContentBlockTypeEnum.INTERACTIVE_HANDLE.getType();
    }
}
