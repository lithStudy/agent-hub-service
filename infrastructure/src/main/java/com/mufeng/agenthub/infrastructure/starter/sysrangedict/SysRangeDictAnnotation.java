package com.mufeng.agenthub.infrastructure.starter.sysrangedict;


import java.lang.annotation.*;

/**
 * 值域字典
 * 如果你的枚举属性不是标准的code、desc。注意在注解中标注
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SysRangeDictAnnotation {

    SysRangeDictMetaCodeEnum metaCode();

    String code() default "code";

    String desc() default "desc";

    String tendCodes() default "tendCodes";

}
