-- ----------------------------------------------------------------------------
-- Thops 数据库表结构与初始数据（PostgreSQL 16）
--
-- 共 45 张表：系统管理域 sys_* 12 张，CI/CD 业务域 dev_* 33 张；
-- 初始数据为默认租户、超级管理员、默认项目，以及 CI/CD 菜单、按钮权限码和示例角色。
-- 菜单 perms 与后端 @PreAuthorize / 前端 can() 一致，生产库按需调整 id、图标与角色授权。
--
-- 使用方式：
--   createdb -E UTF8 thops
--   psql -d thops -f thops-schema.sql
--
-- 注意：
--   1. 本脚本是全量初始化：每张表先 DROP 再 CREATE，重复执行会清空已有数据，执行前请先备份。
--   2. 知识库向量检索依赖 pgvector 扩展，执行脚本的账号需具备创建扩展权限。
--      数据库未安装 pgvector 时，CREATE EXTENSION 与 dev_kb_vector 会报错，其余表不受影响；
--      装好扩展后单独补执行这两段即可，不要整体重跑（会把其他表的数据清空）。
--   3. PostgreSQL 不支持在 CREATE TABLE 内写注释，表和列的注释放在紧随其后的 COMMENT ON。
--
-- 命名与字段规范：
--   1. 表名 snake_case，业务表统一 dev_ 前缀；主键统一 id。
--   2. 外键字段统一 {对象}_id；状态字段统一 {对象}_status 或 status；时间字段统一 *_time / *_at。
--   3. 主键 bigint，雪花 ID 由应用生成（MyBatis-Plus assign_id）。
--   4. 状态、布尔语义统一 smallint（避免 boolean 与 Java Integer 映射不一致）。
--   5. 结构化配置统一 jsonb；加密凭据统一 text（AES-GCM 整段密文，不存 jsonb）。
--   6. 时间统一 timestamp(0)；金额/指标统一 numeric；时长统一 duration_seconds（秒）。
--   7. 所有表、所有字段必须有 COMMENT ON，便于 DBeaver / Navicat / information_schema 直接查看。
--   8. 逻辑删除统一 is_deleted（0=否，1=是）；业务唯一索引均带 WHERE is_deleted = 0。
--   9. 必备索引：外键列、列表过滤列、状态收敛列、时间排序列；唯一索引前缀已覆盖的列不重复建索引。
--   10. 系统域 sys_* 表沿用原系统约定：带 tenant_id 的表默认 '000000'，为保留列不做多租户（插入不强制传值）；
--       三张关联表 sys_role_menu、sys_role_dept、sys_user_role 使用复合主键。
-- ----------------------------------------------------------------------------

SET client_encoding = 'UTF8';
SET TIME ZONE 'Asia/Shanghai';
SET search_path TO public;

-- ----------------------------
-- Extension structure for vector
-- ----------------------------
CREATE EXTENSION IF NOT EXISTS vector;

-- ----------------------------
-- Table structure for dev_ai_analysis
-- ----------------------------
DROP TABLE IF EXISTS dev_ai_analysis;
CREATE TABLE dev_ai_analysis (
    id            bigint        NOT NULL,
    run_id        bigint        NOT NULL,
    stage_key     varchar(64),
    category      smallint      NOT NULL DEFAULT 9,
    conclusion    varchar(1000),
    evidence      text,
    suggestion    text,
    confidence    numeric(5,2),
    raw_response  text,
    status        smallint      NOT NULL DEFAULT 0,
    feedback      smallint,
    feedback_user bigint,
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_ai_analysis PRIMARY KEY (id)
);
COMMENT ON TABLE dev_ai_analysis IS 'AI失败归因表';
COMMENT ON COLUMN dev_ai_analysis.id IS '主键id';
COMMENT ON COLUMN dev_ai_analysis.run_id IS '运行id';
COMMENT ON COLUMN dev_ai_analysis.stage_key IS '失败阶段标识';
COMMENT ON COLUMN dev_ai_analysis.category IS '根因分类 1=代码编译 2=依赖缺失 3=单测失败 4=质量门禁 5=镜像构建 6=部署失败 7=环境配置 8=资源不足 9=其他';
COMMENT ON COLUMN dev_ai_analysis.conclusion IS '一句话结论';
COMMENT ON COLUMN dev_ai_analysis.evidence IS '证据片段';
COMMENT ON COLUMN dev_ai_analysis.suggestion IS '建议动作';
COMMENT ON COLUMN dev_ai_analysis.confidence IS '置信度 0~1';
COMMENT ON COLUMN dev_ai_analysis.raw_response IS '模型原始响应';
COMMENT ON COLUMN dev_ai_analysis.status IS '归因状态 0=待分析 1=成功 2=跳过 3=失败';
COMMENT ON COLUMN dev_ai_analysis.feedback IS '用户反馈 1=有用 2=无用';
COMMENT ON COLUMN dev_ai_analysis.feedback_user IS '反馈人用户id';
COMMENT ON COLUMN dev_ai_analysis.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_ai_analysis.create_time IS '创建时间';
COMMENT ON COLUMN dev_ai_analysis.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_ai_analysis.update_time IS '更新时间';
COMMENT ON COLUMN dev_ai_analysis.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_ai_analysis_run ON dev_ai_analysis (run_id) WHERE is_deleted = 0;
CREATE INDEX idx_dev_ai_analysis_category ON dev_ai_analysis (category, create_time DESC);
CREATE INDEX idx_dev_ai_analysis_status ON dev_ai_analysis (status);
CREATE INDEX idx_dev_ai_analysis_feedback ON dev_ai_analysis (feedback);

-- ----------------------------
-- Records of dev_ai_analysis
-- ----------------------------

-- ----------------------------
-- Table structure for dev_app
-- ----------------------------
DROP TABLE IF EXISTS dev_app;
CREATE TABLE dev_app (
    id               bigint        NOT NULL,
    project_id       bigint        NOT NULL,
    code             varchar(32)   NOT NULL,
    name             varchar(64)   NOT NULL,
    repo_id          bigint,
    default_branch   varchar(128),
    build_type       smallint      NOT NULL DEFAULT 1,
    owner_id         bigint,
    description      varchar(500),
    status           smallint      NOT NULL DEFAULT 1,
    main_pipeline_id bigint,
    webhook_cipher   text,
    create_user      bigint,
    create_time      timestamp(0),
    update_user      bigint,
    update_time      timestamp(0),
    is_deleted       smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_app PRIMARY KEY (id)
);
COMMENT ON TABLE dev_app IS '应用表';
COMMENT ON COLUMN dev_app.id IS '主键id';
COMMENT ON COLUMN dev_app.project_id IS '归属项目id';
COMMENT ON COLUMN dev_app.code IS '应用编码，全局唯一且不可变';
COMMENT ON COLUMN dev_app.name IS '应用名称';
COMMENT ON COLUMN dev_app.repo_id IS '绑定的代码源id，可空';
COMMENT ON COLUMN dev_app.default_branch IS '默认分支';
COMMENT ON COLUMN dev_app.build_type IS '构建类型 1=MAVEN 2=NODE 3=DOCKERFILE';
COMMENT ON COLUMN dev_app.owner_id IS '负责人用户id';
COMMENT ON COLUMN dev_app.description IS '应用描述';
COMMENT ON COLUMN dev_app.status IS '状态 1=启用 0=停用 2=归档';
COMMENT ON COLUMN dev_app.main_pipeline_id IS '主流水线id，用于手动触发默认带出';
COMMENT ON COLUMN dev_app.webhook_cipher IS 'webhook 密钥的 AES-GCM 密文';
COMMENT ON COLUMN dev_app.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_app.create_time IS '创建时间';
COMMENT ON COLUMN dev_app.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_app.update_time IS '更新时间';
COMMENT ON COLUMN dev_app.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_app_code ON dev_app (code) WHERE is_deleted = 0;
CREATE INDEX idx_dev_app_project_id ON dev_app (project_id);
CREATE INDEX idx_dev_app_repo_id ON dev_app (repo_id);
CREATE INDEX idx_dev_app_owner_id ON dev_app (owner_id);
CREATE INDEX idx_dev_app_status ON dev_app (status);
CREATE INDEX idx_dev_app_main_pipeline_id ON dev_app (main_pipeline_id);

-- ----------------------------
-- Records of dev_app
-- ----------------------------

-- ----------------------------
-- Table structure for dev_app_deploy
-- ----------------------------
DROP TABLE IF EXISTS dev_app_deploy;
CREATE TABLE dev_app_deploy (
    id                bigint       NOT NULL,
    env_id            bigint       NOT NULL,
    name              varchar(64)  NOT NULL,
    host              varchar(255),
    port              integer,
    username          varchar(64),
    credential_cipher text,
    deploy_params     jsonb,
    script_mode       smallint     NOT NULL DEFAULT 3,
    script_path       varchar(512),
    script_cipher     text,
    script_shell      varchar(16)  NOT NULL DEFAULT 'bash',
    continue_on_error smallint     NOT NULL DEFAULT 0,
    create_user       bigint,
    create_time       timestamp(0),
    update_user       bigint,
    update_time       timestamp(0),
    is_deleted        smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_app_deploy PRIMARY KEY (id)
);
COMMENT ON TABLE dev_app_deploy IS '应用部署表：应用环境下的一台服务器或一个集群';
COMMENT ON COLUMN dev_app_deploy.id IS '主键id';
COMMENT ON COLUMN dev_app_deploy.env_id IS '应用环境id（dev_app_env.id）';
COMMENT ON COLUMN dev_app_deploy.name IS '部署名称，环境内唯一，如 web-01';
COMMENT ON COLUMN dev_app_deploy.host IS '主机地址：SSH/Docker 必填（IP、域名或 tcp://host:port）；K8s 可空';
COMMENT ON COLUMN dev_app_deploy.port IS 'SSH 端口，空表示 22；Docker/K8s 为空';
COMMENT ON COLUMN dev_app_deploy.username IS 'SSH 登录用户名';
COMMENT ON COLUMN dev_app_deploy.credential_cipher IS '凭据的 AES-GCM 密文 JSON：SSH {password,privateKey,passphrase}；Docker {certPath}；K8s {kubeconfig,inCluster}';
COMMENT ON COLUMN dev_app_deploy.deploy_params IS '部署参数 JSON：SSH {targetDir}；Docker {container,ports,volume,env}；K8s {namespace,workload,container}';
COMMENT ON COLUMN dev_app_deploy.script_mode IS '脚本来源 1=远程路径 2=手动脚本 3=流水线任务脚本';
COMMENT ON COLUMN dev_app_deploy.script_path IS '远程脚本路径，script_mode=1 时必填';
COMMENT ON COLUMN dev_app_deploy.script_cipher IS '手动脚本内容的 AES-GCM 密文，script_mode=2 时使用';
COMMENT ON COLUMN dev_app_deploy.script_shell IS '脚本解释器 bash/sh';
COMMENT ON COLUMN dev_app_deploy.continue_on_error IS '失败后是否继续下一条部署 0=否 1=是';
COMMENT ON COLUMN dev_app_deploy.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_app_deploy.create_time IS '创建时间';
COMMENT ON COLUMN dev_app_deploy.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_app_deploy.update_time IS '更新时间';
COMMENT ON COLUMN dev_app_deploy.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_app_deploy_name ON dev_app_deploy (env_id, name) WHERE is_deleted = 0;

-- ----------------------------
-- Records of dev_app_deploy
-- ----------------------------

-- ----------------------------
-- Table structure for dev_app_env
-- ----------------------------
DROP TABLE IF EXISTS dev_app_env;
CREATE TABLE dev_app_env (
    id                  bigint       NOT NULL,
    app_id              bigint       NOT NULL,
    code                varchar(32)  NOT NULL,
    name                varchar(64)  NOT NULL,
    type                smallint     NOT NULL,
    deploy_type         smallint     NOT NULL,
    require_approval    smallint     NOT NULL DEFAULT 0,
    release_window      varchar(64),
    approver_config     jsonb,
    gate_config         jsonb,
    smoke_url           varchar(512),
    smoke_expect_status smallint,
    sort                integer      NOT NULL DEFAULT 1,
    status              smallint     NOT NULL DEFAULT 1,
    create_user         bigint,
    create_time         timestamp(0),
    update_user         bigint,
    update_time         timestamp(0),
    is_deleted          smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_app_env PRIMARY KEY (id)
);
COMMENT ON TABLE dev_app_env IS '应用环境表：一行表示一个应用的一个环境';
COMMENT ON COLUMN dev_app_env.id IS '主键id';
COMMENT ON COLUMN dev_app_env.app_id IS '应用id';
COMMENT ON COLUMN dev_app_env.code IS '环境编码，应用内唯一，如 dev / staging / prod';
COMMENT ON COLUMN dev_app_env.name IS '环境名称';
COMMENT ON COLUMN dev_app_env.type IS '环境类型 1=DEV 2=STAGING 3=PROD';
COMMENT ON COLUMN dev_app_env.deploy_type IS '部署方式 1=SSH 2=Docker 3=K8s';
COMMENT ON COLUMN dev_app_env.require_approval IS '是否需要审批 0=否 1=是，生产环境默认 1';
COMMENT ON COLUMN dev_app_env.release_window IS '发布窗口 HH:mm-HH:mm，空表示不限';
COMMENT ON COLUMN dev_app_env.approver_config IS '审批流配置 JSON';
COMMENT ON COLUMN dev_app_env.gate_config IS '发布门禁配置 JSON';
COMMENT ON COLUMN dev_app_env.smoke_url IS '冒烟测试地址，发布部署成功后探测，留空跳过';
COMMENT ON COLUMN dev_app_env.smoke_expect_status IS '冒烟期望的 HTTP 状态码，留空用执行器默认值 200';
COMMENT ON COLUMN dev_app_env.sort IS '排序';
COMMENT ON COLUMN dev_app_env.status IS '状态 1=启用 0=停用';
COMMENT ON COLUMN dev_app_env.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_app_env.create_time IS '创建时间';
COMMENT ON COLUMN dev_app_env.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_app_env.update_time IS '更新时间';
COMMENT ON COLUMN dev_app_env.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_app_env_code ON dev_app_env (app_id, code) WHERE is_deleted = 0;
CREATE INDEX idx_dev_app_env_type ON dev_app_env (type);

