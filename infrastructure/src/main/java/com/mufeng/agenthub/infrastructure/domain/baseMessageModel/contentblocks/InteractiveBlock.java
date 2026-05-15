package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks;

import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.ContentBlock;
import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.InteractiveMessageContent;
import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.basic.Attachment;
import com.mufeng.agenthub.infrastructure.enums.modelchat.ContentBlockTypeEnum;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-03-06 14:47
 **/
@Getter
@Setter
public class InteractiveBlock implements ContentBlock {
    /**
     * 消息内容
     */
    private String message;
    /**
     * 类型
     * @see com.mufeng.agenthub.agent.mainagent.enums.InteractiveMessageTypeEnum
     */
    private String type;
    /**
     * 交互消息的配置信息
     */
    private InteractiveMessageContent content;
    /**
     * 附件
     */
    private List<Attachment> attachments;

    /**
     * 交互是否有效
     */
    private boolean isEnable = true;

    public InteractiveBlock(String message, String type, InteractiveMessageContent content, List<Attachment> attachments ) {
        this.message = message;
        this.type = type;
        this.content = content;
        this.attachments = attachments;
    }

    public InteractiveBlock() {
    }

    @Override
    public String getType() {
        return ContentBlockTypeEnum.INTERACTIVE.getType();
    }
}
