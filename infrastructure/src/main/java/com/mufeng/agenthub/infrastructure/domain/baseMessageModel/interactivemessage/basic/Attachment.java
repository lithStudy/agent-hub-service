package com.mufeng.agenthub.infrastructure.domain.baseMessageModel.interactivemessage.basic;

import lombok.Getter;
import lombok.Setter;

/**
 * 附件
 * @author : zhouym
 * @version : 1.0
 * @since :  2026-04-03 09:18
 **/
@Getter
@Setter
public class Attachment {
    /**
     * 类型
     * image: 图片
     * file: 文件
     */
    String type;
    /**
     * url
     */
    String url;
    /**
     * 描述
     */
    String caption;
}
