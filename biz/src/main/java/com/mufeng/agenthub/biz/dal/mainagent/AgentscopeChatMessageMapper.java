package com.mufeng.agenthub.biz.dal.mainagent;

import com.mufeng.agenthub.biz.dal.mainagent.po.AgentscopeChatMessagePO;
import com.mufeng.agenthub.infrastructure.domain.PageQuery;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 聊天记录消息表(AgentscopeChatMessage)表数据库访问层
 *
 * @author lith
 * @since 2026-04-20 17:26:58
 */
public interface AgentscopeChatMessageMapper {

    /**
     * 查询对象
     *
     * @param po 查询条件
     * @return 根据查询条件查询某一个对象，只会返回一个
     */
    AgentscopeChatMessagePO get(@Param("po") AgentscopeChatMessagePO po);


    /**
     * 列表查询
     *
     * @param po 查询条件
     * @return 根据查询条件查询列表记录
     */
    List<AgentscopeChatMessagePO> list(@Param("po") AgentscopeChatMessagePO po);

    /**
     * 分页查询
     *
     * @param po        查询条件
     * @param pageQuery 分页条件
     * @return 根据查询条件分页查询记录
     */
    List<AgentscopeChatMessagePO> pageList(@Param("po") AgentscopeChatMessagePO po, @Param("pageQuery") PageQuery pageQuery);

    /**
     * 查询总数
     *
     * @param po 查询条件
     * @return 根据查询条件查询的记录数量
     */
    Long count(@Param("po") AgentscopeChatMessagePO po);

    /**
     * 添加数据
     *
     * @param po 添加的对象
     * @return 影响行数
     */
    int insert(AgentscopeChatMessagePO po);

    /**
     * 通过业务id更新数据
     *
     * @param po 更新的对象，包含业务id
     * @return 影响行数
     */
    int updateById(AgentscopeChatMessagePO po);

    /**
     * 通过业务id删除数据
     *
     * @param id 业务id
     * @return 影响行数
     */
    int deleteById(String id);
}

