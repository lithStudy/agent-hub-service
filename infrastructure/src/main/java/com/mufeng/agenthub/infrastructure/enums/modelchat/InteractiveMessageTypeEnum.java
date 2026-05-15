package com.mufeng.agenthub.infrastructure.enums.modelchat;


import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

/**
 * 交互消息类型枚举
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-03-30 20:11
 **/
public enum InteractiveMessageTypeEnum {
    SELECT("select","单选"),
    MUL_SELECT("mulSelect","多选"),
    URL("url","链接跳转"),
    DATE_TIME("dateTime","日期时间选择"),
    ;
    private final String code;
    private final String desc;

    InteractiveMessageTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static InteractiveMessageTypeEnum getByCode(String code){
        if (StringUtils.isBlank(code)) {
            return null;
        }
        for (InteractiveMessageTypeEnum value : values()) {
            if (Objects.equals(value.getCode(), code)){
                return value;
            }
        }
        return null;
    }
}
