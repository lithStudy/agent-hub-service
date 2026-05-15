package com.mufeng.agenthub.infrastructure.exception.code;

public interface ResultCode {
    String SYS = "SYS";
    String COMMON = "C";
    String AUTH = "AUTH";

    String code();

    String message();
}