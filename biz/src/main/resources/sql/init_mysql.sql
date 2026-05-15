-- agent-hub graphscheme 全量数据库初始化（MySQL）
-- 含：主 Schema、方案生成/评估、实例与关系生成记录

-- =============================================================================
-- 1. 主 Schema（命名空间、类/关系定义、数据源、布局、知识溯源）
-- =============================================================================

CREATE TABLE IF NOT EXISTS graphscheme_namespace
(
    pk_id          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id             VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    namespace_name VARCHAR(100) not null COMMENT '命名空间名称',
    description    TEXT NOT NULL COMMENT '描述',
    gmt_created    DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified   DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted    DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted     TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    KEY idx_namespace_name (namespace_name),
    KEY uk_id (id)
) COMMENT='命名空间';

CREATE TABLE IF NOT EXISTS graphscheme_class_definition (
    pk_id             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    namespace_id      VARCHAR(64) NOT NULL COMMENT '命名空间',
    class_name        VARCHAR(100) NOT NULL COMMENT '类名',
    description       TEXT NOT NULL COMMENT '类描述',
    is_scope          TINYINT(1) DEFAULT 0 COMMENT '是否是范围值类',
    special_prompt    TEXT COMMENT '特殊提示词',
    color             VARCHAR(20) DEFAULT '#0074D9' COMMENT '节点颜色（十六进制格式）',
    gmt_created       DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified      DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted        TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    KEY idx_class_name (class_name),
    KEY idx_is_scope (is_scope, is_deleted),
    KEY idx_class_gmt_modified (gmt_modified),
    KEY uk_id (id)
) COMMENT='类定义表';

CREATE TABLE IF NOT EXISTS graphscheme_class_property_definition (
    pk_id             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    class_id          VARCHAR(64) NOT NULL COMMENT '所属类ID',
    property_key      VARCHAR(100) NOT NULL COMMENT '属性键',
    property_display  VARCHAR(200) NOT NULL COMMENT '属性显示名称',
    gmt_created       DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified      DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted        TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    KEY idx_class_property_class_id (class_id, is_deleted),
    KEY uk_id (id)
) COMMENT='类属性定义表';

CREATE TABLE IF NOT EXISTS graphscheme_relationship_definition (
    pk_id               BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                  VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    namespace_id        VARCHAR(64) NOT NULL COMMENT '命名空间',
    start_class_id      VARCHAR(64) NOT NULL COMMENT '起始类ID',
    end_class_id        VARCHAR(64) NOT NULL COMMENT '结束类ID',
    relationship_label  VARCHAR(100) NOT NULL COMMENT '关系标签',
    description         TEXT NOT NULL COMMENT '关系描述',
    gmt_created         DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified        DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted          TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    KEY idx_relationship_start_class (start_class_id, is_deleted),
    KEY idx_relationship_end_class (end_class_id, is_deleted),
    KEY idx_relationship_label (relationship_label, is_deleted),
    KEY idx_relationship_start_end (start_class_id, end_class_id, is_deleted),
    KEY uk_id (id)
) COMMENT='关系定义表';

CREATE TABLE IF NOT EXISTS graphscheme_relationship_property_definition (
    pk_id             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    relationship_id   VARCHAR(64) NOT NULL COMMENT '所属关系ID',
    property_key      VARCHAR(100) NOT NULL COMMENT '属性键',
    property_display  VARCHAR(1024) NOT NULL COMMENT '属性显示名称',
    gmt_created       DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified      DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted        TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    KEY idx_rel_property_rel_id (relationship_id, is_deleted),
    KEY uk_id (id)
) COMMENT='关系属性定义表';

CREATE TABLE IF NOT EXISTS graphscheme_data_source (
    pk_id             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    source_name       VARCHAR(200) NOT NULL COMMENT '数据来源名称',
    source_type       VARCHAR(50) COMMENT '数据来源类型（如：文献、指南、专家经验等）',
    overview          TEXT COMMENT '概览',
    content           TEXT COMMENT '内容',
    url               VARCHAR(500) COMMENT '链接',
    gmt_created       DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified      DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted        TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    KEY idx_source_name (source_name, is_deleted),
    KEY idx_source_type (source_type, is_deleted),
    KEY uk_id (id)
) COMMENT='数据来源表';

