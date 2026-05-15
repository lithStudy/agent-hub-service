package com.mufeng.agenthub.biz.service.hmschemegraph;

import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.DataSourceMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.DataSourcePO;
import com.mufeng.agenthub.infrastructure.util.IdGeneratorUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据来源服务
 *
 * @author System
 * @since 2025-01-XX
 */
@Slf4j
@Repository
public class DataSourceService {
    
    @Resource
    private DataSourceMapper dataSourceMapper;
    
    /**
     * 创建数据来源
     */
    @Transactional(rollbackFor = Exception.class)
    public int create(DataSourcePO po) {
        LocalDateTime now = LocalDateTime.now();
        po.setId(IdGeneratorUtils.getUlid());
        po.setGmtCreated(now);
        po.setGmtModified(now);
        po.setGmtDeleted(LocalDateTime.of(9999, 12, 31, 23, 59, 59));
        po.setIsDeleted(0);
        return dataSourceMapper.insert(po);
    }
    
    /**
     * 更新数据来源
     */
    @Transactional(rollbackFor = Exception.class)
    public int update(DataSourcePO po) {
        po.setGmtModified(LocalDateTime.now());
        return dataSourceMapper.updateById(po);
    }
    
    /**
     * 逻辑删除数据来源
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteById(String id) {
        LocalDateTime now = LocalDateTime.now();
        return dataSourceMapper.deleteById(id, now, 1);
    }
    
    /**
     * 根据ID查询
     */
    public DataSourcePO getById(String id) {
        return dataSourceMapper.selectById(id);
    }
    
    /**
     * 查询所有有效的数据来源
     */
    public List<DataSourcePO> getAll() {
        return dataSourceMapper.selectAll();
    }
    
    /**
     * 根据类型查询
     */
    public List<DataSourcePO> getByType(String sourceType) {
        return dataSourceMapper.selectByType(sourceType);
    }
    
    /**
     * 根据名称模糊查询
     */
    public List<DataSourcePO> getByNameLike(String sourceName) {
        return dataSourceMapper.selectByNameLike(sourceName);
    }
}

