package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks;


import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.ContentBlock;
import com.mufeng.agenthub.infrastructure.enums.modelchat.ContentBlockTypeEnum;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ThinkingBlock implements ContentBlock {
    /** 对用户可展示的“思考摘要” */
    private String summary;

    public ThinkingBlock() {}

    public ThinkingBlock(String summary) {
        this.summary = summary;
    }
    @Override
    public String getType() {
        return ContentBlockTypeEnum.THINKING.getType();
    }
}