CREATE TABLE IF NOT EXISTS graphscheme_graph_layout (
    pk_id             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    namespace_id      VARCHAR(64) NOT NULL COMMENT '命名空间ID',
    layout_data       TEXT NOT NULL COMMENT '布局数据（JSON格式）',
    gmt_created       DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified      DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted        TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    UNIQUE KEY uk_namespace_id (namespace_id, is_deleted),
    KEY uk_id (id)
) COMMENT='图谱布局表';

CREATE TABLE IF NOT EXISTS graphscheme_instance_source_mapping (
    pk_id             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    instance_type     VARCHAR(20) NOT NULL COMMENT '实例类型：node-节点实例，relationship-关系实例',
    instance_id       VARCHAR(500) NOT NULL COMMENT '实例标识（节点：className::instanceName，关系：startClass::endClass::relationshipType::startInstance::endInstance）',
    source_id         VARCHAR(64) NOT NULL COMMENT '关联的数据来源ID',
    evidence_summary  TEXT COMMENT '依据摘要（AI自动生成）',
    evidence_content  TEXT COMMENT '依据原文片段',
    search_type       VARCHAR(20) NOT NULL COMMENT '搜索类型：file_upload-文件上传，web_search-联网搜索',
    relevance_score   DECIMAL(3,1) COMMENT '相关度评分（1-10）',
    gmt_created       DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified      DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '逻辑删除时间',
    is_deleted        TINYINT(1) DEFAULT 0 NOT NULL COMMENT '是否删除，0:未删除，1:已删除',
    KEY idx_instance_type_id (instance_type, instance_id, is_deleted),
    KEY idx_source_id (source_id, is_deleted),
    KEY uk_id (id)
) COMMENT='实例来源关联表（知识溯源）';

-- =============================================================================
-- 2. 方案生成与评估
-- =============================================================================

CREATE TABLE IF NOT EXISTS graphscheme_solution_generation_record (
    pk_id               BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                  VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    prompt              TEXT NOT NULL COMMENT '生成提示词',
    placeholder_vars    TEXT COMMENT '占位符变量（JSON格式）',
    generation_result   MEDIUMTEXT COMMENT '生成结果',
    model_name          VARCHAR(50) DEFAULT 'qwen-32b' COMMENT '使用的模型名称',
    generation_time     BIGINT COMMENT '生成耗时（毫秒）',
    status              TINYINT DEFAULT 0 NOT NULL COMMENT '状态：0-生成中，1-成功，2-失败',
    error_message       TEXT COMMENT '错误信息',
    batch_identifier    VARCHAR(50) COMMENT '批量标识',
    gmt_created         DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified        DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '删除时间',
    is_deleted          TINYINT DEFAULT 0 NOT NULL COMMENT '0:未删除, 1:已删除',
    INDEX idx_solution_generation_status (status, is_deleted),
    KEY uk_id (id)
) COMMENT='方案生成记录表';

CREATE TABLE IF NOT EXISTS graphscheme_solution_evaluation_record (
    pk_id                   BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                      VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    generation_record_id    VARCHAR(64) NOT NULL COMMENT '关联的生成记录ID',
    evaluation_prompt       TEXT NOT NULL COMMENT '评估提示词',
    placeholder_vars        TEXT COMMENT '占位符变量（JSON格式，不含固定占位符）',
    evaluation_result       MEDIUMTEXT COMMENT '评估结果',
    score                   DECIMAL(5,2) COMMENT '方案评分总分',
    model_name              VARCHAR(50) DEFAULT 'qwen-max' COMMENT '使用的模型名称',
    evaluation_time         BIGINT COMMENT '评估耗时（毫秒）',
    status                  TINYINT DEFAULT 0 NOT NULL COMMENT '状态：0-评估中，1-成功，2-失败',
    error_message           TEXT COMMENT '错误信息',
    batch_identifier        VARCHAR(50) COMMENT '批量标识',
    gmt_created             DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified            DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted             DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '删除时间',
    is_deleted              TINYINT DEFAULT 0 NOT NULL COMMENT '0:未删除, 1:已删除',
    INDEX idx_solution_evaluation_generation_id (generation_record_id, is_deleted),
    INDEX idx_solution_evaluation_status (status, is_deleted),
    INDEX idx_solution_evaluation_score (score, is_deleted),
    INDEX idx_solution_evaluation_gmt_created (gmt_created, is_deleted),
    KEY uk_id (id)
) COMMENT='方案评估记录表';

