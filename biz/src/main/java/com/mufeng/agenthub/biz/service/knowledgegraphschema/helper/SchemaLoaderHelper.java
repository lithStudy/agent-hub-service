package com.mufeng.agenthub.biz.service.knowledgegraphschema.helper;

import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaRelationshipDefinition;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.config.SchemaConstants;
import com.mufeng.agenthub.biz.service.knowledgegraphschema.model.SchemaDefinition;
import com.mufeng.agenthub.biz.dal.hmschemegraph.mapper.NamespaceMapper;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.ClassDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.ClassPropertyDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.NamespacePO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipDefinitionPO;
import com.mufeng.agenthub.biz.dal.hmschemegraph.po.RelationshipPropertyDefinitionPO;
import com.mufeng.agenthub.biz.service.hmschemegraph.SchemaDefinitionService;
import com.mufeng.agenthub.infrastructure.starter.knowledgegraph.context.NamespaceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Schema加载器 - 负责加载和管理Schema定义
 * 支持命名空间隔离，采用懒加载+缓存过期机制
 * 
 * 设计要点：
 * 1. 懒加载：首次访问时才加载对应namespace的schema
 * 2. 缓存过期：配置缓存有效期，过期后自动重新加载
 * 3. 命名空间隔离：每个namespace独立缓存
 *
 * @author System
 * @since 2025-09-27
 */
@Slf4j
@Component
public class SchemaLoaderHelper {
    
    @Autowired
    private SchemaDefinitionService schemaDefinitionService;
    
    @Autowired
    private NamespaceMapper namespaceMapper;
    
    /**
     * 缓存有效期（毫秒），默认5分钟
     */
    @Value("${schema.cache.expire-time:300000}")
    private long cacheExpireTime;
    
    /**
     * 命名空间缓存容器
     * 每个namespace维护独立的缓存数据和过期时间
     */
    private final Map<String, NamespaceCache> namespaceCaches = new ConcurrentHashMap<>();
    
    /**
     * 命名空间缓存数据结构
     */
    private static class NamespaceCache {
        /** 类定义映射 <className, SchemaDefinition> */
        private Map<String, SchemaDefinition> classDefinitions = new HashMap<>();
        
        /** 关系定义列表 */
        private List<SchemaRelationshipDefinition> relationshipDefinitions = new ArrayList<>();
        
        /** 缓存加载时间 */
        private long loadTime;
        
        public NamespaceCache() {
            this.loadTime = System.currentTimeMillis();
        }
        
        public boolean isExpired(long expireTime) {
            return System.currentTimeMillis() - loadTime > expireTime;
        }
    }
    
    /**
     * 获取当前namespace的缓存，如果不存在或已过期则加载
     * 
     * @return 当前namespace的缓存对象
     */
    private synchronized NamespaceCache getOrLoadCache() {
        String namespace = NamespaceContext.getCurrentNamespace();
        NamespaceCache cache = namespaceCaches.get(namespace);
        
        // 如果缓存不存在或已过期，重新加载
        if (cache == null || cache.isExpired(cacheExpireTime)) {
            log.info("命名空间[{}]缓存{}，开始加载Schema", namespace, 
                    cache == null ? "不存在" : "已过期");
            cache = loadSchemaFromDatabase(namespace);
            namespaceCaches.put(namespace, cache);
        }
        
        return cache;
    }
    
