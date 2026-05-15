package com.mufeng.agenthub.infrastructure.enums;

import lombok.Getter;
import lombok.Setter;

/**
 * 激活环境名称
 *
 * @author zhangjl
 * @date 2026/1/27 13:36
 */
@Getter
public enum ActiveProfileEnum {
    /**
     * 开发环境
     */
    DEV("dev"),
    /**
     * 天津环境
     */
    TIANJIN("tianjin"),
    ;



    private final String profileName;

    private ActiveProfileEnum(String profileName) {
        this.profileName = profileName;
    }



}
