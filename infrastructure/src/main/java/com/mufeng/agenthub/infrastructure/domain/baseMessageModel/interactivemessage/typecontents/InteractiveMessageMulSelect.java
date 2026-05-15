package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.typecontents;

import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.InteractiveMessageContent;
import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.basic.Option;
import com.mufeng.agenthub.infrastructure.enums.modelchat.InteractiveMessageTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 多选交互消息
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-04-03 09:10
 **/
@Getter
@Setter
@Accessors(chain = true)
public class InteractiveMessageMulSelect implements InteractiveMessageContent {
    /**
     * 交互按钮
     */
    private List<Option> options;

    @Override
    public String getType() {
        return InteractiveMessageTypeEnum.MUL_SELECT.getCode();
    }
    
}