    /**
     * 从数据库加载指定namespace的Schema
     * 
     * @param namespace 命名空间
     * @return 加载的缓存对象
     */
    private NamespaceCache loadSchemaFromDatabase(String namespace) {
        log.info("开始从数据库加载命名空间[{}]的Schema定义", namespace);
        
        // 1. 根据namespace名称获取namespaceId
        NamespacePO namespacePO = namespaceMapper.selectByName(namespace);
        if (namespacePO == null) {
            log.warn("命名空间[{}]不存在，返回空缓存", namespace);
            return new NamespaceCache();
        }
        
        String namespaceId = namespacePO.getId();
        log.info("命名空间[{}]对应的ID为: {}", namespace, namespaceId);
        
        NamespaceCache cache = new NamespaceCache();
        
        // 2. 按namespaceId加载类定义
        Map<String, SchemaDefinitionService.ClassDefinitionWithProperties> classMap = 
                schemaDefinitionService.getAllClassDefinitionsByNamespaceId(namespaceId);
        
        // 构建classId到ClassDefinitionPO的映射，供后续关系定义使用
        Map<String, ClassDefinitionPO> classIdMap = new HashMap<>();

        for (Map.Entry<String, SchemaDefinitionService.ClassDefinitionWithProperties> entry : classMap.entrySet()) {
            ClassDefinitionPO classPO = entry.getValue().getClassDefinition();
            List<ClassPropertyDefinitionPO> properties = entry.getValue().getProperties();
            
            // 缓存类ID映射
            classIdMap.put(classPO.getId(), classPO);
            
            SchemaDefinition definition = new SchemaDefinition();
            definition.setClassName(classPO.getClassName());
            
            // 构建meta信息
            SchemaDefinition.MetaInfo meta = new SchemaDefinition.MetaInfo();
            meta.setDescription(classPO.getDescription());
            meta.setScope(classPO.getIsScope());
            meta.setSpecialPrompt(classPO.getSpecialPrompt());
            meta.setColor(classPO.getColor());
            definition.setMeta(meta);
            
            // 构建属性信息
            Map<String, String> propMap = new HashMap<>();
            for (ClassPropertyDefinitionPO prop : properties) {
                propMap.put(prop.getPropertyKey(), prop.getPropertyDisplay());
            }
            
            // 自动添加name和description属性（如果不存在）
            if (!propMap.containsKey(SchemaConstants.NAME_PROPERTY_KEY)) {
                propMap.put(SchemaConstants.NAME_PROPERTY_KEY, SchemaConstants.NAME_PROPERTY_DISPLAY);
            }
            if (!propMap.containsKey(SchemaConstants.DESCRIPTION_PROPERTY_KEY)) {
                propMap.put(SchemaConstants.DESCRIPTION_PROPERTY_KEY, SchemaConstants.DESCRIPTION_PROPERTY_DISPLAY);
            }
            
            definition.setProp(propMap);
            cache.classDefinitions.put(entry.getKey(), definition);
        }
        
        // 3. 按namespaceId加载关系定义
        List<SchemaDefinitionService.RelationshipDefinitionWithProperties> relationshipList = 
                schemaDefinitionService.getAllRelationshipDefinitionsByNamespaceId(namespaceId);
        
        // 将每条数据库记录转换为关系信息，并按start-end合并
        Map<String, SchemaRelationshipDefinition> relationshipMap = new HashMap<>();
        
        for (SchemaDefinitionService.RelationshipDefinitionWithProperties item : relationshipList) {
            RelationshipDefinitionPO relPO = item.getRelationshipDefinition();
            List<RelationshipPropertyDefinitionPO> properties = item.getProperties();
            
            // 从缓存的classIdMap中获取起始和结束类
            ClassDefinitionPO startClass = classIdMap.get(relPO.getStartClassId());
            ClassDefinitionPO endClass = classIdMap.get(relPO.getEndClassId());
            
            if (startClass == null || endClass == null) {
                log.warn("关系定义缺少起始或结束类：relationshipId={}, startClassId={}, endClassId={}", 
                        relPO.getId(), relPO.getStartClassId(), relPO.getEndClassId());
                continue;
            }
            
            // 构建关系信息
            SchemaRelationshipDefinition.RelationInfo relInfo = new SchemaRelationshipDefinition.RelationInfo();
            relInfo.setType(relPO.getRelationshipLabel());
            relInfo.setDescription(relPO.getDescription());
            
            // 构建属性信息
            Map<String, String> propMap = new HashMap<>();
            for (RelationshipPropertyDefinitionPO prop : properties) {
                propMap.put(prop.getPropertyKey(), prop.getPropertyDisplay());
            }
            relInfo.setProp(propMap);
            
            // 使用 start->end 组合作为key，将相同起点终点的关系合并
            String key = startClass.getClassName() + "->" + endClass.getClassName();
            
            SchemaRelationshipDefinition relDef = relationshipMap.computeIfAbsent(key, k -> {
                SchemaRelationshipDefinition def = new SchemaRelationshipDefinition();
                def.setStart(startClass.getClassName());
                def.setEnd(endClass.getClassName());
                def.setRel(new ArrayList<>());
                return def;
            });
            
            // 将当前关系添加到rel列表中
            relDef.getRel().add(relInfo);
        }
        
        // 转换为List存储
        cache.relationshipDefinitions = new ArrayList<>(relationshipMap.values());
        
        log.info("命名空间[{}]的Schema加载完成，共{}个类定义，{}个关系定义", 
                namespace, cache.classDefinitions.size(), cache.relationshipDefinitions.size());
        
        return cache;
    }
    
