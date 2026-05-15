package com.mufeng.agenthub.infrastructure.enums.modelchat;


import org.apache.commons.lang3.StringUtils;

/**
 * 消息内容类型
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-02-06 22:02
 **/
public enum ContentBlockTypeEnum {
    TEXT("text"),
    THINKING("thinking"),
    SYSTEM("system"),
    TOOL("tool"),
    INTERACTIVE("interactive"),
    INTERACTIVE_HANDLE("interactiveHandle")
    ;
    public final String type;

    ContentBlockTypeEnum(String type) {
        this.type = type;
    }

    public static ContentBlockTypeEnum getByType(String type) {
        if (StringUtils.isBlank(type)) {
            return null;
        }
        for (ContentBlockTypeEnum value : values()) {
            if (value.type.equals(type)) {
                return value;
            }
        }
        return null;
    }

    public String getType() {
        return type;
    }
}