-- ----------------------------
-- Records of dev_app_env
-- ----------------------------

-- ----------------------------
-- Table structure for dev_app_member
-- ----------------------------
DROP TABLE IF EXISTS dev_app_member;
CREATE TABLE dev_app_member (
    id          bigint      NOT NULL,
    app_id      bigint      NOT NULL,
    user_id     bigint      NOT NULL,
    role        varchar(16) NOT NULL,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_app_member PRIMARY KEY (id)
);
COMMENT ON TABLE dev_app_member IS '应用成员表';
COMMENT ON COLUMN dev_app_member.id IS '主键id';
COMMENT ON COLUMN dev_app_member.app_id IS '应用id';
COMMENT ON COLUMN dev_app_member.user_id IS '用户id';
COMMENT ON COLUMN dev_app_member.role IS '成员角色 OWNER=负责人 DEV=开发 RELEASE=发布经理';
COMMENT ON COLUMN dev_app_member.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_app_member.create_time IS '创建时间';
COMMENT ON COLUMN dev_app_member.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_app_member.update_time IS '更新时间';
COMMENT ON COLUMN dev_app_member.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_app_member ON dev_app_member (app_id, user_id) WHERE is_deleted = 0;
CREATE INDEX idx_dev_app_member_user_id ON dev_app_member (user_id);
CREATE INDEX idx_dev_app_member_app_role ON dev_app_member (app_id, role);

-- ----------------------------
-- Records of dev_app_member
-- ----------------------------

-- ----------------------------
-- Table structure for dev_approval
-- ----------------------------
DROP TABLE IF EXISTS dev_approval;
CREATE TABLE dev_approval (
    id              bigint       NOT NULL,
    release_id      bigint,
    run_id          bigint,
    stage_key       varchar(64),
    env_id          bigint,
    type            smallint     NOT NULL DEFAULT 1,
    status          smallint     NOT NULL DEFAULT 0,
    level           integer      NOT NULL DEFAULT 1,
    total_level     integer      NOT NULL DEFAULT 1,
    approver_id     bigint,
    approver_config jsonb,
    channel         smallint,
    comment         varchar(1000),
    handle_user     bigint,
    handle_time     timestamp(0),
    expire_at       timestamp(0),
    version         integer      NOT NULL DEFAULT 0,
    reason          varchar(1000),
    metric          smallint,
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_approval PRIMARY KEY (id)
);
COMMENT ON TABLE dev_approval IS '审批表';
COMMENT ON COLUMN dev_approval.id IS '主键id';
COMMENT ON COLUMN dev_approval.release_id IS '发布单id，发布审批使用';
COMMENT ON COLUMN dev_approval.run_id IS '运行id，运行内审批使用';
COMMENT ON COLUMN dev_approval.stage_key IS '运行内审批对应的阶段标识';
COMMENT ON COLUMN dev_approval.env_id IS '审批所属应用环境id（dev_app_env.id），用于按环境类型推送渠道';
COMMENT ON COLUMN dev_approval.type IS '审批类型 1=RELEASE 发布审批 2=EXEMPT 门禁豁免 3=RUN 流水线审批';
COMMENT ON COLUMN dev_approval.status IS '审批状态 0=待处理 1=通过 2=拒绝 3=过期';
COMMENT ON COLUMN dev_approval.level IS '当前审批级别，从 1 开始';
COMMENT ON COLUMN dev_approval.total_level IS '审批总级数';
COMMENT ON COLUMN dev_approval.approver_id IS '当前审批人用户id，角色审批为空';
COMMENT ON COLUMN dev_approval.approver_config IS '审批人快照 JSON';
COMMENT ON COLUMN dev_approval.channel IS '处理渠道 0=平台 1=企微 2=钉钉';
COMMENT ON COLUMN dev_approval.comment IS '审批意见';
COMMENT ON COLUMN dev_approval.handle_user IS '处理人用户id';
COMMENT ON COLUMN dev_approval.handle_time IS '处理时间';
COMMENT ON COLUMN dev_approval.expire_at IS '过期时间';
COMMENT ON COLUMN dev_approval.version IS '乐观锁版本号';
COMMENT ON COLUMN dev_approval.reason IS '豁免原因';
COMMENT ON COLUMN dev_approval.metric IS '豁免指标，EXEMPT 审批使用';
COMMENT ON COLUMN dev_approval.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_approval.create_time IS '创建时间';
COMMENT ON COLUMN dev_approval.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_approval.update_time IS '更新时间';
COMMENT ON COLUMN dev_approval.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_approval_release_status ON dev_approval (release_id, status);
CREATE INDEX idx_dev_approval_run_status ON dev_approval (run_id, status);
CREATE INDEX idx_dev_approval_status_expire ON dev_approval (status, expire_at);
CREATE INDEX idx_dev_approval_approver_status ON dev_approval (approver_id, status);
CREATE INDEX idx_dev_approval_create_time ON dev_approval (create_time DESC);

-- ----------------------------
-- Records of dev_approval
-- ----------------------------

-- ----------------------------
-- Table structure for dev_artifact
-- ----------------------------
DROP TABLE IF EXISTS dev_artifact;
CREATE TABLE dev_artifact (
    id          bigint        NOT NULL,
    app_id      bigint        NOT NULL,
    run_id      bigint,
    registry    varchar(255),
    image       varchar(255)  NOT NULL,
    tag         varchar(128)  NOT NULL,
    digest      varchar(128)  NOT NULL,
    size_bytes  bigint,
    commit_sha  varchar(64),
    branch      varchar(128),
    promoted    smallint      NOT NULL DEFAULT 0,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_artifact PRIMARY KEY (id)
);
COMMENT ON TABLE dev_artifact IS '制品表';
COMMENT ON COLUMN dev_artifact.id IS '主键id';
COMMENT ON COLUMN dev_artifact.app_id IS '应用id';
COMMENT ON COLUMN dev_artifact.run_id IS '来源运行id';
COMMENT ON COLUMN dev_artifact.registry IS '镜像仓库地址';
COMMENT ON COLUMN dev_artifact.image IS '镜像名称';
COMMENT ON COLUMN dev_artifact.tag IS '镜像tag';
COMMENT ON COLUMN dev_artifact.digest IS '镜像digest';
COMMENT ON COLUMN dev_artifact.size_bytes IS '镜像大小(字节)';
COMMENT ON COLUMN dev_artifact.commit_sha IS '来源提交SHA';
COMMENT ON COLUMN dev_artifact.branch IS '来源分支';
COMMENT ON COLUMN dev_artifact.promoted IS '是否晋级 0=否 1=是';
COMMENT ON COLUMN dev_artifact.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_artifact.create_time IS '创建时间';
COMMENT ON COLUMN dev_artifact.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_artifact.update_time IS '更新时间';
COMMENT ON COLUMN dev_artifact.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_artifact_run ON dev_artifact (run_id) WHERE run_id IS NOT NULL AND is_deleted = 0;
CREATE INDEX idx_dev_artifact_app_created ON dev_artifact (app_id, create_time DESC);
CREATE INDEX idx_dev_artifact_app_promoted ON dev_artifact (app_id, promoted, create_time DESC);
CREATE INDEX idx_dev_artifact_digest ON dev_artifact (digest);

-- ----------------------------
-- Records of dev_artifact
-- ----------------------------

-- ----------------------------
-- Table structure for dev_audit_log
-- ----------------------------
DROP TABLE IF EXISTS dev_audit_log;
CREATE TABLE dev_audit_log (
    id            bigint       NOT NULL,
    user_id       bigint,
    user_account  varchar(64),
    action        varchar(64)  NOT NULL,
    target        varchar(64)  NOT NULL,
    target_id     varchar(64),
    before_value  jsonb,
    after_value   jsonb,
    ip            varchar(64),
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_audit_log PRIMARY KEY (id)
);
COMMENT ON TABLE dev_audit_log IS '操作审计表，只添加不修改';
COMMENT ON COLUMN dev_audit_log.id IS '主键id';
COMMENT ON COLUMN dev_audit_log.user_id IS '操作人用户id';
COMMENT ON COLUMN dev_audit_log.user_account IS '操作人账号';
COMMENT ON COLUMN dev_audit_log.action IS '动作，如 save/deleted/trigger/approve/rollback';
COMMENT ON COLUMN dev_audit_log.target IS '操作对象，如 app/pipeline/env/release';
COMMENT ON COLUMN dev_audit_log.target_id IS '操作对象id';
COMMENT ON COLUMN dev_audit_log.before_value IS '变更前数据 JSON，敏感字段已脱敏';
COMMENT ON COLUMN dev_audit_log.after_value IS '变更后数据 JSON，敏感字段已脱敏';
COMMENT ON COLUMN dev_audit_log.ip IS '操作IP';
COMMENT ON COLUMN dev_audit_log.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_audit_log.create_time IS '创建时间';
COMMENT ON COLUMN dev_audit_log.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_audit_log.update_time IS '更新时间';
COMMENT ON COLUMN dev_audit_log.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_audit_log_created ON dev_audit_log (create_time DESC);
CREATE INDEX idx_dev_audit_log_target ON dev_audit_log (target, target_id);
CREATE INDEX idx_dev_audit_log_user_created ON dev_audit_log (user_id, create_time DESC);
CREATE INDEX idx_dev_audit_log_action_created ON dev_audit_log (action, create_time DESC);

-- ----------------------------
-- Records of dev_audit_log
-- ----------------------------

-- ----------------------------
-- Table structure for dev_env_variable
-- ----------------------------
DROP TABLE IF EXISTS dev_env_variable;
CREATE TABLE dev_env_variable (
    id               bigint       NOT NULL,
    env_id           bigint       NOT NULL,
    group_code       varchar(64)  NOT NULL DEFAULT 'default',
    var_key          varchar(128) NOT NULL,
    var_value_cipher text,
    secret           smallint     NOT NULL DEFAULT 0,
    remark           varchar(255),
    create_user      bigint,
    create_time      timestamp(0),
    update_user      bigint,
    update_time      timestamp(0),
    is_deleted       smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_env_variable PRIMARY KEY (id)
);
COMMENT ON TABLE dev_env_variable IS '应用环境变量表';
COMMENT ON COLUMN dev_env_variable.id IS '主键id';
COMMENT ON COLUMN dev_env_variable.env_id IS '所属应用环境id（dev_app_env.id）';
COMMENT ON COLUMN dev_env_variable.group_code IS '变量组编码，用于变量组复用';
COMMENT ON COLUMN dev_env_variable.var_key IS '变量名';
COMMENT ON COLUMN dev_env_variable.var_value_cipher IS '变量值的 AES-GCM 密文';
COMMENT ON COLUMN dev_env_variable.secret IS '是否敏感变量 0=否 1=是';
COMMENT ON COLUMN dev_env_variable.remark IS '备注';
COMMENT ON COLUMN dev_env_variable.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_env_variable.create_time IS '创建时间';
COMMENT ON COLUMN dev_env_variable.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_env_variable.update_time IS '更新时间';
COMMENT ON COLUMN dev_env_variable.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_env_variable ON dev_env_variable (env_id, group_code, var_key) WHERE is_deleted = 0;
CREATE INDEX idx_dev_env_variable_group_code ON dev_env_variable (group_code);

-- ----------------------------
-- Records of dev_env_variable
-- ----------------------------

-- ----------------------------
-- Table structure for dev_gate_result
-- ----------------------------
DROP TABLE IF EXISTS dev_gate_result;
CREATE TABLE dev_gate_result (
    id               bigint        NOT NULL,
    scope            smallint      NOT NULL,
    run_id           bigint,
    release_id       bigint,
    stage_key        varchar(64),
    task_key         varchar(64),
    metric           smallint      NOT NULL,
    compare_operator varchar(4)    NOT NULL,
    threshold        numeric(18,4),
    actual           numeric(18,4),
    passed           smallint      NOT NULL,
    source           varchar(16)   NOT NULL,
    report_url       varchar(1000),
    detail           jsonb,
    create_user      bigint,
    create_time      timestamp(0),
    update_user      bigint,
    update_time      timestamp(0),
    is_deleted       smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_gate_result PRIMARY KEY (id)
);
COMMENT ON TABLE dev_gate_result IS '门禁结果表';
COMMENT ON COLUMN dev_gate_result.id IS '主键id';
COMMENT ON COLUMN dev_gate_result.scope IS '门禁范围 1=STAGE 构建期 2=RELEASE 发布期';
COMMENT ON COLUMN dev_gate_result.run_id IS '运行id，构建期门禁使用';
COMMENT ON COLUMN dev_gate_result.release_id IS '发布单id，发布期门禁使用';
COMMENT ON COLUMN dev_gate_result.stage_key IS '阶段标识';
COMMENT ON COLUMN dev_gate_result.task_key IS '任务标识';
COMMENT ON COLUMN dev_gate_result.metric IS '指标 1=coverage 2=branch_coverage 3=quality_rating 4=critical_vuln 5=high_vuln 6=sast_finding 7=smoke 8=error_rate 9=p95 10=success_rate';
COMMENT ON COLUMN dev_gate_result.compare_operator IS '比较符 >=、<=、==';
COMMENT ON COLUMN dev_gate_result.threshold IS '阈值';
COMMENT ON COLUMN dev_gate_result.actual IS '实际值';
COMMENT ON COLUMN dev_gate_result.passed IS '是否通过 0=否 1=是';
COMMENT ON COLUMN dev_gate_result.source IS '结果来源 JENKINS/PLATFORM/EXEMPT';
COMMENT ON COLUMN dev_gate_result.report_url IS '报告链接';
COMMENT ON COLUMN dev_gate_result.detail IS '明细 JSON';
COMMENT ON COLUMN dev_gate_result.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_gate_result.create_time IS '创建时间';
COMMENT ON COLUMN dev_gate_result.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_gate_result.update_time IS '更新时间';
COMMENT ON COLUMN dev_gate_result.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_gate_result_run_id ON dev_gate_result (run_id);
CREATE INDEX idx_dev_gate_result_release_id ON dev_gate_result (release_id);
CREATE INDEX idx_dev_gate_result_run_stage ON dev_gate_result (run_id, stage_key);
CREATE INDEX idx_dev_gate_result_scope_passed ON dev_gate_result (scope, passed);
CREATE INDEX idx_dev_gate_result_metric ON dev_gate_result (metric);

