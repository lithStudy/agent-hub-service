package com.mufeng.agenthub.biz.service.hmschemegraph;

import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.InstanceSourceMappingMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.InstanceSourceMappingPO;
import com.mufeng.agenthub.infrastructure.util.IdGeneratorUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 实例来源关联服务（知识溯源）
 *
 * @author System
 * @since 2025-11-28
 */
@Slf4j
@Repository
public class InstanceSourceMappingService {
    
    @Resource
    private InstanceSourceMappingMapper instanceSourceMappingMapper;
    
    /**
     * 创建实例来源关联
     */
    @Transactional(rollbackFor = Exception.class)
    public String create(InstanceSourceMappingPO po) {
        LocalDateTime now = LocalDateTime.now();
        String id = IdGeneratorUtils.getUlid();
        po.setId(id);
        po.setGmtCreated(now);
        po.setGmtModified(now);
        po.setGmtDeleted(LocalDateTime.of(9999, 12, 31, 23, 59, 59));
        po.setIsDeleted(0);
        instanceSourceMappingMapper.insert(po);
        return id;
    }
    
    /**
     * 更新实例来源关联
     */
    @Transactional(rollbackFor = Exception.class)
    public int update(InstanceSourceMappingPO po) {
        po.setGmtModified(LocalDateTime.now());
        return instanceSourceMappingMapper.updateById(po);
    }
    
    /**
     * 逻辑删除实例来源关联
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteById(String id) {
        LocalDateTime now = LocalDateTime.now();
        return instanceSourceMappingMapper.deleteById(id, now, 1);
    }
    
    /**
     * 根据ID查询
     */
    public InstanceSourceMappingPO getById(String id) {
        return instanceSourceMappingMapper.selectById(id);
    }
    
    /**
     * 根据实例查询所有关联的来源
     */
    public List<InstanceSourceMappingPO> getByInstance(String instanceType, String instanceId) {
        return instanceSourceMappingMapper.selectByInstance(instanceType, instanceId);
    }
    
    /**
     * 根据节点实例查询所有关联的来源
     */
    public List<InstanceSourceMappingPO> getByNodeInstance(String className, String instanceName) {
        String instanceId = InstanceSourceMappingPO.buildNodeInstanceId(className, instanceName);
        return getByInstance(InstanceSourceMappingPO.TYPE_NODE, instanceId);
    }
    
    /**
     * 根据关系实例查询所有关联的来源
     */
    public List<InstanceSourceMappingPO> getByRelationshipInstance(String startClass, String endClass,
            String relationshipType, String startInstance, String endInstance) {
        String instanceId = InstanceSourceMappingPO.buildRelationshipInstanceId(
                startClass, endClass, relationshipType, startInstance, endInstance);
        return getByInstance(InstanceSourceMappingPO.TYPE_RELATIONSHIP, instanceId);
    }
    
    /**
     * 根据数据来源ID查询所有关联
     */
    public List<InstanceSourceMappingPO> getBySourceId(String sourceId) {
        return instanceSourceMappingMapper.selectBySourceId(sourceId);
    }
    
    /**
     * 检查实例与来源的关联是否存在
     */
    public InstanceSourceMappingPO getByInstanceAndSource(String instanceType, String instanceId, String sourceId) {
        return instanceSourceMappingMapper.selectByInstanceAndSource(instanceType, instanceId, sourceId);
    }
    
    /**
     * 批量删除某实例的所有关联
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteByInstance(String instanceType, String instanceId) {
        LocalDateTime now = LocalDateTime.now();
        return instanceSourceMappingMapper.deleteByInstance(instanceType, instanceId, now, 1);
    }
    
    /**
     * 创建或更新实例来源关联
     * 如果已存在则更新，否则创建新记录
     */
    @Transactional(rollbackFor = Exception.class)
    public String createOrUpdate(InstanceSourceMappingPO po) {
        InstanceSourceMappingPO existing = getByInstanceAndSource(
                po.getInstanceType(), po.getInstanceId(), po.getSourceId());
        
        if (existing != null) {
            // 更新现有记录
            existing.setEvidenceSummary(po.getEvidenceSummary());
            existing.setEvidenceContent(po.getEvidenceContent());
            existing.setRelevanceScore(po.getRelevanceScore());
            update(existing);
            return existing.getId();
        } else {
            // 创建新记录
            return create(po);
        }
    }
}

