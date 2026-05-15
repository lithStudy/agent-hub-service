/*
 * Copyright (c) 2001-2021 GuaHao.com Corporation Limited. All rights reserved.
 * This software is the confidential and proprietary information of GuaHao Company.
 * ("Confidential Information").
 * You shall not disclose such Confidential Information and shall use it only
 * in accordance with the terms of the license agreement you entered into with GuaHao.com.
 */
package com.mufeng.agenthub.infrastructure.util;

import com.github.f4b6a3.ulid.Ulid;
import com.github.f4b6a3.ulid.UlidCreator;

/**
 * 业务id生成器
 *
 * @author lith
 * @version V1.0
 * @since 2021-12-18 16:49
 */
public class IdGeneratorUtils {


    public static String getUlid() {
        Ulid monotonicUlid = UlidCreator.getMonotonicUlid();
        return monotonicUlid.toString();
    }


    public static void main(String[] args) {
        System.out.println(getUlid());
    }
}
