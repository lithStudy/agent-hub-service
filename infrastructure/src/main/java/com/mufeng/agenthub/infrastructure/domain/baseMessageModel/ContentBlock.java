package com.mufeng.agenthub.infrastructure.domain.baseMessageModel;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-02-06 22:00
 **/
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks.TextBlock.class, name = "text"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks.ThinkingBlock.class, name = "thinking"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks.InteractiveBlock.class, name = "interactive"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks.InteractiveHandleBlock.class, name = "interactiveHandle"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks.SystemBlock.class, name = "system"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks.ToolBlock.class, name = "tool")
})
public interface ContentBlock {
    String getType();
}