-- ----------------------------
-- Records of dev_gate_result
-- ----------------------------

-- ----------------------------
-- Table structure for dev_kb_chunk
-- ----------------------------
DROP TABLE IF EXISTS dev_kb_chunk;
CREATE TABLE dev_kb_chunk (
    id           bigint       NOT NULL,
    document_id  bigint       NOT NULL,
    chunk_index  integer      NOT NULL,
    content      text         NOT NULL,
    content_tsv  tsvector     GENERATED ALWAYS AS (to_tsvector('simple', coalesce(content, ''))) STORED,
    create_time  timestamp(0),
    is_deleted   smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_kb_chunk PRIMARY KEY (id)
);
COMMENT ON TABLE dev_kb_chunk IS '知识库切块表';
COMMENT ON COLUMN dev_kb_chunk.id IS '主键id';
COMMENT ON COLUMN dev_kb_chunk.document_id IS '文档id';
COMMENT ON COLUMN dev_kb_chunk.chunk_index IS '切块序号';
COMMENT ON COLUMN dev_kb_chunk.content IS '切块正文';
COMMENT ON COLUMN dev_kb_chunk.content_tsv IS '全文检索向量（simple 配置，连续汉字作为一个词项）';
COMMENT ON COLUMN dev_kb_chunk.create_time IS '创建时间';
COMMENT ON COLUMN dev_kb_chunk.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_kb_chunk ON dev_kb_chunk (document_id, chunk_index) WHERE is_deleted = 0;
CREATE INDEX idx_dev_kb_chunk_tsv ON dev_kb_chunk USING gin (content_tsv);

-- ----------------------------
-- Records of dev_kb_chunk
-- ----------------------------

-- ----------------------------
-- Table structure for dev_kb_document
-- ----------------------------
-- RAG 知识问答：文档、切块（PG 全文检索 + AI 生成）与切块向量（pgvector）
DROP TABLE IF EXISTS dev_kb_document;
CREATE TABLE dev_kb_document (
    id          bigint       NOT NULL,
    title       varchar(255) NOT NULL,
    category    varchar(64),
    content     text         NOT NULL,
    source      varchar(255),
    enabled     smallint     NOT NULL DEFAULT 1,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_kb_document PRIMARY KEY (id)
);
COMMENT ON TABLE dev_kb_document IS '知识库文档表';
COMMENT ON COLUMN dev_kb_document.id IS '主键id';
COMMENT ON COLUMN dev_kb_document.title IS '文档标题';
COMMENT ON COLUMN dev_kb_document.category IS '文档分类';
COMMENT ON COLUMN dev_kb_document.content IS '文档原文';
COMMENT ON COLUMN dev_kb_document.source IS '文档来源';
COMMENT ON COLUMN dev_kb_document.enabled IS '是否启用 0=否 1=是';
COMMENT ON COLUMN dev_kb_document.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_kb_document.create_time IS '创建时间';
COMMENT ON COLUMN dev_kb_document.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_kb_document.update_time IS '更新时间';
COMMENT ON COLUMN dev_kb_document.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_kb_document_category ON dev_kb_document (category, enabled);

-- ----------------------------
-- Records of dev_kb_document
-- ----------------------------

-- ----------------------------
-- Table structure for dev_kb_vector
-- ----------------------------
-- 切块向量：主键为切块 id（dev_kb_chunk.id），表结构遵循 Spring AI PgVectorStore 的约定
-- embedding 维度须与 thops-devops.yaml 的 spring.ai.vectorstore.pgvector.dimensions 一致
DROP TABLE IF EXISTS dev_kb_vector;
CREATE TABLE dev_kb_vector (
    id        text         NOT NULL,
    content   text,
    metadata  json,
    embedding vector(1024),
    CONSTRAINT pk_dev_kb_vector PRIMARY KEY (id)
);
COMMENT ON TABLE dev_kb_vector IS '知识库切块向量表';
COMMENT ON COLUMN dev_kb_vector.id IS '主键id（切块id）';
COMMENT ON COLUMN dev_kb_vector.content IS '切块正文';
COMMENT ON COLUMN dev_kb_vector.metadata IS '元数据 JSON（Spring AI 预留）';
COMMENT ON COLUMN dev_kb_vector.embedding IS '切块向量，维度与 embedding 模型一致';

CREATE INDEX idx_dev_kb_vector_embedding ON dev_kb_vector USING hnsw (embedding vector_cosine_ops);

-- ----------------------------
-- Records of dev_kb_vector
-- ----------------------------

-- ----------------------------
-- Table structure for dev_notify_channel
-- ----------------------------
DROP TABLE IF EXISTS dev_notify_channel;
CREATE TABLE dev_notify_channel (
    id             bigint       NOT NULL,
    name           varchar(64)  NOT NULL,
    type           smallint     NOT NULL,
    send_mode      smallint     NOT NULL DEFAULT 1,
    webhook_cipher text,
    secret_cipher  text,
    config_cipher  text,
    target_user    varchar(1024),
    target_mode    smallint     NOT NULL DEFAULT 1,
    app_id         bigint,
    member_roles   varchar(64),
    env_type       smallint,
    event_codes    varchar(255),
    enabled        smallint     NOT NULL DEFAULT 1,
    remark         varchar(255),
    create_user    bigint,
    create_time    timestamp(0),
    update_user    bigint,
    update_time    timestamp(0),
    is_deleted     smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_notify_channel PRIMARY KEY (id)
);
COMMENT ON TABLE dev_notify_channel IS '通知渠道表';
COMMENT ON COLUMN dev_notify_channel.id IS '主键id';
COMMENT ON COLUMN dev_notify_channel.name IS '渠道名称';
COMMENT ON COLUMN dev_notify_channel.type IS '渠道类型 1=WECOM 企业微信 2=DINGTALK 钉钉';
COMMENT ON COLUMN dev_notify_channel.send_mode IS '发送方式 1=群机器人 2=应用消息/工作通知';
COMMENT ON COLUMN dev_notify_channel.webhook_cipher IS 'webhook 地址的 AES-GCM 密文';
COMMENT ON COLUMN dev_notify_channel.secret_cipher IS '签名密钥的 AES-GCM 密文';
COMMENT ON COLUMN dev_notify_channel.config_cipher IS '应用消息/工作通知配置的 AES-GCM 密文 JSON';
COMMENT ON COLUMN dev_notify_channel.target_user IS '接收人，企微用|分隔，钉钉用逗号分隔';
COMMENT ON COLUMN dev_notify_channel.target_mode IS '接收人来源 1=手动填写 2=按应用成员角色解析';
COMMENT ON COLUMN dev_notify_channel.app_id IS '应用id，target_mode=2 时必填';
COMMENT ON COLUMN dev_notify_channel.member_roles IS '应用成员角色编码，逗号分隔 OWNER/DEV/RELEASE';
COMMENT ON COLUMN dev_notify_channel.env_type IS '环境类型 1=DEV 2=STAGING 3=PROD，空表示不限';
COMMENT ON COLUMN dev_notify_channel.event_codes IS '订阅事件编码，逗号分隔，空表示全部';
COMMENT ON COLUMN dev_notify_channel.enabled IS '是否启用 0=否 1=是';
COMMENT ON COLUMN dev_notify_channel.remark IS '备注';
COMMENT ON COLUMN dev_notify_channel.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_notify_channel.create_time IS '创建时间';
COMMENT ON COLUMN dev_notify_channel.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_notify_channel.update_time IS '更新时间';
COMMENT ON COLUMN dev_notify_channel.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_notify_channel_type_enabled ON dev_notify_channel (type, enabled);
CREATE INDEX idx_dev_notify_channel_env_type_enabled ON dev_notify_channel (env_type, enabled);

-- ----------------------------
-- Records of dev_notify_channel
-- ----------------------------

-- ----------------------------
-- Table structure for dev_notify_record
-- ----------------------------
DROP TABLE IF EXISTS dev_notify_record;
CREATE TABLE dev_notify_record (
    id           bigint       NOT NULL,
    channel_id   bigint       NOT NULL,
    channel_type smallint     NOT NULL,
    event        smallint     NOT NULL,
    payload      text,
    status       smallint     NOT NULL DEFAULT 0,
    retry        integer      NOT NULL DEFAULT 0,
    error_msg    varchar(1000),
    sent_at      timestamp(0),
    create_user  bigint,
    create_time  timestamp(0),
    update_user  bigint,
    update_time  timestamp(0),
    is_deleted   smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_notify_record PRIMARY KEY (id)
);
COMMENT ON TABLE dev_notify_record IS '通知记录表';
COMMENT ON COLUMN dev_notify_record.id IS '主键id';
COMMENT ON COLUMN dev_notify_record.channel_id IS '通知渠道id';
COMMENT ON COLUMN dev_notify_record.channel_type IS '渠道类型 1=WECOM 2=DINGTALK';
COMMENT ON COLUMN dev_notify_record.event IS '通知事件 1=运行开始 2=运行成功 3=运行失败 4=审批待处理 5=审批结果 6=发布成功 7=发布失败 8=回滚建议';
COMMENT ON COLUMN dev_notify_record.payload IS '消息体 JSON';
COMMENT ON COLUMN dev_notify_record.status IS '发送状态 0=待发送 1=成功 2=失败';
COMMENT ON COLUMN dev_notify_record.retry IS '已重试次数';
COMMENT ON COLUMN dev_notify_record.error_msg IS '失败原因';
COMMENT ON COLUMN dev_notify_record.sent_at IS '发送成功时间';
COMMENT ON COLUMN dev_notify_record.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_notify_record.create_time IS '创建时间';
COMMENT ON COLUMN dev_notify_record.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_notify_record.update_time IS '更新时间';
COMMENT ON COLUMN dev_notify_record.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_notify_record_created ON dev_notify_record (create_time DESC);
CREATE INDEX idx_dev_notify_record_channel_created ON dev_notify_record (channel_id, create_time DESC);
CREATE INDEX idx_dev_notify_record_event_status ON dev_notify_record (event, status);
CREATE INDEX idx_dev_notify_record_status_created ON dev_notify_record (status, create_time DESC);

-- ----------------------------
-- Records of dev_notify_record
-- ----------------------------

-- ----------------------------
-- Table structure for dev_outbox
-- ----------------------------
DROP TABLE IF EXISTS dev_outbox;
CREATE TABLE dev_outbox (
    id            bigint       NOT NULL,
    event_type    varchar(64)  NOT NULL,
    payload       jsonb        NOT NULL,
    sent_at       timestamp(0),
    retry         integer      NOT NULL DEFAULT 0,
    next_retry_at timestamp(0),
    error_msg     varchar(1000),
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_outbox PRIMARY KEY (id)
);
COMMENT ON TABLE dev_outbox IS '事件outbox表，保证通知至少一次投递';
COMMENT ON COLUMN dev_outbox.id IS '主键id';
COMMENT ON COLUMN dev_outbox.event_type IS '事件类型，对应 NotifyEventEnum';
COMMENT ON COLUMN dev_outbox.payload IS '事件载荷 JSON';
COMMENT ON COLUMN dev_outbox.sent_at IS '投递完成时间，非空表示已结束';
COMMENT ON COLUMN dev_outbox.retry IS '已重试次数';
COMMENT ON COLUMN dev_outbox.next_retry_at IS '下次重试时间';
COMMENT ON COLUMN dev_outbox.error_msg IS '最近失败原因';
COMMENT ON COLUMN dev_outbox.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_outbox.create_time IS '创建时间';
COMMENT ON COLUMN dev_outbox.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_outbox.update_time IS '更新时间';
COMMENT ON COLUMN dev_outbox.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_outbox_pending ON dev_outbox (sent_at, next_retry_at);
CREATE INDEX idx_dev_outbox_event_retry ON dev_outbox (event_type, retry);
CREATE INDEX idx_dev_outbox_create_time ON dev_outbox (create_time DESC);

-- ----------------------------
-- Records of dev_outbox
-- ----------------------------

-- ----------------------------
-- Table structure for dev_pipeline
-- ----------------------------
DROP TABLE IF EXISTS dev_pipeline;
CREATE TABLE dev_pipeline (
    id              bigint       NOT NULL,
    app_id          bigint       NOT NULL,
    code            varchar(64)  NOT NULL,
    name            varchar(128) NOT NULL,
    status          smallint     NOT NULL DEFAULT 1,
    current_version integer      NOT NULL DEFAULT 0,
    description     varchar(500),
    trigger_config  jsonb,
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_pipeline PRIMARY KEY (id)
);
COMMENT ON TABLE dev_pipeline IS '流水线表';
COMMENT ON COLUMN dev_pipeline.id IS '主键id';
COMMENT ON COLUMN dev_pipeline.app_id IS '所属应用id';
COMMENT ON COLUMN dev_pipeline.code IS '流水线编码，应用内唯一，用于 Jenkins job 名';
COMMENT ON COLUMN dev_pipeline.name IS '流水线名称';
COMMENT ON COLUMN dev_pipeline.status IS '状态 1=启用 0=停用';
COMMENT ON COLUMN dev_pipeline.current_version IS '当前版本号';
COMMENT ON COLUMN dev_pipeline.description IS '流水线描述';
COMMENT ON COLUMN dev_pipeline.trigger_config IS '触发规则 JSON，格式 [{eventType,branchPattern,pathFilter}]';
COMMENT ON COLUMN dev_pipeline.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_pipeline.create_time IS '创建时间';
COMMENT ON COLUMN dev_pipeline.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_pipeline.update_time IS '更新时间';
COMMENT ON COLUMN dev_pipeline.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_pipeline_code ON dev_pipeline (app_id, code) WHERE is_deleted = 0;
CREATE INDEX idx_dev_pipeline_app_status ON dev_pipeline (app_id, status);
CREATE INDEX idx_dev_pipeline_status ON dev_pipeline (status);

