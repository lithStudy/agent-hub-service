package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.contentblocks;

import com.mufeng.agenthub.infrastructure.domain.baseMessageModel.ContentBlock;
import com.mufeng.agenthub.infrastructure.enums.modelchat.ContentBlockTypeEnum;
import lombok.Getter;
import lombok.Setter;

/**
 *
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-02-06 22:01
 **/
@Getter
@Setter
public class TextBlock implements ContentBlock {
    /**
     * 当前文本内容（流式会不断 append）
     */
    private String text;

    public TextBlock() {

    }

    public TextBlock(String text) {
        this.text = text;
    }

    @Override
    public String getType() {
        return ContentBlockTypeEnum.TEXT.getType();
    }

}
