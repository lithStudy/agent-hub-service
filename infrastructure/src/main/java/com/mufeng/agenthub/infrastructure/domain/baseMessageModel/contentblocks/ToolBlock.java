package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks;

import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.ContentBlock;
import com.mufeng.agenthub.infrastructure.enums.modelchat.ContentBlockTypeEnum;
import lombok.Getter;
import lombok.Setter;

/**
 * 工具调用消息
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-02-25 15:04
 **/
@Getter
@Setter
public class ToolBlock implements ContentBlock {
    /**
     * 调用工具id
     */
    private String id;
    /**
    /**
     * 调用工具名称
     */
    private String toolName;
    /**
     * 调用工具参数
     */
    private String param;
    /**
     * 调用工具结果
     */
    private String result;

    public ToolBlock() {}

    public ToolBlock(String id, String toolName, String param, String result) {
        this.id = id;
        this.toolName = toolName;
        this.param = param;
        this.result = result;
    }
    public ToolBlock(String id, String toolName, String param) {
        this(id, toolName, param, null);
    }
    @Override
    public String getType() {
        return ContentBlockTypeEnum.TOOL.getType();
    }
}