-- ----------------------------
-- Records of dev_pipeline
-- ----------------------------

-- ----------------------------
-- Table structure for dev_pipeline_version
-- ----------------------------
DROP TABLE IF EXISTS dev_pipeline_version;
CREATE TABLE dev_pipeline_version (
    id          bigint      NOT NULL,
    pipeline_id bigint      NOT NULL,
    version     integer     NOT NULL,
    definition  jsonb       NOT NULL,
    locked      smallint    NOT NULL DEFAULT 0,
    remark      varchar(255),
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_pipeline_version PRIMARY KEY (id)
);
COMMENT ON TABLE dev_pipeline_version IS '流水线版本快照表';
COMMENT ON COLUMN dev_pipeline_version.id IS '主键id';
COMMENT ON COLUMN dev_pipeline_version.pipeline_id IS '流水线id';
COMMENT ON COLUMN dev_pipeline_version.version IS '版本号，从 1 递增';
COMMENT ON COLUMN dev_pipeline_version.definition IS '编排 DSL JSON 快照';
COMMENT ON COLUMN dev_pipeline_version.locked IS '是否锁定 0=否 1=是，锁定版本用于生产发布';
COMMENT ON COLUMN dev_pipeline_version.remark IS '版本备注';
COMMENT ON COLUMN dev_pipeline_version.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_pipeline_version.create_time IS '创建时间';
COMMENT ON COLUMN dev_pipeline_version.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_pipeline_version.update_time IS '更新时间';
COMMENT ON COLUMN dev_pipeline_version.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_pipeline_version ON dev_pipeline_version (pipeline_id, version) WHERE is_deleted = 0;
CREATE INDEX idx_dev_pipeline_version_locked ON dev_pipeline_version (pipeline_id, locked);

-- ----------------------------
-- Records of dev_pipeline_version
-- ----------------------------

-- ----------------------------
-- Table structure for dev_plugin
-- ----------------------------
-- 二期表（M12 任务市场）：一期只建表与官方插件标记，市场界面不做
DROP TABLE IF EXISTS dev_plugin;
CREATE TABLE dev_plugin (
    id          bigint       NOT NULL,
    code        varchar(64)  NOT NULL,
    name        varchar(64)  NOT NULL,
    scope       varchar(16)  NOT NULL DEFAULT 'OFFICIAL',
    official    smallint     NOT NULL DEFAULT 1,
    status      smallint     NOT NULL DEFAULT 1,
    description varchar(500),
    category    varchar(32)  NOT NULL DEFAULT 'OTHER',
    stage_types varchar(64)  NOT NULL DEFAULT '1,2,3,4,5,6',
    rating      numeric(2,1) NOT NULL DEFAULT 5.0,
    usage_count bigint       NOT NULL DEFAULT 0,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_plugin PRIMARY KEY (id)
);
COMMENT ON TABLE dev_plugin IS '插件表（二期）';
COMMENT ON COLUMN dev_plugin.id IS '主键id';
COMMENT ON COLUMN dev_plugin.code IS '插件编码，全局唯一';
COMMENT ON COLUMN dev_plugin.name IS '插件名称';
COMMENT ON COLUMN dev_plugin.scope IS '插件范围 OFFICIAL/THIRD_PARTY';
COMMENT ON COLUMN dev_plugin.official IS '是否官方插件 0=否 1=是';
COMMENT ON COLUMN dev_plugin.status IS '状态 1=上架 0=下架';
COMMENT ON COLUMN dev_plugin.description IS '插件描述';
COMMENT ON COLUMN dev_plugin.category IS '插件分类';
COMMENT ON COLUMN dev_plugin.stage_types IS '适用阶段类型编码，逗号分隔';
COMMENT ON COLUMN dev_plugin.rating IS '市场评分，默认 5.0';
COMMENT ON COLUMN dev_plugin.usage_count IS '使用量，按流水线任务引用次数累计';
COMMENT ON COLUMN dev_plugin.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_plugin.create_time IS '创建时间';
COMMENT ON COLUMN dev_plugin.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_plugin.update_time IS '更新时间';
COMMENT ON COLUMN dev_plugin.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_plugin_code ON dev_plugin (code) WHERE is_deleted = 0;
CREATE INDEX idx_dev_plugin_official_status ON dev_plugin (official, status);
CREATE INDEX idx_dev_plugin_category_status ON dev_plugin (category, status);

-- ----------------------------
-- Records of dev_plugin
-- ----------------------------

-- ----------------------------
-- Table structure for dev_plugin_grant
-- ----------------------------
DROP TABLE IF EXISTS dev_plugin_grant;
CREATE TABLE dev_plugin_grant (
    id          bigint      NOT NULL,
    plugin_id   bigint      NOT NULL,
    project_id  bigint      NOT NULL,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_plugin_grant PRIMARY KEY (id)
);
COMMENT ON TABLE dev_plugin_grant IS '插件授权表（二期）';
COMMENT ON COLUMN dev_plugin_grant.id IS '主键id';
COMMENT ON COLUMN dev_plugin_grant.plugin_id IS '插件id';
COMMENT ON COLUMN dev_plugin_grant.project_id IS '项目id';
COMMENT ON COLUMN dev_plugin_grant.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_plugin_grant.create_time IS '创建时间';
COMMENT ON COLUMN dev_plugin_grant.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_plugin_grant.update_time IS '更新时间';
COMMENT ON COLUMN dev_plugin_grant.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_plugin_grant ON dev_plugin_grant (plugin_id, project_id) WHERE is_deleted = 0;
CREATE INDEX idx_dev_plugin_grant_project_id ON dev_plugin_grant (project_id);

-- ----------------------------
-- Records of dev_plugin_grant
-- ----------------------------

-- ----------------------------
-- Table structure for dev_plugin_version
-- ----------------------------
DROP TABLE IF EXISTS dev_plugin_version;
CREATE TABLE dev_plugin_version (
    id           bigint       NOT NULL,
    plugin_id    bigint       NOT NULL,
    version      varchar(32)  NOT NULL,
    param_schema jsonb,
    image        varchar(255),
    remark       varchar(255),
    create_user  bigint,
    create_time  timestamp(0),
    update_user  bigint,
    update_time  timestamp(0),
    is_deleted   smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_plugin_version PRIMARY KEY (id)
);
COMMENT ON TABLE dev_plugin_version IS '插件版本表（二期）';
COMMENT ON COLUMN dev_plugin_version.id IS '主键id';
COMMENT ON COLUMN dev_plugin_version.plugin_id IS '插件id';
COMMENT ON COLUMN dev_plugin_version.version IS '插件版本号，版本不可变';
COMMENT ON COLUMN dev_plugin_version.param_schema IS '参数 JSON Schema';
COMMENT ON COLUMN dev_plugin_version.image IS '插件镜像地址';
COMMENT ON COLUMN dev_plugin_version.remark IS '版本说明';
COMMENT ON COLUMN dev_plugin_version.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_plugin_version.create_time IS '创建时间';
COMMENT ON COLUMN dev_plugin_version.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_plugin_version.update_time IS '更新时间';
COMMENT ON COLUMN dev_plugin_version.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_plugin_version ON dev_plugin_version (plugin_id, version) WHERE is_deleted = 0;

-- ----------------------------
-- Records of dev_plugin_version
-- ----------------------------

-- ----------------------------
-- Table structure for dev_precheck_review
-- ----------------------------
DROP TABLE IF EXISTS dev_precheck_review;
CREATE TABLE dev_precheck_review (
    id            bigint        NOT NULL,
    run_id        bigint        NOT NULL,
    stage_key     varchar(64)   NOT NULL,
    source        smallint      NOT NULL DEFAULT 1,
    status        smallint      NOT NULL DEFAULT 1,
    severity      varchar(16),
    summary       varchar(2000),
    findings      jsonb,
    raw_response  text,
    error_msg     varchar(2000),
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_precheck_review PRIMARY KEY (id)
);
COMMENT ON TABLE dev_precheck_review IS 'AI预检审查表';
COMMENT ON COLUMN dev_precheck_review.id IS '主键id';
COMMENT ON COLUMN dev_precheck_review.run_id IS '运行id';
COMMENT ON COLUMN dev_precheck_review.stage_key IS '预检阶段标识';
COMMENT ON COLUMN dev_precheck_review.source IS '审查来源 1=AI 2=内置兜底';
COMMENT ON COLUMN dev_precheck_review.status IS '审查状态 1=通过 2=不通过 3=异常';
COMMENT ON COLUMN dev_precheck_review.severity IS '风险等级 LOW/MEDIUM/HIGH';
COMMENT ON COLUMN dev_precheck_review.summary IS '审查结论';
COMMENT ON COLUMN dev_precheck_review.findings IS '审查发现 JSON 数组';
COMMENT ON COLUMN dev_precheck_review.raw_response IS '模型原始响应';
COMMENT ON COLUMN dev_precheck_review.error_msg IS '异常信息';
COMMENT ON COLUMN dev_precheck_review.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_precheck_review.create_time IS '创建时间';
COMMENT ON COLUMN dev_precheck_review.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_precheck_review.update_time IS '更新时间';
COMMENT ON COLUMN dev_precheck_review.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_precheck_review_run_stage ON dev_precheck_review (run_id, stage_key) WHERE is_deleted = 0;
CREATE INDEX idx_dev_precheck_review_status ON dev_precheck_review (status, create_time DESC);

-- ----------------------------
-- Records of dev_precheck_review
-- ----------------------------

-- ----------------------------
-- Table structure for dev_project
-- ----------------------------
DROP TABLE IF EXISTS dev_project;
CREATE TABLE dev_project (
    id              bigint       NOT NULL,
    code            varchar(32)  NOT NULL,
    name            varchar(64)  NOT NULL,
    description     varchar(255),
    max_concurrency smallint     NOT NULL DEFAULT 5,
    max_artifact_mb integer      NOT NULL DEFAULT 1024,
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_project PRIMARY KEY (id)
);
COMMENT ON TABLE dev_project IS '项目表';
COMMENT ON COLUMN dev_project.id IS '主键id';
COMMENT ON COLUMN dev_project.code IS '项目编码，全局唯一';
COMMENT ON COLUMN dev_project.name IS '项目名称';
COMMENT ON COLUMN dev_project.description IS '项目描述';
COMMENT ON COLUMN dev_project.max_concurrency IS '项目并发运行配额';
COMMENT ON COLUMN dev_project.max_artifact_mb IS '制品大小上限(MB)';
COMMENT ON COLUMN dev_project.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_project.create_time IS '创建时间';
COMMENT ON COLUMN dev_project.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_project.update_time IS '更新时间';
COMMENT ON COLUMN dev_project.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_project_code ON dev_project (code) WHERE is_deleted = 0;
CREATE INDEX idx_dev_project_create_time ON dev_project (create_time DESC);

-- ----------------------------
-- Records of dev_project
-- ----------------------------
-- 初始化默认项目（可按需调整）
INSERT INTO dev_project (id, code, name, description, max_concurrency, max_artifact_mb)
VALUES (1, 'default', '默认项目', '平台默认项目', 5, 1024)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------
-- Table structure for dev_release
-- ----------------------------
DROP TABLE IF EXISTS dev_release;
CREATE TABLE dev_release (
    id              bigint        NOT NULL,
    app_id          bigint        NOT NULL,
    env_id          bigint        NOT NULL,
    artifact_id     bigint        NOT NULL,
    type            smallint      NOT NULL DEFAULT 1,
    status          smallint      NOT NULL DEFAULT 1,
    strategy        smallint      NOT NULL DEFAULT 1,
    change_desc     varchar(1000),
    operator_id     bigint,
    deploy_type     smallint      NOT NULL,
    smoke_url       varchar(512),
    smoke_expect_status smallint,
    rollback_from   bigint,
    started_at      timestamp(0),
    finished_at     timestamp(0),
    duration_seconds integer,
    error_msg       varchar(2000),
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_release PRIMARY KEY (id)
);
COMMENT ON TABLE dev_release IS '发布单表';
COMMENT ON COLUMN dev_release.id IS '主键id';
COMMENT ON COLUMN dev_release.app_id IS '应用id';
COMMENT ON COLUMN dev_release.env_id IS '应用环境id（dev_app_env.id）';
COMMENT ON COLUMN dev_release.artifact_id IS '制品id';
COMMENT ON COLUMN dev_release.type IS '发布类型 1=RELEASE 2=ROLLBACK';
COMMENT ON COLUMN dev_release.status IS '发布状态 0=草稿 1=待审批 2=审批通过 3=部署中 4=已部署 5=失败 6=已回滚 7=已拒绝 8=已过期 9=已取消';
COMMENT ON COLUMN dev_release.strategy IS '发布策略 1=ROLLING 2=RESTART';
COMMENT ON COLUMN dev_release.change_desc IS '变更说明';
COMMENT ON COLUMN dev_release.operator_id IS '发起人用户id';
COMMENT ON COLUMN dev_release.deploy_type IS '部署方式快照 1=SSH 2=Docker 3=K8s';
COMMENT ON COLUMN dev_release.smoke_url IS '冒烟测试地址快照，空表示不冒烟';
COMMENT ON COLUMN dev_release.smoke_expect_status IS '冒烟期望的 HTTP 状态码快照';
COMMENT ON COLUMN dev_release.rollback_from IS '回滚来源发布单id';
COMMENT ON COLUMN dev_release.started_at IS '开始时间';
COMMENT ON COLUMN dev_release.finished_at IS '结束时间';
COMMENT ON COLUMN dev_release.duration_seconds IS '耗时(秒)';
COMMENT ON COLUMN dev_release.error_msg IS '失败原因';
COMMENT ON COLUMN dev_release.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_release.create_time IS '创建时间';
COMMENT ON COLUMN dev_release.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_release.update_time IS '更新时间';
COMMENT ON COLUMN dev_release.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_release_app_env_status ON dev_release (app_id, env_id, status);
CREATE INDEX idx_dev_release_artifact_id ON dev_release (artifact_id);
CREATE INDEX idx_dev_release_status_created ON dev_release (status, create_time DESC);
CREATE INDEX idx_dev_release_rollback_from ON dev_release (rollback_from);
CREATE INDEX idx_dev_release_app_created ON dev_release (app_id, create_time DESC);