    /**
     * 获取类定义
     * 
     * @param className 类名
     * @return 类定义，不存在返回null
     */
    public SchemaDefinition getClassDefinition(String className) {
        NamespaceCache cache = getOrLoadCache();
        return cache.classDefinitions.get(className);
    }
    
    /**
     * 获取所有类定义
     * 
     * @return 当前namespace的所有类定义
     */
    public Map<String, SchemaDefinition> getAllClassDefinitions() {
        NamespaceCache cache = getOrLoadCache();
        return new HashMap<>(cache.classDefinitions);
    }
    
    /**
     * 获取所有关系定义
     * 
     * @return 当前namespace的所有关系定义
     */
    public List<SchemaRelationshipDefinition> getRelationshipDefinitions() {
        NamespaceCache cache = getOrLoadCache();
        return new ArrayList<>(cache.relationshipDefinitions);
    }
    
    /**
     * 获取两个类之间的关系定义
     * 
     * @param startClass 起始类名
     * @param endClass 结束类名
     * @return 关系定义，不存在返回null
     */
    public SchemaRelationshipDefinition getRelationship(String startClass, String endClass) {
        NamespaceCache cache = getOrLoadCache();
        return cache.relationshipDefinitions.stream()
            .filter(rel -> rel.getStart().equals(startClass) && rel.getEnd().equals(endClass))
            .findFirst()
            .orElse(null);
    }
    
    /**
     * 检查类是否存在
     * 
     * @param className 类名
     * @return 是否存在
     */
    public boolean classExists(String className) {
        return getClassDefinition(className) != null;
    }
    
    /**
     * 获取指定类作为起始节点的所有关系定义（出边）
     * 
     * @param className 类名
     * @return 出边关系列表
     */
    public List<SchemaRelationshipDefinition> getOutgoingRelationships(String className) {
        NamespaceCache cache = getOrLoadCache();
        return cache.relationshipDefinitions.stream()
            .filter(rel -> rel.getStart().equals(className))
            .toList();
    }
    
    /**
     * 获取指定类作为目标节点的所有关系定义（入边）
     * 
     * @param className 类名
     * @return 入边关系列表
     */
    public List<SchemaRelationshipDefinition> getIncomingRelationships(String className) {
        NamespaceCache cache = getOrLoadCache();
        return cache.relationshipDefinitions.stream()
            .filter(rel -> rel.getEnd().equals(className))
            .toList();
    }
    
    /**
     * 手动强制重新加载当前namespace的Schema缓存
     * 用于数据库变更后需要立即生效的场景
     */
    public synchronized void reloadSchema() {
        String namespace = NamespaceContext.getCurrentNamespace();
        log.info("强制重新加载命名空间[{}]的Schema定义", namespace);
        
        // 移除旧缓存，下次访问时会自动重新加载
        namespaceCaches.remove(namespace);
        
        // 立即加载新缓存
        getOrLoadCache();
        
        log.info("命名空间[{}]的Schema重新加载完成", namespace);
    }
    
