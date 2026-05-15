package com.mufeng.agenthub.infrastructure.model;

import lombok.Data;

import java.util.List;

/**
 * 微医相关接口统一返回
 *
 * @author zhangjl
 * @date 2026/1/20 17:01
 */
@Data
public class MuFengDefaultResult<T> {
    private String code;
    private String message;
    private T data;
    private String errorClass;
    private String errorStack;
    private List<Object> violationItems;


    public boolean isSuccess() {
        return "0".equals(this.code);
    }

    public boolean isError() {
        return "1".equals(this.code) || this.code != null && this.code.startsWith("SYS_");
    }

    public boolean isFailure() {
        return !this.isSuccess() && !this.isError();
    }
}