-- ----------------------------
-- Records of dev_release
-- ----------------------------

-- ----------------------------
-- Table structure for dev_release_deploy
-- ----------------------------
DROP TABLE IF EXISTS dev_release_deploy;
CREATE TABLE dev_release_deploy (
    id                bigint        NOT NULL,
    release_id        bigint        NOT NULL,
    deploy_id         bigint,
    deploy_name       varchar(64)   NOT NULL,
    host              varchar(255),
    port              integer,
    username          varchar(64),
    credential_cipher text,
    deploy_params     jsonb,
    script_mode       smallint      NOT NULL DEFAULT 3,
    script_path       varchar(512),
    script_cipher     text,
    script_shell      varchar(16)   NOT NULL DEFAULT 'bash',
    continue_on_error smallint      NOT NULL DEFAULT 0,
    status            smallint      NOT NULL DEFAULT 0,
    exit_code         integer,
    log_segment       text,
    target_state      jsonb,
    error_msg         varchar(2000),
    started_at        timestamp(0),
    finished_at       timestamp(0),
    duration_seconds  integer,
    create_user       bigint,
    create_time       timestamp(0),
    update_user       bigint,
    update_time       timestamp(0),
    is_deleted        smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_release_deploy PRIMARY KEY (id)
);
COMMENT ON TABLE dev_release_deploy IS '发布部署明细表：发布时每条部署的快照与执行结果';
COMMENT ON COLUMN dev_release_deploy.id IS '主键id';
COMMENT ON COLUMN dev_release_deploy.release_id IS '发布单id';
COMMENT ON COLUMN dev_release_deploy.deploy_id IS '部署配置id（dev_app_deploy.id），配置已删除时为空';
COMMENT ON COLUMN dev_release_deploy.deploy_name IS '部署名称快照';
COMMENT ON COLUMN dev_release_deploy.host IS '主机地址快照';
COMMENT ON COLUMN dev_release_deploy.port IS '端口快照';
COMMENT ON COLUMN dev_release_deploy.username IS '用户名快照';
COMMENT ON COLUMN dev_release_deploy.credential_cipher IS '凭据的 AES-GCM 密文快照';
COMMENT ON COLUMN dev_release_deploy.deploy_params IS '部署参数快照 JSON';
COMMENT ON COLUMN dev_release_deploy.script_mode IS '脚本来源快照 1=远程路径 2=手动脚本 3=流水线任务脚本';
COMMENT ON COLUMN dev_release_deploy.script_path IS '远程脚本路径快照';
COMMENT ON COLUMN dev_release_deploy.script_cipher IS '手动脚本内容密文快照';
COMMENT ON COLUMN dev_release_deploy.script_shell IS '脚本解释器快照';
COMMENT ON COLUMN dev_release_deploy.continue_on_error IS '失败后是否继续下一条部署 0=否 1=是';
COMMENT ON COLUMN dev_release_deploy.status IS '执行状态 0=未开始 1=运行中 2=成功 3=失败 4=已跳过 5=已取消';
COMMENT ON COLUMN dev_release_deploy.exit_code IS '退出码';
COMMENT ON COLUMN dev_release_deploy.log_segment IS '日志分段，单段不超过 200KB';
COMMENT ON COLUMN dev_release_deploy.target_state IS '目标状态快照 JSON';
COMMENT ON COLUMN dev_release_deploy.error_msg IS '失败原因';
COMMENT ON COLUMN dev_release_deploy.started_at IS '开始时间';
COMMENT ON COLUMN dev_release_deploy.finished_at IS '结束时间';
COMMENT ON COLUMN dev_release_deploy.duration_seconds IS '耗时(秒)';
COMMENT ON COLUMN dev_release_deploy.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_release_deploy.create_time IS '创建时间';
COMMENT ON COLUMN dev_release_deploy.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_release_deploy.update_time IS '更新时间';
COMMENT ON COLUMN dev_release_deploy.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_release_deploy_release_id ON dev_release_deploy (release_id);

-- ----------------------------
-- Records of dev_release_deploy
-- ----------------------------

-- ----------------------------
-- Table structure for dev_release_stage
-- ----------------------------
DROP TABLE IF EXISTS dev_release_stage;
CREATE TABLE dev_release_stage (
    id              bigint        NOT NULL,
    release_id      bigint        NOT NULL,
    stage_key       varchar(64)   NOT NULL,
    stage_name      varchar(128)  NOT NULL,
    status          smallint      NOT NULL DEFAULT 0,
    order_num       integer       NOT NULL DEFAULT 0,
    log_segment     text,
    started_at      timestamp(0),
    finished_at     timestamp(0),
    duration_seconds integer,
    exit_code       integer,
    target_state    jsonb,
    error_msg       varchar(2000),
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_release_stage PRIMARY KEY (id)
);
COMMENT ON TABLE dev_release_stage IS '发布阶段表';
COMMENT ON COLUMN dev_release_stage.id IS '主键id';
COMMENT ON COLUMN dev_release_stage.release_id IS '发布单id';
COMMENT ON COLUMN dev_release_stage.stage_key IS '阶段标识';
COMMENT ON COLUMN dev_release_stage.stage_name IS '阶段名称';
COMMENT ON COLUMN dev_release_stage.status IS '阶段状态 0=未开始 1=运行中 2=成功 3=失败 4=已跳过 5=已取消';
COMMENT ON COLUMN dev_release_stage.order_num IS '阶段顺序号';
COMMENT ON COLUMN dev_release_stage.log_segment IS '阶段日志';
COMMENT ON COLUMN dev_release_stage.started_at IS '开始时间';
COMMENT ON COLUMN dev_release_stage.finished_at IS '结束时间';
COMMENT ON COLUMN dev_release_stage.duration_seconds IS '耗时(秒)';
COMMENT ON COLUMN dev_release_stage.exit_code IS '执行退出码，成功为0';
COMMENT ON COLUMN dev_release_stage.target_state IS '目标状态快照 JSON，如镜像、环境与部署目标';
COMMENT ON COLUMN dev_release_stage.error_msg IS '失败原因';
COMMENT ON COLUMN dev_release_stage.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_release_stage.create_time IS '创建时间';
COMMENT ON COLUMN dev_release_stage.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_release_stage.update_time IS '更新时间';
COMMENT ON COLUMN dev_release_stage.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_release_stage ON dev_release_stage (release_id, stage_key) WHERE is_deleted = 0;
CREATE INDEX idx_dev_release_stage_release_order ON dev_release_stage (release_id, order_num);
CREATE INDEX idx_dev_release_stage_status ON dev_release_stage (status);

-- ----------------------------
-- Records of dev_release_stage
-- ----------------------------

-- ----------------------------
-- Table structure for dev_repo
-- ----------------------------
DROP TABLE IF EXISTS dev_repo;
CREATE TABLE dev_repo (
    id             bigint        NOT NULL,
    name           varchar(64)   NOT NULL,
    type           smallint      NOT NULL,
    url            varchar(500)  NOT NULL,
    token_cipher   text,
    default_branch varchar(128),
    remark         varchar(255),
    create_user    bigint,
    create_time    timestamp(0),
    update_user    bigint,
    update_time    timestamp(0),
    is_deleted     smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_repo PRIMARY KEY (id)
);
COMMENT ON TABLE dev_repo IS '代码源接入表';
COMMENT ON COLUMN dev_repo.id IS '主键id';
COMMENT ON COLUMN dev_repo.name IS '代码源名称';
COMMENT ON COLUMN dev_repo.type IS '代码源类型 1=GITHUB 2=GITEE 3=GITLAB';
COMMENT ON COLUMN dev_repo.url IS '仓库地址，如 https://github.com/owner/repo.git';
COMMENT ON COLUMN dev_repo.token_cipher IS 'AccessToken 的 AES-GCM 密文';
COMMENT ON COLUMN dev_repo.default_branch IS '默认分支';
COMMENT ON COLUMN dev_repo.remark IS '备注';
COMMENT ON COLUMN dev_repo.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_repo.create_time IS '创建时间';
COMMENT ON COLUMN dev_repo.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_repo.update_time IS '更新时间';
COMMENT ON COLUMN dev_repo.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_repo_type ON dev_repo (type);
CREATE INDEX idx_dev_repo_create_time ON dev_repo (create_time DESC);

-- ----------------------------
-- Records of dev_repo
-- ----------------------------

-- ----------------------------
-- Table structure for dev_run
-- ----------------------------
DROP TABLE IF EXISTS dev_run;
CREATE TABLE dev_run (
    id              bigint        NOT NULL,
    app_id          bigint        NOT NULL,
    pipeline_id     bigint        NOT NULL,
    version         integer       NOT NULL,
    trigger_type    smallint      NOT NULL,
    trigger_user    bigint,
    trigger_account varchar(64),
    commit_sha      varchar(64),
    base_sha        varchar(64),
    commit_message  varchar(1000),
    branch          varchar(128),
    env_id          bigint,
    status          smallint      NOT NULL DEFAULT 0,
    definition      jsonb,
    variables       jsonb,
    build_no        integer,
    queued_at       timestamp(0),
    started_at      timestamp(0),
    finished_at     timestamp(0),
    duration_seconds integer,
    error_msg       varchar(2000),
    delivery_id     varchar(128),
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_run PRIMARY KEY (id)
);
COMMENT ON TABLE dev_run IS '流水线运行表';
COMMENT ON COLUMN dev_run.id IS '主键id';
COMMENT ON COLUMN dev_run.app_id IS '应用id';
COMMENT ON COLUMN dev_run.pipeline_id IS '流水线id';
COMMENT ON COLUMN dev_run.version IS '运行时使用的流水线版本号';
COMMENT ON COLUMN dev_run.trigger_type IS '触发方式 1=PUSH 2=MR 3=MANUAL 4=TAG';
COMMENT ON COLUMN dev_run.trigger_user IS '触发人用户id，自动触发为空';
COMMENT ON COLUMN dev_run.trigger_account IS '触发人账号或代码提交人';
COMMENT ON COLUMN dev_run.commit_sha IS '提交SHA';
COMMENT ON COLUMN dev_run.base_sha IS '对比基线 commit SHA，用于预检代码 diff';
COMMENT ON COLUMN dev_run.commit_message IS '提交信息';
COMMENT ON COLUMN dev_run.branch IS '分支或 Tag 名';
COMMENT ON COLUMN dev_run.env_id IS '应用环境id（dev_app_env.id），手动触发时选择，可空';
COMMENT ON COLUMN dev_run.status IS '运行状态 0=排队 1=运行中 2=成功 3=失败 4=已取消 5=等待审批';
COMMENT ON COLUMN dev_run.definition IS '运行时流水线 DSL 快照';
COMMENT ON COLUMN dev_run.variables IS '运行级变量 JSON，优先级高于环境级与流水线级';
COMMENT ON COLUMN dev_run.build_no IS 'Jenkins 构建号，用于日志与轮询兜底';
COMMENT ON COLUMN dev_run.queued_at IS '进入排队时间';
COMMENT ON COLUMN dev_run.started_at IS '开始执行时间';
COMMENT ON COLUMN dev_run.finished_at IS '结束时间';
COMMENT ON COLUMN dev_run.duration_seconds IS '总耗时(秒)';
COMMENT ON COLUMN dev_run.error_msg IS '失败原因';
COMMENT ON COLUMN dev_run.delivery_id IS 'Webhook 投递id，用于追溯';
COMMENT ON COLUMN dev_run.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_run.create_time IS '创建时间';
COMMENT ON COLUMN dev_run.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_run.update_time IS '更新时间';
COMMENT ON COLUMN dev_run.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_run_pipeline_created ON dev_run (pipeline_id, create_time DESC);
CREATE INDEX idx_dev_run_app_created ON dev_run (app_id, create_time DESC);
CREATE INDEX idx_dev_run_status ON dev_run (status);
CREATE INDEX idx_dev_run_app_status ON dev_run (app_id, status);
CREATE INDEX idx_dev_run_branch ON dev_run (branch);
CREATE INDEX idx_dev_run_commit_sha ON dev_run (commit_sha);
CREATE INDEX idx_dev_run_status_queued ON dev_run (status, queued_at);
CREATE INDEX idx_dev_run_create_time ON dev_run (create_time DESC);
-- 同一 commit 同一流水线的自动触发只允许一次；手动触发可重跑
CREATE UNIQUE INDEX uk_dev_run_commit_auto ON dev_run (pipeline_id, commit_sha, trigger_type) WHERE trigger_type IN (1, 2, 4) AND is_deleted = 0;

-- ----------------------------
-- Records of dev_run
-- ----------------------------

