-- agent-hub graphscheme 全量数据库初始化（SQLite）
-- 含：主 Schema、方案生成/评估、实例与关系生成记录
-- 说明：SQLite 索引名全局唯一，故部分索引名与 MySQL 脚本不同但语义一致

-- =============================================================================
-- 1. 主 Schema（命名空间、类/关系定义、数据源、布局、知识溯源）
-- =============================================================================

CREATE TABLE IF NOT EXISTS graphscheme_namespace
(
    pk_id          INTEGER PRIMARY KEY AUTOINCREMENT,
    id             VARCHAR(64) NOT NULL UNIQUE,
    namespace_name VARCHAR(100) NOT NULL,
    description    TEXT NOT NULL,
    gmt_created    DATETIME NOT NULL,
    gmt_modified   DATETIME NOT NULL,
    gmt_deleted    DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted     INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_ns_namespace_name ON graphscheme_namespace (namespace_name) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_class_definition (
    pk_id             INTEGER PRIMARY KEY AUTOINCREMENT,
    id                VARCHAR(64) NOT NULL UNIQUE,
    namespace_id      VARCHAR(64) NOT NULL,
    class_name        VARCHAR(100) NOT NULL,
    description       TEXT NOT NULL,
    is_scope          INTEGER DEFAULT 0,
    special_prompt    TEXT,
    color             VARCHAR(20) DEFAULT '#0074D9',
    gmt_created       DATETIME NOT NULL,
    gmt_modified      DATETIME NOT NULL,
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted        INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_class_name ON graphscheme_class_definition(class_name);
CREATE INDEX IF NOT EXISTS idx_class_gmt_deleted ON graphscheme_class_definition(gmt_deleted);
CREATE INDEX IF NOT EXISTS idx_class_gmt_modified ON graphscheme_class_definition(gmt_modified);
CREATE INDEX IF NOT EXISTS idx_class_is_scope ON graphscheme_class_definition(is_scope, is_deleted);

CREATE TABLE IF NOT EXISTS graphscheme_class_property_definition (
    pk_id             INTEGER PRIMARY KEY AUTOINCREMENT,
    id                VARCHAR(64) NOT NULL UNIQUE,
    class_id          VARCHAR(64) NOT NULL,
    property_key      VARCHAR(100) NOT NULL,
    property_display  VARCHAR(200) NOT NULL,
    gmt_created       DATETIME NOT NULL,
    gmt_modified      DATETIME NOT NULL,
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted        INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_class_property_class_id
    ON graphscheme_class_property_definition(class_id) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_relationship_definition (
    pk_id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id                  VARCHAR(64) NOT NULL UNIQUE,
    namespace_id        VARCHAR(64) NOT NULL,
    start_class_id      VARCHAR(64) NOT NULL,
    end_class_id        VARCHAR(64) NOT NULL,
    relationship_label  VARCHAR(100) NOT NULL,
    description         TEXT NOT NULL,
    gmt_created         DATETIME NOT NULL,
    gmt_modified        DATETIME NOT NULL,
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted          INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_rel_def_start_class
    ON graphscheme_relationship_definition(start_class_id) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_def_end_class
    ON graphscheme_relationship_definition(end_class_id) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_def_label
    ON graphscheme_relationship_definition(relationship_label) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_def_start_end
    ON graphscheme_relationship_definition(start_class_id, end_class_id) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_relationship_property_definition (
    pk_id             INTEGER PRIMARY KEY AUTOINCREMENT,
    id                VARCHAR(64) NOT NULL UNIQUE,
    relationship_id   VARCHAR(64) NOT NULL,
    property_key      VARCHAR(100) NOT NULL,
    property_display  VARCHAR(1024) NOT NULL,
    gmt_created       DATETIME NOT NULL,
    gmt_modified      DATETIME NOT NULL,
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted        INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_rel_property_rel_id
    ON graphscheme_relationship_property_definition(relationship_id) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_data_source (
    pk_id             INTEGER PRIMARY KEY AUTOINCREMENT,
    id                VARCHAR(64) NOT NULL UNIQUE,
    source_name       VARCHAR(200) NOT NULL,
    source_type       VARCHAR(50),
    overview          TEXT,
    content           TEXT,
    url               VARCHAR(500),
    gmt_created       DATETIME NOT NULL,
    gmt_modified      DATETIME NOT NULL,
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted        INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_source_name
    ON graphscheme_data_source(source_name) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_source_type
    ON graphscheme_data_source(source_type) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_graph_layout (
    pk_id             INTEGER PRIMARY KEY AUTOINCREMENT,
    id                VARCHAR(64) NOT NULL UNIQUE,
    namespace_id      VARCHAR(64) NOT NULL,
    layout_data       TEXT NOT NULL,
    gmt_created       DATETIME NOT NULL,
    gmt_modified      DATETIME NOT NULL,
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted        INTEGER DEFAULT 0 NOT NULL
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_layout_namespace_id
    ON graphscheme_graph_layout(namespace_id) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_instance_source_mapping (
    pk_id             INTEGER PRIMARY KEY AUTOINCREMENT,
    id                VARCHAR(64) NOT NULL UNIQUE,
    instance_type     VARCHAR(20) NOT NULL,
    instance_id       VARCHAR(500) NOT NULL,
    source_id         VARCHAR(64) NOT NULL,
    evidence_summary  TEXT,
    evidence_content  TEXT,
    search_type       VARCHAR(20) NOT NULL,
    relevance_score   REAL,
    gmt_created       DATETIME NOT NULL,
    gmt_modified      DATETIME NOT NULL,
    gmt_deleted       DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted        INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_ism_instance_type_id
    ON graphscheme_instance_source_mapping(instance_type, instance_id) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_ism_source_id
    ON graphscheme_instance_source_mapping(source_id) WHERE is_deleted = 0;

-- =============================================================================
-- 2. 方案生成与评估
-- =============================================================================

CREATE TABLE IF NOT EXISTS graphscheme_solution_generation_record (
    pk_id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id                  VARCHAR(64) NOT NULL UNIQUE,
    prompt              TEXT NOT NULL,
    placeholder_vars    TEXT,
    generation_result   TEXT,
    model_name          VARCHAR(50) DEFAULT 'qwen-32b',
    generation_time     INTEGER,
    status              INTEGER DEFAULT 0 NOT NULL,
    error_message       TEXT,
    batch_identifier    VARCHAR(50),
    gmt_created         DATETIME NOT NULL,
    gmt_modified        DATETIME NOT NULL,
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted          INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sol_gen_status
    ON graphscheme_solution_generation_record(status) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sol_gen_gmt_created
    ON graphscheme_solution_generation_record(gmt_created) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sol_gen_is_deleted
    ON graphscheme_solution_generation_record(is_deleted);
CREATE INDEX IF NOT EXISTS idx_sol_gen_batch_identifier
    ON graphscheme_solution_generation_record(batch_identifier) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_solution_evaluation_record (
    pk_id                   INTEGER PRIMARY KEY AUTOINCREMENT,
    id                      VARCHAR(64) NOT NULL UNIQUE,
    generation_record_id    VARCHAR(64) NOT NULL,
    evaluation_prompt       TEXT NOT NULL,
    placeholder_vars        TEXT,
    evaluation_result       TEXT,
    score                   REAL,
    model_name              VARCHAR(50) DEFAULT 'qwen-max',
    evaluation_time         INTEGER,
    status                  INTEGER DEFAULT 0 NOT NULL,
    error_message           TEXT,
    batch_identifier        VARCHAR(50),
    gmt_created             DATETIME NOT NULL,
    gmt_modified            DATETIME NOT NULL,
    gmt_deleted             DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted              INTEGER DEFAULT 0 NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sol_eval_generation_id
    ON graphscheme_solution_evaluation_record(generation_record_id) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sol_eval_status
    ON graphscheme_solution_evaluation_record(status) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sol_eval_score
    ON graphscheme_solution_evaluation_record(score) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sol_eval_gmt_created
    ON graphscheme_solution_evaluation_record(gmt_created) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sol_eval_is_deleted
    ON graphscheme_solution_evaluation_record(is_deleted);
CREATE INDEX IF NOT EXISTS idx_sol_eval_batch_identifier
    ON graphscheme_solution_evaluation_record(batch_identifier) WHERE is_deleted = 0;

-- =============================================================================
-- 3. 实例与关系生成记录（索引名与实例表区分，避免 SQLite 全局重名）
-- =============================================================================

CREATE TABLE IF NOT EXISTS graphscheme_instance_generation_record (
    pk_id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id                  VARCHAR(64) NOT NULL UNIQUE,
    batch_no            VARCHAR(50) NOT NULL,
    class_name          VARCHAR(100) NOT NULL,
    instance_name       VARCHAR(200) NOT NULL,
    description         TEXT,
    properties          TEXT,
    embedding           TEXT,
    review_status       INTEGER DEFAULT 0 NOT NULL,
    review_comment      TEXT,
    reviewer            VARCHAR(100),
    review_time         DATETIME,
    imported            INTEGER DEFAULT 0 NOT NULL,
    import_time         DATETIME,
    gmt_created         DATETIME NOT NULL,
    gmt_modified        DATETIME NOT NULL,
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted          INTEGER DEFAULT 0 NOT NULL,
    data_source_id      VARCHAR(64)
);
CREATE INDEX IF NOT EXISTS idx_ins_gen_batch_no
    ON graphscheme_instance_generation_record(batch_no) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_ins_gen_class_name
    ON graphscheme_instance_generation_record(class_name) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_ins_gen_review_status
    ON graphscheme_instance_generation_record(review_status) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_ins_gen_imported
    ON graphscheme_instance_generation_record(imported) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_ins_gen_gmt_created
    ON graphscheme_instance_generation_record(gmt_created) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_ins_gen_is_deleted
    ON graphscheme_instance_generation_record(is_deleted);
CREATE INDEX IF NOT EXISTS idx_ins_gen_data_source_id
    ON graphscheme_instance_generation_record(data_source_id) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS graphscheme_relationship_generation_record (
    pk_id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id                  VARCHAR(64) NOT NULL UNIQUE,
    batch_no            VARCHAR(50) NOT NULL,
    start_class         VARCHAR(100) NOT NULL,
    start_instance      VARCHAR(200) NOT NULL,
    end_class           VARCHAR(100) NOT NULL,
    end_instance        VARCHAR(200) NOT NULL,
    relationship_type   VARCHAR(100) NOT NULL,
    properties          TEXT,
    review_status       INTEGER DEFAULT 0 NOT NULL,
    review_comment      TEXT,
    reviewer            VARCHAR(100),
    review_time         DATETIME,
    imported            INTEGER DEFAULT 0 NOT NULL,
    import_time         DATETIME,
    gmt_created         DATETIME NOT NULL,
    gmt_modified        DATETIME NOT NULL,
    gmt_deleted         DATETIME DEFAULT '9999-12-31 23:59:59' NOT NULL,
    is_deleted          INTEGER DEFAULT 0 NOT NULL,
    data_source_id      VARCHAR(64)
);
CREATE INDEX IF NOT EXISTS idx_rel_gen_batch_no
    ON graphscheme_relationship_generation_record(batch_no) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_gen_start_class
    ON graphscheme_relationship_generation_record(start_class) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_gen_end_class
    ON graphscheme_relationship_generation_record(end_class) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_gen_type
    ON graphscheme_relationship_generation_record(relationship_type) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_gen_review_status
    ON graphscheme_relationship_generation_record(review_status) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_gen_imported
    ON graphscheme_relationship_generation_record(imported) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_gen_gmt_created
    ON graphscheme_relationship_generation_record(gmt_created) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_rel_gen_is_deleted
    ON graphscheme_relationship_generation_record(is_deleted);
CREATE INDEX IF NOT EXISTS idx_rel_gen_data_source_id
    ON graphscheme_relationship_generation_record(data_source_id) WHERE is_deleted = 0;
