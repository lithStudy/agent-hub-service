/*
 * Copyright (c) 2001-2023 GuaHao.com Corporation Limited. All rights reserved.
 * This software is the confidential and proprietary information of GuaHao Company.
 * ("Confidential Information").
 * You shall not disclose such Confidential Information and shall use it only
 * in accordance with the terms of the license agreement you entered into with GuaHao.com.
 */
package com.mufeng.agenthub.infrastructure.starter.sysrangedict;

import com.mufeng.agenthub.infrastructure.exception.AgentHubExceptionCode;
import io.micrometer.common.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * TODO
 *
 * @author lith
 * @version V1.0
 * @since 2023-07-04 17:48
 */
@Component
@Slf4j
public class SysRangeRunner implements ApplicationRunner {
    public static Map<String, List<SysRangeDictBO.CodeValue>> RANGE_DICT_MAP;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("--------------------解析值域开始------------------");
        List<SysRangeDictBO> rangeDictList = new ArrayList<>();
        //通过注解解析
        rangeDictList.addAll(parseEnumByAnnotation());
        //通过接口解析
        rangeDictList.addAll(parseEnumByInterface());
        //转为缓存
        trans2Map(rangeDictList);
        log.info("--------------------解析值域结束------------------");
    }

    private void trans2Map(List<SysRangeDictBO> rangeDictList) {
        if (CollectionUtils.isEmpty(rangeDictList)) {
            return;
        }
        RANGE_DICT_MAP = new HashMap<>();
        for (SysRangeDictBO dictBO : rangeDictList) {
            if (RANGE_DICT_MAP.get(dictBO.getMetaCode()) == null) {
                RANGE_DICT_MAP.put(dictBO.getMetaCode(), dictBO.getCodeValueList());
            } else {
                throw AgentHubExceptionCode.COMMON_BIZ_EXP.failure("存在重复的值域metaCode：" + dictBO.getMetaCode());
            }
        }
    }

    private List<SysRangeDictBO> parseEnumByAnnotation() throws Exception {
        log.info("--------------------解析值域-通过注解解析开始------------------");
        List<SysRangeDictBO> retList = new ArrayList<>();
        Set<Class<?>> enumClasses = scanEnumsWithAnnotation("com.mufeng", SysRangeDictAnnotation.class);
        for (Class<?> enumClass : enumClasses) {
            try {
                SysRangeDictBO dictBO = getRangeDictByEnum(enumClass);
                retList.add(dictBO);
            } catch (Exception e) {
                log.error("解析值域失败：{},{}", enumClass.getName(), e.getMessage(), e);
            }
        }
        log.info("--------------------解析值域-通过注解解析结束------------------");
        return retList;
    }

    private List<SysRangeDictBO> parseEnumByInterface() throws Exception {
        List<SysRangeDictBO> rangeDictList = new ArrayList<>();
        Set<Class<?>> enumClasses = findEnumImplementingInterface(SysRangeDictInteface.class);
        for (Class<?> enumClass : enumClasses) {
            if (enumClass.isEnum()) {
                Object[] enumConstants = enumClass.getEnumConstants();
                Method interfaceMethod = getInterfaceMethod(enumClass, SysRangeDictInteface.class, "listRangeDict");

                List<SysRangeDictBO> result = (List<SysRangeDictBO>) interfaceMethod.invoke(enumConstants[0]);
                rangeDictList.addAll(result);
            } else {
                Method interfaceMethod = getInterfaceMethod(enumClass, SysRangeDictInteface.class, "listRangeDict");

                List<SysRangeDictBO> result = (List<SysRangeDictBO>) interfaceMethod.invoke(enumClass.newInstance());
                rangeDictList.addAll(result);
            }

        }
        return rangeDictList;
    }

    /**
     * 获取指定枚举的值域
     *
     * @param enumClass
     * @return
     * @throws Exception
     */
    private SysRangeDictBO getRangeDictByEnum(Class<?> enumClass) throws Exception {
        List<SysRangeDictBO.CodeValue> codeValueList = new ArrayList<>();
        List<String> retList = new ArrayList<>();
        Field[] fields = enumClass.getDeclaredFields();
        SysRangeDictAnnotation annotation = enumClass.getAnnotation(SysRangeDictAnnotation.class);

        for (Field field : fields) {
            if (field.isEnumConstant()) {
                try {
                    field.setAccessible(true);
                    Enum<?> enumConstant = (Enum<?>) field.get(null);
                    String code = getFieldFromEnum(enumConstant, annotation.code(), this::stringFieldHandle, false);
                    String desc = getFieldFromEnum(enumConstant, annotation.desc(), this::stringFieldHandle, false);
                    List<String> tendCodes = getFieldFromEnum(enumConstant, annotation.tendCodes(), this::listFieldHandle, true);
                    SysRangeDictBO.CodeValue codeValue = new SysRangeDictBO.CodeValue(code, desc, tendCodes);
                    codeValueList.add(codeValue);
                    retList.add(code);
                } catch (IllegalAccessException e) {
                    throw e;
                }
            }
        }
        return new SysRangeDictBO(annotation.metaCode().getCode(), codeValueList);
    }

    /**
     * 通过属性名获取属性值
     *
     * @param enumConstant     枚举值
     * @param fieldName        字段名称
     * @param func             转换结果方法
     * @param allowNoSuchField 是否允许该字段不存在
     * @return 结果
     * @throws Exception 解析异常
     */
    private static <T> T getFieldFromEnum(Enum<?> enumConstant, String fieldName, Function<Object, T> func, boolean allowNoSuchField) throws Exception {
        try {
            // 获取字段名称，可能会不存在的异常
            Field codeField = enumConstant.getClass().getDeclaredField(fieldName);
            codeField.setAccessible(true);
            // 获取值
            Object valueObj = codeField.get(enumConstant);
            return func.apply(valueObj);
        } catch (NoSuchFieldException e) {
            if (allowNoSuchField) {
                return null;
            }
            throw e;
        } catch (IllegalAccessException e1) {
            throw e1;
        }
    }

    private String stringFieldHandle(Object valueObj) {
        return String.valueOf(valueObj);
    }

    private List<String> listFieldHandle(Object valueObj) {
        if (valueObj instanceof List) {
            List<String> a = new ArrayList<>(10);
            // 小项结果转换为string
            List<Object> valueList = (List<Object>) valueObj;
            for (Object lietItem : valueList) {
                if (lietItem instanceof String) {
                    a.add((String) lietItem);
                } else {
                    a.add(String.valueOf(lietItem));
                }
            }
            return a;
        } else {
            return null;
        }
    }

    /**
     * 扫描标注了指定了注解的枚举
     *
     * @param basePackage
     * @param annotation
     * @return
     * @throws Exception
     */
    public static Set<Class<?>> scanEnumsWithAnnotation(String basePackage, Class<? extends Annotation> annotation) throws Exception {
        ClassPathScanningCandidateComponentProvider provider = new ClassPathScanningCandidateComponentProvider(false);
        provider.addIncludeFilter(new AnnotationTypeFilter(annotation));

        Set<Class<?>> enumClasses = new HashSet<>();
        Set<BeanDefinition> beanDefinitions = provider.findCandidateComponents(basePackage);

        for (BeanDefinition beanDefinition : beanDefinitions) {
            try {
                Class<?> clazz = Class.forName(beanDefinition.getBeanClassName());
                if (clazz.isEnum()) {
                    enumClasses.add(clazz);
                }
            } catch (ClassNotFoundException e) {
                throw e;
            }
        }
        return enumClasses;
    }


    public static Method getInterfaceMethod(Class<?> clazz, Class<?> interfaceClass, String methodName) {
        Method[] methods = interfaceClass.getDeclaredMethods();
        for (Method method : methods) {
            if (method.getName().equals(methodName)) {
                try {
                    return clazz.getMethod(method.getName(), method.getParameterTypes());
                } catch (NoSuchMethodException e) {
                    log.error("通过反射调用获取值域方法失败：{},{}", clazz.getName(), method.getName(), e);
                }
            }
        }
        return null;
    }

    /**
     * 扫描实现了指定接口的枚举
     *
     * @param interfaceClass
     * @return
     * @throws Exception
     */
    public static Set<Class<?>> findEnumImplementingInterface(Class<?> interfaceClass) throws Exception {
        Set<Class<?>> enumClasses = new HashSet<>();

        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);

        scanner.addIncludeFilter(new AssignableTypeFilter(interfaceClass));

        // 设置扫描的基础包路径
        String basePackage = "com.mufeng";
        Set<BeanDefinition> beanDefinitions = scanner.findCandidateComponents(basePackage);

        for (BeanDefinition beanDefinition : beanDefinitions) {
            String className = beanDefinition.getBeanClassName();
            try {
                Class<?> clazz = Class.forName(className);
                enumClasses.add(clazz);
                if (clazz.isEnum()) {
                }
            } catch (ClassNotFoundException e) {
                throw e;
            }
        }

        return enumClasses;
    }


    public static List<SysRangeDictBO.CodeValue> listSysRangeDict(String code, String tendCode) {
        List<SysRangeDictBO.CodeValue> codeValueList = RANGE_DICT_MAP.get(code);
        if (StringUtils.isNotBlank(tendCode) && !CollectionUtils.isEmpty(codeValueList)) {
            codeValueList = codeValueList.stream().filter(item -> (CollectionUtils.isEmpty(item.getTendCodes()) || item.getTendCodes().contains(tendCode))).collect(Collectors.toList());
        }
        return codeValueList;
    }
}