-- =============================================================================
-- 3. 实例与关系生成记录
-- =============================================================================

CREATE TABLE IF NOT EXISTS graphscheme_instance_generation_record (
    pk_id               BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                  VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    batch_no            VARCHAR(50) NOT NULL COMMENT '批次号，格式：yyyyMMddHHmmss_className',
    class_name          VARCHAR(100) NOT NULL COMMENT '类名',
    instance_name       VARCHAR(200) NOT NULL COMMENT '实例名称',
    description         TEXT COMMENT '实例描述',
    properties          TEXT COMMENT '其他属性（JSON格式）',
    embedding           MEDIUMTEXT COMMENT '向量数据（JSON数组格式）',
    review_status       TINYINT DEFAULT 0 NOT NULL COMMENT '审核状态：0-待审核，1-已通过，2-已拒绝',
    review_comment      TEXT COMMENT '审核意见',
    reviewer            VARCHAR(100) COMMENT '审核人',
    review_time         DATETIME COMMENT '审核时间',
    imported            TINYINT DEFAULT 0 NOT NULL COMMENT '是否已导入：0-未导入，1-已导入',
    import_time         DATETIME COMMENT '导入时间',
    gmt_created         DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified        DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '删除时间',
    is_deleted          TINYINT DEFAULT 0 NOT NULL COMMENT '0:未删除, 1:已删除',
    data_source_id      VARCHAR(64) COMMENT '数据来源ID',
    INDEX idx_instance_batch_no (batch_no, is_deleted),
    INDEX idx_instance_class_name (class_name, is_deleted),
    INDEX idx_instance_review_status (review_status, is_deleted),
    INDEX idx_instance_imported (imported, is_deleted),
    INDEX idx_data_source_id (data_source_id, is_deleted),
    KEY uk_id (id)
) COMMENT='实例生成记录表';

CREATE TABLE IF NOT EXISTS graphscheme_relationship_generation_record (
    pk_id               BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '物理主键ID',
    id                  VARCHAR(64) NOT NULL UNIQUE COMMENT '业务id',
    batch_no            VARCHAR(50) NOT NULL COMMENT '批次号，格式：yyyyMMddHHmmss_startClass_endClass',
    start_class         VARCHAR(100) NOT NULL COMMENT '起始节点类名',
    start_instance      VARCHAR(200) NOT NULL COMMENT '起始节点实例名',
    end_class           VARCHAR(100) NOT NULL COMMENT '目标节点类名',
    end_instance        VARCHAR(200) NOT NULL COMMENT '目标节点实例名',
    relationship_type   VARCHAR(100) NOT NULL COMMENT '关系类型',
    properties          TEXT COMMENT '关系属性（JSON格式）',
    review_status       TINYINT DEFAULT 0 NOT NULL COMMENT '审核状态：0-待审核，1-已通过，2-已拒绝',
    review_comment      TEXT COMMENT '审核意见',
    reviewer            VARCHAR(100) COMMENT '审核人',
    review_time         DATETIME COMMENT '审核时间',
    imported            TINYINT DEFAULT 0 NOT NULL COMMENT '是否已导入：0-未导入，1-已导入',
    import_time         DATETIME COMMENT '导入时间',
    gmt_created         DATETIME NOT NULL COMMENT '创建时间',
    gmt_modified        DATETIME NOT NULL COMMENT '修改时间',
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL COMMENT '删除时间',
    is_deleted          TINYINT DEFAULT 0 NOT NULL COMMENT '0:未删除, 1:已删除',
    data_source_id      VARCHAR(64) COMMENT '数据来源ID',
    INDEX idx_relationship_batch_no (batch_no, is_deleted),
    INDEX idx_relationship_start_class (start_class, is_deleted),
    INDEX idx_relationship_end_class (end_class, is_deleted),
    INDEX idx_relationship_type (relationship_type, is_deleted),
    INDEX idx_relationship_review_status (review_status, is_deleted),
    INDEX idx_relationship_imported (imported, is_deleted),
    INDEX idx_data_source_id (data_source_id, is_deleted),
    KEY uk_id (id)
) COMMENT='关系生成记录表';
