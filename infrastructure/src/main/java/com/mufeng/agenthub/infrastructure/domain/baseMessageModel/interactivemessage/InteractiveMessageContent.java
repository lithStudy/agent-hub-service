package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * 交互消息配置
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-04-03 09:08
 **/
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.typecontents.InteractiveMessageSelect.class, name = "select"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.typecontents.InteractiveMessageMulSelect.class, name = "mulSelect"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.typecontents.InteractiveMessageDateTime.class, name = "dateTime"),
        @JsonSubTypes.Type(value = com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.typecontents.InteractiveMessageUrl.class, name = "url")
})
public interface InteractiveMessageContent {
    String getType();
}