-- ----------------------------
-- Table structure for dev_run_stage
-- ----------------------------
DROP TABLE IF EXISTS dev_run_stage;
CREATE TABLE dev_run_stage (
    id              bigint        NOT NULL,
    run_id          bigint        NOT NULL,
    stage_key       varchar(64)   NOT NULL,
    stage_name      varchar(128)  NOT NULL,
    stage_type      smallint      NOT NULL,
    executor        smallint      NOT NULL,
    status          smallint      NOT NULL DEFAULT 0,
    build_no        integer,
    order_num       integer       NOT NULL DEFAULT 0,
    started_at      timestamp(0),
    finished_at     timestamp(0),
    duration_seconds integer,
    error_msg       varchar(2000),
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint      NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_run_stage PRIMARY KEY (id)
);
COMMENT ON TABLE dev_run_stage IS '运行阶段表';
COMMENT ON COLUMN dev_run_stage.id IS '主键id';
COMMENT ON COLUMN dev_run_stage.run_id IS '运行id';
COMMENT ON COLUMN dev_run_stage.stage_key IS '阶段标识，对应 DSL 中 stage.key';
COMMENT ON COLUMN dev_run_stage.stage_name IS '阶段名称';
COMMENT ON COLUMN dev_run_stage.stage_type IS '阶段类型 1=预检 2=构建 3=单元测试 4=静态扫描 5=质量门禁 6=制品入库 7=部署非生产 8=集成测试 9=准入 10=生产发布';
COMMENT ON COLUMN dev_run_stage.executor IS '执行体 1=JENKINS 2=PLATFORM';
COMMENT ON COLUMN dev_run_stage.status IS '阶段状态 0=未开始 1=运行中 2=成功 3=失败 4=已跳过 5=已取消';
COMMENT ON COLUMN dev_run_stage.build_no IS 'Jenkins 构建号';
COMMENT ON COLUMN dev_run_stage.order_num IS '阶段顺序号';
COMMENT ON COLUMN dev_run_stage.started_at IS '开始时间';
COMMENT ON COLUMN dev_run_stage.finished_at IS '结束时间';
COMMENT ON COLUMN dev_run_stage.duration_seconds IS '耗时(秒)';
COMMENT ON COLUMN dev_run_stage.error_msg IS '失败原因';
COMMENT ON COLUMN dev_run_stage.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_run_stage.create_time IS '创建时间';
COMMENT ON COLUMN dev_run_stage.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_run_stage.update_time IS '更新时间';
COMMENT ON COLUMN dev_run_stage.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_run_stage ON dev_run_stage (run_id, stage_key, build_no);
CREATE INDEX idx_dev_run_stage_run_order ON dev_run_stage (run_id, order_num);
CREATE INDEX idx_dev_run_stage_status_started ON dev_run_stage (status, started_at);

-- ----------------------------
-- Records of dev_run_stage
-- ----------------------------

-- ----------------------------
-- Table structure for dev_run_task
-- ----------------------------
DROP TABLE IF EXISTS dev_run_task;
CREATE TABLE dev_run_task (
    id              bigint       NOT NULL,
    run_id          bigint       NOT NULL,
    stage_id        bigint       NOT NULL,
    task_key        varchar(64)  NOT NULL,
    plugin          varchar(64)  NOT NULL,
    deploy_id       bigint,
    deploy_name     varchar(64),
    params          jsonb,
    status          smallint     NOT NULL DEFAULT 0,
    exit_code       integer,
    log_segment     text,
    started_at      timestamp(0),
    finished_at     timestamp(0),
    duration_seconds integer,
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_run_task PRIMARY KEY (id)
);
COMMENT ON TABLE dev_run_task IS '运行任务表';
COMMENT ON COLUMN dev_run_task.id IS '主键id';
COMMENT ON COLUMN dev_run_task.run_id IS '运行id';
COMMENT ON COLUMN dev_run_task.stage_id IS '阶段id';
COMMENT ON COLUMN dev_run_task.task_key IS '任务标识，对应 DSL 中 task.key';
COMMENT ON COLUMN dev_run_task.plugin IS '插件编码';
COMMENT ON COLUMN dev_run_task.deploy_id IS '部署配置id（dev_app_deploy.id），部署任务按部署展开';
COMMENT ON COLUMN dev_run_task.deploy_name IS '部署名称快照，展示用';
COMMENT ON COLUMN dev_run_task.params IS '任务参数 JSON';
COMMENT ON COLUMN dev_run_task.status IS '任务状态 0=未开始 1=运行中 2=成功 3=失败 4=已跳过 5=已取消';
COMMENT ON COLUMN dev_run_task.exit_code IS '退出码';
COMMENT ON COLUMN dev_run_task.log_segment IS '日志分段，单段不超过 200KB';
COMMENT ON COLUMN dev_run_task.started_at IS '开始时间';
COMMENT ON COLUMN dev_run_task.finished_at IS '结束时间';
COMMENT ON COLUMN dev_run_task.duration_seconds IS '耗时(秒)';
COMMENT ON COLUMN dev_run_task.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_run_task.create_time IS '创建时间';
COMMENT ON COLUMN dev_run_task.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_run_task.update_time IS '更新时间';
COMMENT ON COLUMN dev_run_task.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_run_task_stage_id ON dev_run_task (stage_id);
CREATE INDEX idx_dev_run_task_run_id ON dev_run_task (run_id);
CREATE INDEX idx_dev_run_task_status ON dev_run_task (status);

-- ----------------------------
-- Records of dev_run_task
-- ----------------------------

-- ----------------------------
-- Table structure for dev_stat_daily
-- ----------------------------
DROP TABLE IF EXISTS dev_stat_daily;
CREATE TABLE dev_stat_daily (
    id                        bigint       NOT NULL,
    stat_date                 date         NOT NULL,
    app_id                    bigint       NOT NULL,
    total_count               integer      NOT NULL DEFAULT 0,
    success_count             integer      NOT NULL DEFAULT 0,
    avg_duration_seconds      integer      NOT NULL DEFAULT 0,
    p95_duration_seconds      integer      NOT NULL DEFAULT 0,
    release_total_count       integer      NOT NULL DEFAULT 0,
    release_fail_count        integer      NOT NULL DEFAULT 0,
    rollback_count            integer      NOT NULL DEFAULT 0,
    avg_release_duration_seconds integer  NOT NULL DEFAULT 0,
    create_user               bigint,
    create_time               timestamp(0),
    update_user               bigint,
    update_time               timestamp(0),
    is_deleted                smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_stat_daily PRIMARY KEY (id)
);
COMMENT ON TABLE dev_stat_daily IS '每日统计预聚合表';
COMMENT ON COLUMN dev_stat_daily.id IS '主键id';
COMMENT ON COLUMN dev_stat_daily.stat_date IS '统计日期';
COMMENT ON COLUMN dev_stat_daily.app_id IS '应用id';
COMMENT ON COLUMN dev_stat_daily.total_count IS '构建总数';
COMMENT ON COLUMN dev_stat_daily.success_count IS '构建成功数';
COMMENT ON COLUMN dev_stat_daily.avg_duration_seconds IS '构建平均耗时(秒)';
COMMENT ON COLUMN dev_stat_daily.p95_duration_seconds IS '构建P95耗时(秒)';
COMMENT ON COLUMN dev_stat_daily.release_total_count IS '发布总数';
COMMENT ON COLUMN dev_stat_daily.release_fail_count IS '发布失败数';
COMMENT ON COLUMN dev_stat_daily.rollback_count IS '回滚次数';
COMMENT ON COLUMN dev_stat_daily.avg_release_duration_seconds IS '发布平均耗时(秒)';
COMMENT ON COLUMN dev_stat_daily.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_stat_daily.create_time IS '创建时间';
COMMENT ON COLUMN dev_stat_daily.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_stat_daily.update_time IS '更新时间';
COMMENT ON COLUMN dev_stat_daily.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_stat_daily ON dev_stat_daily (stat_date, app_id) WHERE is_deleted = 0;
CREATE INDEX idx_dev_stat_daily_app_date ON dev_stat_daily (app_id, stat_date);

-- ----------------------------
-- Records of dev_stat_daily
-- ----------------------------

-- ----------------------------
-- Table structure for dev_test_case
-- ----------------------------
-- 规划项：测试管理（用例 + 执行记录）
DROP TABLE IF EXISTS dev_test_case;
CREATE TABLE dev_test_case (
    id            bigint       NOT NULL,
    app_id        bigint       NOT NULL,
    code          varchar(64)  NOT NULL,
    name          varchar(128) NOT NULL,
    type          smallint     NOT NULL DEFAULT 1,
    priority      smallint     NOT NULL DEFAULT 2,
    pre_condition text,
    steps         text,
    expected      text,
    status        smallint     NOT NULL DEFAULT 1,
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_test_case PRIMARY KEY (id)
);
COMMENT ON TABLE dev_test_case IS '测试用例表';
COMMENT ON COLUMN dev_test_case.id IS '主键id';
COMMENT ON COLUMN dev_test_case.app_id IS '应用id';
COMMENT ON COLUMN dev_test_case.code IS '用例编码，应用内唯一';
COMMENT ON COLUMN dev_test_case.name IS '用例名称';
COMMENT ON COLUMN dev_test_case.type IS '用例类型 1=功能 2=接口 3=性能';
COMMENT ON COLUMN dev_test_case.priority IS '优先级 1=高 2=中 3=低';
COMMENT ON COLUMN dev_test_case.pre_condition IS '前置条件';
COMMENT ON COLUMN dev_test_case.steps IS '测试步骤';
COMMENT ON COLUMN dev_test_case.expected IS '预期结果';
COMMENT ON COLUMN dev_test_case.status IS '状态 1=启用 0=停用';
COMMENT ON COLUMN dev_test_case.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_test_case.create_time IS '创建时间';
COMMENT ON COLUMN dev_test_case.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_test_case.update_time IS '更新时间';
COMMENT ON COLUMN dev_test_case.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_dev_test_case ON dev_test_case (app_id, code) WHERE is_deleted = 0;
CREATE INDEX idx_dev_test_case_app_status ON dev_test_case (app_id, status);

-- ----------------------------
-- Records of dev_test_case
-- ----------------------------

-- ----------------------------
-- Table structure for dev_test_execution
-- ----------------------------
DROP TABLE IF EXISTS dev_test_execution;
CREATE TABLE dev_test_execution (
    id           bigint       NOT NULL,
    case_id      bigint       NOT NULL,
    run_id       bigint,
    result       smallint     NOT NULL,
    actual       text,
    executor     bigint,
    executed_at  timestamp(0) NOT NULL,
    duration     integer,
    create_user  bigint,
    create_time  timestamp(0),
    update_user  bigint,
    update_time  timestamp(0),
    is_deleted   smallint     NOT NULL DEFAULT 0,
    CONSTRAINT pk_dev_test_execution PRIMARY KEY (id)
);
COMMENT ON TABLE dev_test_execution IS '测试执行记录表';
COMMENT ON COLUMN dev_test_execution.id IS '主键id';
COMMENT ON COLUMN dev_test_execution.case_id IS '用例id';
COMMENT ON COLUMN dev_test_execution.run_id IS '关联运行id，可空';
COMMENT ON COLUMN dev_test_execution.result IS '执行结果 1=通过 2=失败 3=阻塞';
COMMENT ON COLUMN dev_test_execution.actual IS '实际结果说明';
COMMENT ON COLUMN dev_test_execution.executor IS '执行人用户id，可空表示系统';
COMMENT ON COLUMN dev_test_execution.executed_at IS '执行时间';
COMMENT ON COLUMN dev_test_execution.duration IS '执行耗时秒';
COMMENT ON COLUMN dev_test_execution.create_user IS '创建人用户id';
COMMENT ON COLUMN dev_test_execution.create_time IS '创建时间';
COMMENT ON COLUMN dev_test_execution.update_user IS '更新人用户id';
COMMENT ON COLUMN dev_test_execution.update_time IS '更新时间';
COMMENT ON COLUMN dev_test_execution.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_dev_test_execution_case_time ON dev_test_execution (case_id, executed_at);
CREATE INDEX idx_dev_test_execution_run ON dev_test_execution (run_id);

-- ----------------------------
-- Records of dev_test_execution
-- ----------------------------

-- ----------------------------
-- Table structure for sys_config
-- ----------------------------
DROP TABLE IF EXISTS sys_config;
CREATE TABLE sys_config (
    id          bigint       NOT NULL,
    tenant_id   varchar(12)  NOT NULL DEFAULT '000000',
    name        varchar(100) NOT NULL,
    code        varchar(100) NOT NULL,
    value       varchar(500),
    is_internal smallint     DEFAULT 0,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     DEFAULT 0,
    CONSTRAINT pk_sys_config PRIMARY KEY (id)
);
COMMENT ON TABLE sys_config IS '系统配置表';
COMMENT ON COLUMN sys_config.id IS '主键id';
COMMENT ON COLUMN sys_config.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_config.name IS '配置名称';
COMMENT ON COLUMN sys_config.code IS '配置键名';
COMMENT ON COLUMN sys_config.value IS '配置键值';
COMMENT ON COLUMN sys_config.is_internal IS '是否系统内置 0=否 1=是';
COMMENT ON COLUMN sys_config.create_user IS '创建人';
COMMENT ON COLUMN sys_config.create_time IS '创建时间';
COMMENT ON COLUMN sys_config.update_user IS '更新人';
COMMENT ON COLUMN sys_config.update_time IS '更新时间';
COMMENT ON COLUMN sys_config.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_config_code ON sys_config (code);
CREATE INDEX idx_sys_config_tenant_id ON sys_config (tenant_id);

-- ----------------------------
-- Records of sys_config
-- ----------------------------

