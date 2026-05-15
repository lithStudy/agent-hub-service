package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.typecontents;

import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.InteractiveMessageContent;
import com.mufeng.agenthub.infrastructure.enums.modelchat.InteractiveMessageTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 单选交互消息
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-04-03 09:10
 **/
@Getter
@Setter
@Accessors(chain = true)
public class InteractiveMessageDateTime implements InteractiveMessageContent {
    /**
     * 日期时间选择
     * @see DateTimeTypeEnum
     */
    private String dateTimeType;
    /**
     * 选择结果值
     */
    private String resultValue;

    @Override
    public String getType() {
        return InteractiveMessageTypeEnum.DATE_TIME.getCode();
    }

    public enum DateTimeTypeEnum {
        DATE("data","选择日期"),
        DATE_TIME("data_time","选择日期+时间"),
        TIME("time","选择时间"),
        ;
        private final String code;
        private final String desc;
        DateTimeTypeEnum(String code, String desc) {
            this.code = code;
            this.desc = desc;
        }

        public String getCode() {
            return code;
        }

        public String getDesc() {
            return desc;
        }
    }

}
