package com.mufeng.agenthub.infrastructure.enums.modelchat;

public enum ServerSentEventEnum {
    DATA("data")
    ;
    private final String name;

    ServerSentEventEnum(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
