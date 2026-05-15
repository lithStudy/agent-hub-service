package com.mufeng.agenthub.infrastructure.enums.modelchat;

/**
 * 客户端提交的消息类型
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-03-09 16:25
 **/
public enum ChatRequestInputTypeEnum {
    TEXT("TEXT"),
    INTERACTIVE("INTERACTIVE")
    ;
    private final String code;

    ChatRequestInputTypeEnum(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
