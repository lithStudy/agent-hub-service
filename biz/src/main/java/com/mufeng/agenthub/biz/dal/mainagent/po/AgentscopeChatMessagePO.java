package com.mufeng.agenthub.biz.dal.mainagent.po;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 聊天记录消息表(AgentscopeChatMessage)实体类
 *
 * @author lith
 * @since 2026-04-20 17:26:58
 */
@Data
public class AgentscopeChatMessagePO implements Serializable {
    private static final long serialVersionUID = -65516303254284084L;
    /**
     * 物理主键ID
     */
    private Long pkId;
    /**
     * 消息id
     */
    private String id;
    /**
     * 用户id
     */
    private String userId;
    /**
     * 会话id
     */
    private String threadId;
    /**
     * 单次运行id
     */
    private String runId;
    /**
     * 消息
     */
    private String messages;
    /**
     * 智能体名称
     */
    private String agent;
    /**
     * 消息时间
     */
    private LocalDateTime messageTime;
    /**
     * 序号
     */
    private Integer messageIndex;
    /**
     * 角色
     */
    private String role;
    /**
     * 创建时间
     */
    private LocalDateTime gmtCreated;
    /**
     * 修改时间
     */
    private LocalDateTime gmtModified;
    /**
     * 逻辑删除时间
     */
    private LocalDateTime gmtDeleted;
    /**
     * 是否删除，0:未删除，1:已删除
     */
    private Integer isDeleted;
}