-- ----------------------------
-- Table structure for sys_dept
-- ----------------------------
DROP TABLE IF EXISTS sys_dept;
CREATE TABLE sys_dept (
    id          bigint      NOT NULL,
    tenant_id   varchar(12) NOT NULL DEFAULT '000000',
    parent_id   bigint      DEFAULT 0,
    ancestors   varchar(255),
    code        varchar(20) NOT NULL,
    name        varchar(50) NOT NULL,
    status      smallint    DEFAULT 1,
    sort        integer     DEFAULT 1,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_dept PRIMARY KEY (id)
);
COMMENT ON TABLE sys_dept IS '部门表';
COMMENT ON COLUMN sys_dept.id IS '主键id';
COMMENT ON COLUMN sys_dept.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_dept.parent_id IS '父部门id';
COMMENT ON COLUMN sys_dept.ancestors IS '祖级列表';
COMMENT ON COLUMN sys_dept.code IS '部门编码';
COMMENT ON COLUMN sys_dept.name IS '部门名称';
COMMENT ON COLUMN sys_dept.status IS '部门状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_dept.sort IS '显示顺序';
COMMENT ON COLUMN sys_dept.create_user IS '创建人';
COMMENT ON COLUMN sys_dept.create_time IS '创建时间';
COMMENT ON COLUMN sys_dept.update_user IS '更新人';
COMMENT ON COLUMN sys_dept.update_time IS '更新时间';
COMMENT ON COLUMN sys_dept.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_dept_parent_sort ON sys_dept (parent_id, sort);
CREATE INDEX idx_sys_dept_code ON sys_dept (code);

-- ----------------------------
-- Records of sys_dept
-- ----------------------------

-- ----------------------------
-- Table structure for sys_dict
-- ----------------------------
DROP TABLE IF EXISTS sys_dict;
CREATE TABLE sys_dict (
    id          bigint      NOT NULL,
    tenant_id   varchar(12) NOT NULL DEFAULT '000000',
    parent_id   bigint      DEFAULT 0,
    code        varchar(64) NOT NULL,
    label       varchar(50) NOT NULL,
    value       varchar(128),
    sort        integer     DEFAULT 1,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_dict PRIMARY KEY (id)
);
COMMENT ON TABLE sys_dict IS '字典数据表';
COMMENT ON COLUMN sys_dict.id IS '主键id';
COMMENT ON COLUMN sys_dict.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_dict.parent_id IS '父字典id';
COMMENT ON COLUMN sys_dict.code IS '字典码';
COMMENT ON COLUMN sys_dict.label IS '字典标签';
COMMENT ON COLUMN sys_dict.value IS '字典值';
COMMENT ON COLUMN sys_dict.sort IS '显示顺序';
COMMENT ON COLUMN sys_dict.create_user IS '创建人';
COMMENT ON COLUMN sys_dict.create_time IS '创建时间';
COMMENT ON COLUMN sys_dict.update_user IS '更新人';
COMMENT ON COLUMN sys_dict.update_time IS '更新时间';
COMMENT ON COLUMN sys_dict.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_dict_code ON sys_dict (code);
CREATE INDEX idx_sys_dict_parent_sort ON sys_dict (parent_id, sort);

-- ----------------------------
-- Records of sys_dict
-- ----------------------------

-- ----------------------------
-- Table structure for sys_menu
-- ----------------------------
DROP TABLE IF EXISTS sys_menu;
CREATE TABLE sys_menu (
    id          bigint      NOT NULL,
    tenant_id   varchar(12) NOT NULL DEFAULT '000000',
    parent_id   bigint      DEFAULT 0,
    name        varchar(50) NOT NULL,
    type        smallint    NOT NULL,
    icon        varchar(30),
    path        varchar(100),
    component   varchar(100),
    perms       varchar(100),
    is_show     smallint    DEFAULT 1,
    is_frame    smallint    DEFAULT 0,
    is_cache    smallint    DEFAULT 1,
    status      smallint    DEFAULT 1,
    sort        integer     DEFAULT 1,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_menu PRIMARY KEY (id)
);
COMMENT ON TABLE sys_menu IS '菜单权限表';
COMMENT ON COLUMN sys_menu.id IS '主键id';
COMMENT ON COLUMN sys_menu.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_menu.parent_id IS '父菜单id';
COMMENT ON COLUMN sys_menu.name IS '菜单名称';
COMMENT ON COLUMN sys_menu.type IS '菜单类型 0=目录 1=菜单 2=按钮';
COMMENT ON COLUMN sys_menu.icon IS '菜单图标';
COMMENT ON COLUMN sys_menu.path IS '路由地址';
COMMENT ON COLUMN sys_menu.component IS '组件路径';
COMMENT ON COLUMN sys_menu.perms IS '权限标识';
COMMENT ON COLUMN sys_menu.is_show IS '是否显示 0=隐藏 1=显示';
COMMENT ON COLUMN sys_menu.is_frame IS '是否为外链 0=否 1=是';
COMMENT ON COLUMN sys_menu.is_cache IS '是否缓存 0=不缓存 1=缓存';
COMMENT ON COLUMN sys_menu.status IS '菜单状态 0=停用 1=正常';
COMMENT ON COLUMN sys_menu.sort IS '显示顺序';
COMMENT ON COLUMN sys_menu.create_user IS '创建人';
COMMENT ON COLUMN sys_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_menu.update_user IS '更新人';
COMMENT ON COLUMN sys_menu.update_time IS '更新时间';
COMMENT ON COLUMN sys_menu.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_menu_parent_sort ON sys_menu (parent_id, sort);

-- ----------------------------
-- Records of sys_menu
-- ----------------------------
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000000, 0, 'CI/CD', 0, 'workflow', '/cicd', NULL, NULL, 1, 0, 1, 1, 20)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000001, 970000000000000000, '代码源', 1, NULL, '/repos', NULL, 'thops:repo:pageList', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000002, 970000000000000000, '应用', 1, NULL, '/apps', NULL, 'thops:app:pageList', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000003, 970000000000000000, '流水线', 1, NULL, '/pipelines', NULL, 'thops:pipeline:pageList', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000004, 970000000000000000, '运行', 1, NULL, '/runs', NULL, 'thops:run:pageList', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000005, 970000000000000000, '制品', 1, NULL, '/artifacts', NULL, 'thops:artifact:pageList', 1, 0, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000006, 970000000000000000, '发布', 1, NULL, '/releases', NULL, 'thops:release:pageList', 1, 0, 1, 1, 6)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000007, 970000000000000000, '环境与变量', 1, NULL, '/envs', NULL, 'thops:env:pageList', 1, 0, 1, 1, 7)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000008, 970000000000000000, '统计与审计', 1, NULL, '/insight', NULL, 'thops:insight:stat', 1, 0, 1, 1, 8)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000009, 970000000000000000, '通知与集成', 1, NULL, '/settings/notify', NULL, 'thops:notify:pageList', 1, 0, 1, 1, 9)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001000, 970000000000000001, 'detail', 2, NULL, NULL, NULL, 'thops:repo:detail', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001001, 970000000000000001, 'save', 2, NULL, NULL, NULL, 'thops:repo:save', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001002, 970000000000000001, 'deleted', 2, NULL, NULL, NULL, 'thops:repo:deleted', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001003, 970000000000000001, 'test', 2, NULL, NULL, NULL, 'thops:repo:test', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001004, 970000000000000002, 'detail', 2, NULL, NULL, NULL, 'thops:app:detail', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001005, 970000000000000002, 'save', 2, NULL, NULL, NULL, 'thops:app:save', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001006, 970000000000000002, 'deleted', 2, NULL, NULL, NULL, 'thops:app:deleted', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001007, 970000000000000002, 'archive', 2, NULL, NULL, NULL, 'thops:app:archive', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001008, 970000000000000002, 'trigger', 2, NULL, NULL, NULL, 'thops:app:trigger', 1, 0, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001009, 970000000000000002, 'overview', 2, NULL, NULL, NULL, 'thops:app:overview', 1, 0, 1, 1, 6)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001010, 970000000000000002, 'member', 2, NULL, NULL, NULL, 'thops:app:member', 1, 0, 1, 1, 7)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001011, 970000000000000002, 'branches', 2, NULL, NULL, NULL, 'thops:appRepo:branches', 1, 0, 1, 1, 8)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001012, 970000000000000002, 'commits', 2, NULL, NULL, NULL, 'thops:appRepo:commits', 1, 0, 1, 1, 9)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001013, 970000000000000002, 'bind', 2, NULL, NULL, NULL, 'thops:appRepo:bind', 1, 0, 1, 1, 10)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001014, 970000000000000002, 'webhook', 2, NULL, NULL, NULL, 'thops:appRepo:webhook', 1, 0, 1, 1, 11)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001015, 970000000000000002, 'pageList', 2, NULL, NULL, NULL, 'thops:project:pageList', 1, 0, 1, 1, 12)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001016, 970000000000000002, 'save', 2, NULL, NULL, NULL, 'thops:project:save', 1, 0, 1, 1, 13)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001017, 970000000000000002, 'deleted', 2, NULL, NULL, NULL, 'thops:project:deleted', 1, 0, 1, 1, 14)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001018, 970000000000000003, 'detail', 2, NULL, NULL, NULL, 'thops:pipeline:detail', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001019, 970000000000000003, 'save', 2, NULL, NULL, NULL, 'thops:pipeline:save', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001020, 970000000000000003, 'deleted', 2, NULL, NULL, NULL, 'thops:pipeline:deleted', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001021, 970000000000000003, 'lock', 2, NULL, NULL, NULL, 'thops:pipeline:lock', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001022, 970000000000000004, 'start', 2, NULL, NULL, NULL, 'thops:run:start', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001023, 970000000000000004, 'cancel', 2, NULL, NULL, NULL, 'thops:run:cancel', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001024, 970000000000000004, 'detail', 2, NULL, NULL, NULL, 'thops:run:detail', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001025, 970000000000000005, 'detail', 2, NULL, NULL, NULL, 'thops:artifact:detail', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001026, 970000000000000005, 'promote', 2, NULL, NULL, NULL, 'thops:artifact:promote', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001027, 970000000000000005, 'deleted', 2, NULL, NULL, NULL, 'thops:artifact:deleted', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001028, 970000000000000006, 'submit', 2, NULL, NULL, NULL, 'thops:release:submit', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001029, 970000000000000006, 'approve', 2, NULL, NULL, NULL, 'thops:release:approve', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001030, 970000000000000006, 'rollback', 2, NULL, NULL, NULL, 'thops:release:rollback', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001031, 970000000000000006, 'cancel', 2, NULL, NULL, NULL, 'thops:release:cancel', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001032, 970000000000000006, 'detail', 2, NULL, NULL, NULL, 'thops:release:detail', 1, 0, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001033, 970000000000000006, 'pageList', 2, NULL, NULL, NULL, 'thops:approval:pageList', 1, 0, 1, 1, 6)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001034, 970000000000000006, 'detail', 2, NULL, NULL, NULL, 'thops:approval:detail', 1, 0, 1, 1, 7)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001035, 970000000000000006, 'pageList', 2, NULL, NULL, NULL, 'thops:gate:pageList', 1, 0, 1, 1, 8)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001036, 970000000000000006, 'exempt', 2, NULL, NULL, NULL, 'thops:gate:exempt', 1, 0, 1, 1, 9)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001037, 970000000000000007, 'save', 2, NULL, NULL, NULL, 'thops:env:save', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001038, 970000000000000007, 'detail', 2, NULL, NULL, NULL, 'thops:env:detail', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001039, 970000000000000007, 'deleted', 2, NULL, NULL, NULL, 'thops:env:deleted', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001040, 970000000000000007, 'prod-policy', 2, NULL, NULL, NULL, 'thops:env:prod-policy', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001041, 970000000000000007, 'pageList', 2, NULL, NULL, NULL, 'thops:appDeploy:pageList', 1, 0, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001042, 970000000000000007, 'save', 2, NULL, NULL, NULL, 'thops:appDeploy:save', 1, 0, 1, 1, 6)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001043, 970000000000000007, 'detail', 2, NULL, NULL, NULL, 'thops:appDeploy:detail', 1, 0, 1, 1, 7)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001044, 970000000000000007, 'deleted', 2, NULL, NULL, NULL, 'thops:appDeploy:deleted', 1, 0, 1, 1, 8)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001045, 970000000000000007, 'test', 2, NULL, NULL, NULL, 'thops:appDeploy:test', 1, 0, 1, 1, 9)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001046, 970000000000000007, 'pageList', 2, NULL, NULL, NULL, 'thops:envVar:pageList', 1, 0, 1, 1, 10)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001047, 970000000000000007, 'save', 2, NULL, NULL, NULL, 'thops:envVar:save', 1, 0, 1, 1, 11)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001048, 970000000000000007, 'deleted', 2, NULL, NULL, NULL, 'thops:envVar:deleted', 1, 0, 1, 1, 12)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001052, 970000000000000008, 'audit', 2, NULL, NULL, NULL, 'thops:insight:audit', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001053, 970000000000000008, 'stat', 2, NULL, NULL, NULL, 'thops:insight:stat', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001054, 970000000000000008, 'trace', 2, NULL, NULL, NULL, 'thops:insight:trace', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001055, 970000000000000008, 'export', 2, NULL, NULL, NULL, 'thops:insight:export', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001056, 970000000000000008, 'analyze', 2, NULL, NULL, NULL, 'thops:ai:analyze', 1, 0, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001057, 970000000000000008, 'feedback', 2, NULL, NULL, NULL, 'thops:ai:feedback', 1, 0, 1, 1, 6)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001058, 970000000000000009, 'pageList', 2, NULL, NULL, NULL, 'thops:notify:pageList', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001059, 970000000000000009, 'resend', 2, NULL, NULL, NULL, 'thops:notify:resend', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001060, 970000000000000009, 'channel', 2, NULL, NULL, NULL, 'thops:notify:channel', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;

-- 二期 M12 任务市场
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000061, 970000000000000000, '任务市场', 1, NULL, '/market', NULL, 'thops:plugin:pageList', 1, 0, 1, 1, 10)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001061, 970000000000000061, 'save', 2, NULL, NULL, NULL, 'thops:plugin:save', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001062, 970000000000000061, 'rate', 2, NULL, NULL, NULL, 'thops:plugin:rate', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001063, 970000000000000061, 'grant', 2, NULL, NULL, NULL, 'thops:plugin:grant', 1, 0, 1, 1, 3)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001064, 970000000000000061, 'publish', 2, NULL, NULL, NULL, 'thops:plugin:publish', 1, 0, 1, 1, 4)
ON CONFLICT (id) DO NOTHING;