    /**
     * 清除指定namespace的缓存
     * 
     * @param namespace 命名空间
     */
    public synchronized void clearNamespaceCache(String namespace) {
        namespaceCaches.remove(namespace);
        log.info("已清除命名空间[{}]的缓存", namespace);
    }
    
    /**
     * 清除所有namespace的缓存
     */
    public synchronized void clearAllCache() {
        namespaceCaches.clear();
        log.info("已清除所有命名空间的缓存");
    }
    
    /**
     * 检查指定类是否为范围值类（Scope类）
     * 
     * @param className 类名
     * @return 是否为范围值类
     */
    public boolean isRangeValueClass(String className) {
        SchemaDefinition definition = getClassDefinition(className);
        return definition != null && 
               definition.getMeta() != null && 
               Boolean.TRUE.equals(definition.getMeta().getScope());
    }
    
    /**
     * 获取所有范围值类的详细信息（用于调试和日志）
     * 
     * @return Map<类名, 类描述>
     */
    public Map<String, String> getRangeValueClassesWithDescription() {
        NamespaceCache cache = getOrLoadCache();
        return cache.classDefinitions.entrySet().stream()
            .filter(entry -> {
                SchemaDefinition definition = entry.getValue();
                return definition.getMeta() != null && 
                       Boolean.TRUE.equals(definition.getMeta().getScope());
            })
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> entry.getValue().getMeta().getDescription()
            ));
    }
    
    /**
     * 获取指定类的所有邻居节点信息（包括出边和入边）
     * 
     * @param className 类名
     * @return 邻居信息Map，包含outgoing和incoming两个key
     */
    public Map<String, Object> getNeighborInfo(String className) {
        Map<String, Object> neighborInfo = new HashMap<>();
        
        // 获取出边关系
        List<SchemaRelationshipDefinition> outgoingRels = getOutgoingRelationships(className);
        Map<String, Object> outgoing = new HashMap<>();
        for (SchemaRelationshipDefinition rel : outgoingRels) {
            Map<String, Object> relInfo = new HashMap<>();
            relInfo.put("targetClass", rel.getEnd());
            SchemaDefinition targetDef = getClassDefinition(rel.getEnd());
            if (targetDef != null && targetDef.getMeta() != null) {
                relInfo.put("targetDescription", targetDef.getMeta().getDescription());
            }
            relInfo.put("relationships", rel.getRel());
            outgoing.put(rel.getEnd(), relInfo);
        }
        neighborInfo.put("outgoing", outgoing);
        
        // 获取入边关系
        List<SchemaRelationshipDefinition> incomingRels = getIncomingRelationships(className);
        Map<String, Object> incoming = new HashMap<>();
        for (SchemaRelationshipDefinition rel : incomingRels) {
            Map<String, Object> relInfo = new HashMap<>();
            relInfo.put("sourceClass", rel.getStart());
            SchemaDefinition sourceDef = getClassDefinition(rel.getStart());
            if (sourceDef != null && sourceDef.getMeta() != null) {
                relInfo.put("sourceDescription", sourceDef.getMeta().getDescription());
            }
            relInfo.put("relationships", rel.getRel());
            incoming.put(rel.getStart(), relInfo);
        }
        neighborInfo.put("incoming", incoming);
        
        return neighborInfo;
    }
    
    /**
     * 检查指定关系是否存在
     * 
     * @param startClass 起始类名
     * @param endClass 结束类名
     * @param relationshipType 关系类型
     * @return 是否存在
     */
    public boolean relationshipExists(String startClass, String endClass, String relationshipType) {
        NamespaceCache cache = getOrLoadCache();
        return cache.relationshipDefinitions.stream()
            .anyMatch(rel -> rel.getStart().equals(startClass) && 
                           rel.getEnd().equals(endClass) &&
                           rel.getRel().stream()
                               .anyMatch(r -> r.getType().equals(relationshipType)));
    }
}
