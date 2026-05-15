package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.basic;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 按钮选项
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-04-03 09:17
 **/
@Getter
@Setter
@Accessors(chain = true)
public class Option {
    /**
     * 按钮名称
     */
    private String label;
    /**
     * 值
     */
    private String value;
    /**
     * 是否选中
     */
    private boolean selected = false;

    public String valueLabel() {
        return value+ "("+label+")";
    }
}