-- 规划项：测试管理
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000062, 970000000000000000, '测试管理', 1, NULL, '/tests', NULL, 'thops:test:pageList', 1, 0, 1, 1, 11)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001065, 970000000000000062, 'save', 2, NULL, NULL, NULL, 'thops:test:save', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001066, 970000000000000062, 'execute', 2, NULL, NULL, NULL, 'thops:test:execute', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;

-- 规划项：RAG 知识问答
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000063, 970000000000000000, '知识库', 1, NULL, '/kb', NULL, 'thops:kb:pageList', 1, 0, 1, 1, 12)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001067, 970000000000000063, 'save', 2, NULL, NULL, NULL, 'thops:kb:save', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001068, 970000000000000063, 'ask', 2, NULL, NULL, NULL, 'thops:kb:ask', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------
-- Table structure for sys_post
-- ----------------------------
DROP TABLE IF EXISTS sys_post;
CREATE TABLE sys_post (
    id          bigint      NOT NULL,
    tenant_id   varchar(12) NOT NULL DEFAULT '000000',
    code        varchar(20) NOT NULL,
    name        varchar(50) NOT NULL,
    status      smallint    DEFAULT 1,
    sort        integer     DEFAULT 1,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_post PRIMARY KEY (id)
);
COMMENT ON TABLE sys_post IS '岗位信息表';
COMMENT ON COLUMN sys_post.id IS '主键id';
COMMENT ON COLUMN sys_post.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_post.code IS '岗位编码';
COMMENT ON COLUMN sys_post.name IS '岗位名称';
COMMENT ON COLUMN sys_post.status IS '岗位状态 0=停用 1=正常';
COMMENT ON COLUMN sys_post.sort IS '显示顺序';
COMMENT ON COLUMN sys_post.create_user IS '创建人';
COMMENT ON COLUMN sys_post.create_time IS '创建时间';
COMMENT ON COLUMN sys_post.update_user IS '更新人';
COMMENT ON COLUMN sys_post.update_time IS '更新时间';
COMMENT ON COLUMN sys_post.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_post_code ON sys_post (code);

-- ----------------------------
-- Records of sys_post
-- ----------------------------

-- ----------------------------
-- Table structure for sys_region
-- ----------------------------
DROP TABLE IF EXISTS sys_region;
CREATE TABLE sys_region (
    id          bigint       NOT NULL,
    parent_id   bigint       NOT NULL DEFAULT 0,
    code        varchar(32)  NOT NULL,
    name        varchar(128) NOT NULL,
    sort        integer      DEFAULT 1,
    status      smallint     DEFAULT 1,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     DEFAULT 0,
    CONSTRAINT pk_sys_region PRIMARY KEY (id)
);
COMMENT ON TABLE sys_region IS '区域表';
COMMENT ON COLUMN sys_region.id IS '主键id';
COMMENT ON COLUMN sys_region.parent_id IS '父级区域ID';
COMMENT ON COLUMN sys_region.code IS '区域编码';
COMMENT ON COLUMN sys_region.name IS '区域名称';
COMMENT ON COLUMN sys_region.sort IS '排序';
COMMENT ON COLUMN sys_region.status IS '状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_region.create_user IS '创建人';
COMMENT ON COLUMN sys_region.create_time IS '创建时间';
COMMENT ON COLUMN sys_region.update_user IS '更新人';
COMMENT ON COLUMN sys_region.update_time IS '更新时间';
COMMENT ON COLUMN sys_region.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_region_parent_id_sort ON sys_region (parent_id, sort);
CREATE INDEX idx_sys_region_code ON sys_region (code);

-- ----------------------------
-- Records of sys_region
-- ----------------------------

-- ----------------------------
-- Table structure for sys_role
-- ----------------------------
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
    id          bigint       NOT NULL,
    tenant_id   varchar(12)  NOT NULL DEFAULT '000000',
    code        varchar(20)  NOT NULL,
    name        varchar(50)  NOT NULL,
    status      smallint     DEFAULT 1,
    data_scope  smallint     DEFAULT 1,
    sort        integer      DEFAULT 1,
    remark      varchar(255),
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     DEFAULT 0,
    CONSTRAINT pk_sys_role PRIMARY KEY (id)
);
COMMENT ON TABLE sys_role IS '角色信息表';
COMMENT ON COLUMN sys_role.id IS '主键id';
COMMENT ON COLUMN sys_role.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_role.code IS '角色编码';
COMMENT ON COLUMN sys_role.name IS '角色名称';
COMMENT ON COLUMN sys_role.status IS '角色状态 0=停用 1=正常';
COMMENT ON COLUMN sys_role.data_scope IS '数据范围 1=全部 2=自定义 3=本部门 4=本部门及以下 5=仅本人';
COMMENT ON COLUMN sys_role.sort IS '显示顺序';
COMMENT ON COLUMN sys_role.remark IS '职责描述';
COMMENT ON COLUMN sys_role.create_user IS '创建人';
COMMENT ON COLUMN sys_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_role.update_user IS '更新人';
COMMENT ON COLUMN sys_role.update_time IS '更新时间';
COMMENT ON COLUMN sys_role.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_role_code ON sys_role (code);
CREATE INDEX idx_sys_role_status ON sys_role (status);

-- ----------------------------
-- Records of sys_role
-- ----------------------------
-- 示例角色：平台管理员（把用户授权到该角色即可获得全部 thops:* 权限）
INSERT INTO sys_role (id, code, name, status, data_scope, sort, remark)
VALUES (970000000000009000, 'thops-admin', 'CI/CD 平台管理员', 1, 1, 20, 'Thops 一期菜单与按钮权限')
ON CONFLICT (id) DO NOTHING;

-- ----------------------------
-- Table structure for sys_role_dept
-- ----------------------------
DROP TABLE IF EXISTS sys_role_dept;
CREATE TABLE sys_role_dept (
    role_id     bigint      NOT NULL,
    dept_id     bigint      NOT NULL,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_role_dept PRIMARY KEY (role_id, dept_id)
);
COMMENT ON TABLE sys_role_dept IS '角色和部门关联表';
COMMENT ON COLUMN sys_role_dept.role_id IS '角色id';
COMMENT ON COLUMN sys_role_dept.dept_id IS '部门id';
COMMENT ON COLUMN sys_role_dept.create_user IS '创建人';
COMMENT ON COLUMN sys_role_dept.create_time IS '创建时间';
COMMENT ON COLUMN sys_role_dept.update_user IS '更新人';
COMMENT ON COLUMN sys_role_dept.update_time IS '更新时间';
COMMENT ON COLUMN sys_role_dept.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_role_dept_dept_id ON sys_role_dept (dept_id);

-- ----------------------------
-- Records of sys_role_dept
-- ----------------------------

-- ----------------------------
-- Table structure for sys_role_menu
-- ----------------------------
DROP TABLE IF EXISTS sys_role_menu;
CREATE TABLE sys_role_menu (
    role_id     bigint      NOT NULL,
    menu_id     bigint      NOT NULL,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_role_menu PRIMARY KEY (role_id, menu_id)
);
COMMENT ON TABLE sys_role_menu IS '角色和菜单关联表';
COMMENT ON COLUMN sys_role_menu.role_id IS '角色id';
COMMENT ON COLUMN sys_role_menu.menu_id IS '菜单id';
COMMENT ON COLUMN sys_role_menu.create_user IS '创建人';
COMMENT ON COLUMN sys_role_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_role_menu.update_user IS '更新人';
COMMENT ON COLUMN sys_role_menu.update_time IS '更新时间';
COMMENT ON COLUMN sys_role_menu.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_role_menu_menu_id ON sys_role_menu (menu_id);

-- ----------------------------
-- Records of sys_role_menu
-- ----------------------------
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000000) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000001) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000002) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000003) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000004) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000005) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000006) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000007) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000008) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000009) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001000) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001001) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001002) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001003) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001004) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001005) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001006) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001007) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001008) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001009) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001010) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001011) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001012) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001013) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001014) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001015) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001016) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001017) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001018) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001019) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001020) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001021) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001022) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001023) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001024) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001025) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001026) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001027) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001028) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001029) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001030) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001031) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001032) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001033) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001034) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001035) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001036) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001037) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001038) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001039) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001040) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001041) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001042) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001043) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001044) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001045) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001046) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001047) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001048) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001052) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001053) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001054) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001055) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001056) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001057) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001058) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001059) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001060) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000061) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001061) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001062) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001063) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001064) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000062) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001065) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001066) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000063) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001067) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001068) ON CONFLICT (role_id, menu_id) DO NOTHING;

-- ----------------------------
-- Table structure for sys_tenant
-- ----------------------------
DROP TABLE IF EXISTS sys_tenant;
CREATE TABLE sys_tenant (
    id          bigint      NOT NULL,
    code        varchar(12) NOT NULL,
    name        varchar(20) NOT NULL,
    status      smallint    DEFAULT 1,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_tenant PRIMARY KEY (id)
);
COMMENT ON TABLE sys_tenant IS '租户表';
COMMENT ON COLUMN sys_tenant.id IS '主键id';
COMMENT ON COLUMN sys_tenant.code IS '租户编码';
COMMENT ON COLUMN sys_tenant.name IS '租户名称';
COMMENT ON COLUMN sys_tenant.status IS '租户状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_tenant.create_user IS '创建人';
COMMENT ON COLUMN sys_tenant.create_time IS '创建时间';
COMMENT ON COLUMN sys_tenant.update_user IS '更新人';
COMMENT ON COLUMN sys_tenant.update_time IS '更新时间';
COMMENT ON COLUMN sys_tenant.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_tenant_code ON sys_tenant (code);

-- ----------------------------
-- Records of sys_tenant
-- ----------------------------
-- 默认租户：编码 000000 与 SysConst.DEFAULT_TENANT 一致，登录未传租户时使用
INSERT INTO sys_tenant (id, code, name, status)
VALUES (970000000000009001, '000000', 'Thops', 1)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id          bigint       NOT NULL,
    tenant_id   varchar(12)  NOT NULL DEFAULT '000000',
    account     varchar(64)  NOT NULL,
    password    varchar(60)  NOT NULL,
    nickname    varchar(64)  NOT NULL,
    avatar      varchar(255),
    email       varchar(128),
    phone       varchar(20),
    birthday    date,
    gender      smallint,
    address     varchar(255),
    is_super    smallint     DEFAULT 0,
    status      smallint     DEFAULT 1,
    dept_id     varchar(255),
    post_id     varchar(255),
    oauth_id    varchar(255),
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     DEFAULT 0,
    CONSTRAINT pk_sys_user PRIMARY KEY (id)
);
COMMENT ON TABLE sys_user IS '用户信息表';
COMMENT ON COLUMN sys_user.id IS '主键id';
COMMENT ON COLUMN sys_user.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_user.account IS '用户账号';
COMMENT ON COLUMN sys_user.password IS '用户密码';
COMMENT ON COLUMN sys_user.nickname IS '昵称';
COMMENT ON COLUMN sys_user.avatar IS '头像';
COMMENT ON COLUMN sys_user.email IS '邮箱';
COMMENT ON COLUMN sys_user.phone IS '手机号码';
COMMENT ON COLUMN sys_user.birthday IS '生日';
COMMENT ON COLUMN sys_user.gender IS '性别 1=男 2=女';
COMMENT ON COLUMN sys_user.address IS '地址';
COMMENT ON COLUMN sys_user.is_super IS '超级管理员 0=否 1=是';
COMMENT ON COLUMN sys_user.status IS '账号状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_user.dept_id IS '所属部门id';
COMMENT ON COLUMN sys_user.post_id IS '在职岗位id';
COMMENT ON COLUMN sys_user.oauth_id IS '第三方认证id';
COMMENT ON COLUMN sys_user.create_user IS '创建人';
COMMENT ON COLUMN sys_user.create_time IS '创建时间';
COMMENT ON COLUMN sys_user.update_user IS '更新人';
COMMENT ON COLUMN sys_user.update_time IS '更新时间';
COMMENT ON COLUMN sys_user.is_deleted IS '是否删除 0=否 1=是';

CREATE UNIQUE INDEX uk_sys_user_account ON sys_user (account, tenant_id);
CREATE INDEX idx_sys_user_dept_id ON sys_user (dept_id);
CREATE INDEX idx_sys_user_status ON sys_user (status);

-- ----------------------------
-- Records of sys_user
-- ----------------------------
-- 超级管理员 admin：初始密码 123456（SysConst.DEFAULT_PASSWORD 的 BCrypt 密文），上线后请立即修改
INSERT INTO sys_user (id, tenant_id, account, password, nickname, avatar, gender, is_super, status)
VALUES (970000000000009002, '000000', 'admin', '$2a$10$w8M5L77AW0/jgJgyEZLojujjTckkStwoAfM9tcCF4ud4I82lpkBIa', '超级管理员', 'https://cdn4.iconfinder.com/data/icons/avatars-xmas-giveaway/128/man_male_avatar_portrait-128.png', 1, 1, 1)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------
-- Table structure for sys_user_role
-- ----------------------------
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
    user_id     bigint      NOT NULL,
    role_id     bigint      NOT NULL,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_sys_user_role PRIMARY KEY (user_id, role_id)
);
COMMENT ON TABLE sys_user_role IS '用户和角色关联表';
COMMENT ON COLUMN sys_user_role.user_id IS '用户id';
COMMENT ON COLUMN sys_user_role.role_id IS '角色id';
COMMENT ON COLUMN sys_user_role.create_user IS '创建人';
COMMENT ON COLUMN sys_user_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_user_role.update_user IS '更新人';
COMMENT ON COLUMN sys_user_role.update_time IS '更新时间';
COMMENT ON COLUMN sys_user_role.is_deleted IS '是否删除 0=否 1=是';

CREATE INDEX idx_sys_user_role_role_id ON sys_user_role (role_id);

-- ----------------------------
-- Records of sys_user_role
-- ----------------------------
