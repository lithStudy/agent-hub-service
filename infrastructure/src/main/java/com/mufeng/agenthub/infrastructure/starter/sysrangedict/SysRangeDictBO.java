/*
 * Copyright (c) 2001-2023 GuaHao.com Corporation Limited. All rights reserved.
 * This software is the confidential and proprietary information of GuaHao Company.
 * ("Confidential Information").
 * You shall not disclose such Confidential Information and shall use it only
 * in accordance with the terms of the license agreement you entered into with GuaHao.com.
 */
package com.mufeng.agenthub.infrastructure.starter.sysrangedict;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * TODO
 *
 * @author lith
 * @version V1.0
 * @since 2023-07-04 17:32
 */
@AllArgsConstructor
@Data
public class SysRangeDictBO {
    /**
     * 字段代码
     */
    private String metaCode;

    /**
     * 值域
     */
    private List<CodeValue> codeValueList;


    @Data
    public static class CodeValue{
        private String code;

        private String value;

        private List<String> tendCodes;

        public CodeValue(String code, String value) {
            this.code = code;
            this.value = value;
        }

        public CodeValue(String code, String value, List<String> tendCodes) {
            this.code = code;
            this.value = value;
            this.tendCodes = tendCodes;
        }
    }
}
