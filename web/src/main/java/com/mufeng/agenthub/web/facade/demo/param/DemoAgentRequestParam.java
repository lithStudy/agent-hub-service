package com.mufeng.agenthub.web.facade.demo.param;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

/**
 * agent查询参数类
 *
 * @author lith
 * @since 2025/9/16 17:16
 */
@Data
public class DemoAgentRequestParam {

    /**
     * 用户查询
     */
    @NotEmpty(message = "用户查询不能为空")
    private String userQuery;
}
