package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks;

import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.ContentBlock;
import com.mufeng.agenthub.infrastructure.enums.modelchat.ContentBlockTypeEnum;
import lombok.Getter;
import lombok.Setter;

/**
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-02-25 15:04
 **/
@Getter
@Setter
public class SystemBlock implements ContentBlock {
    /** 对用户可展示的“思考摘要” */
    private String system;

    public SystemBlock() {}

    public SystemBlock(String system) {
        this.system = system;
    }
    @Override
    public String getType() {
        return ContentBlockTypeEnum.SYSTEM.getType();
    }
}
