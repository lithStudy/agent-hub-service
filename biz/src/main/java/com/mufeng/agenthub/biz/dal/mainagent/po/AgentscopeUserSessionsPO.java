package com.mufeng.agenthub.biz.dal.mainagent.po;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 聊天记录消息表(AgentscopeUserSessions)实体类
 *
 * @author lith
 * @since 2026-04-20 17:26:58
 */
@Data
public class AgentscopeUserSessionsPO implements Serializable {
    private static final long serialVersionUID = -43832233435438923L;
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
     * 会话id
     */
    private String title;
    /**
     * 最后激活时间
     */
    private LocalDateTime lastActiveTime;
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

