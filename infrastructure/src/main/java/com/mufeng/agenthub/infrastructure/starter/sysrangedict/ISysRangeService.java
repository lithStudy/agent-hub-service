package com.mufeng.agenthub.infrastructure.starter.sysrangedict;

import java.util.List;

/**
 * @author zhangjl
 * @date 2024/4/24 11:23
 */
public interface ISysRangeService {
    /**
     * 查询枚举类字典
     *
     * @param code     编码
     * @param tendCode 租户
     * @return 结果
     */
    List<SysRangeDictBO.CodeValue> listSysRangeDict(String code, String tendCode);
}
