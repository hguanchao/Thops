-- ----------------------------------------------------------------------------
-- Thops CI/CD 业务域表结构（PostgreSQL 16）
--
-- 约定（与 docs/设计文档.md §6.2 一致）：
--   1. 主键 bigint，雪花 ID 由应用生成（MP assign_id）。
--   2. 状态列 smallint，枚举 code 与 thops-devops-api 的 enums 一致。
--   3. 结构化配置 jsonb；加密凭据存 text（AES-GCM 整段密文），避免 jsonb 拒收非 JSON 明文。
--   4. 时间 timestamp(0)，逻辑删除 is_deleted smallint。
--   5. 业务表均带 create_user/create_time/update_user/update_time/is_deleted。
--
-- 使用方式：
--   psql -d thops -f 02-devops-schema.sql
-- ----------------------------------------------------------------------------

SET client_encoding = 'UTF8';
SET TIME ZONE 'Asia/Shanghai';
SET search_path TO public;

-- ----------------------------------------------------------------------------
-- dev_project 项目
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_project (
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
    is_deleted      smallint     DEFAULT 0,
    CONSTRAINT pk_dev_project PRIMARY KEY (id)
);
COMMENT ON TABLE dev_project IS '项目表';
COMMENT ON COLUMN dev_project.max_concurrency IS '项目并发运行配额';
COMMENT ON COLUMN dev_project.max_artifact_mb IS '制品大小上限(MB)';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_project_code ON dev_project (code) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_repo 代码源
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_repo (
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
    is_deleted     smallint      DEFAULT 0,
    CONSTRAINT pk_dev_repo PRIMARY KEY (id)
);
COMMENT ON TABLE dev_repo IS '代码源接入表';
COMMENT ON COLUMN dev_repo.type IS '类型 1=GITHUB 2=GITEE 3=GITLAB';
COMMENT ON COLUMN dev_repo.token_cipher IS 'AccessToken AES-GCM 密文';

-- ----------------------------------------------------------------------------
-- dev_app 应用
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_app (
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
    is_deleted       smallint      DEFAULT 0,
    CONSTRAINT pk_dev_app PRIMARY KEY (id)
);
COMMENT ON TABLE dev_app IS '应用表';
COMMENT ON COLUMN dev_app.code IS '应用编码，全局唯一且不可变';
COMMENT ON COLUMN dev_app.build_type IS '构建类型 1=MAVEN 2=NODE 3=DOCKERFILE';
COMMENT ON COLUMN dev_app.status IS '状态 1=启用 0=停用 2=归档';
COMMENT ON COLUMN dev_app.webhook_cipher IS 'webhook 密钥 AES-GCM 密文';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_app_code ON dev_app (code) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_dev_app_project ON dev_app (project_id);

-- ----------------------------------------------------------------------------
-- dev_app_member 应用成员
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_app_member (
    id          bigint      NOT NULL,
    app_id      bigint      NOT NULL,
    user_id     bigint      NOT NULL,
    role        varchar(16) NOT NULL,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_dev_app_member PRIMARY KEY (id)
);
COMMENT ON TABLE dev_app_member IS '应用成员表';
COMMENT ON COLUMN dev_app_member.role IS '角色 OWNER/DEV/RELEASE';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_app_member ON dev_app_member (app_id, user_id) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_dev_app_member_user ON dev_app_member (user_id);

-- ----------------------------------------------------------------------------
-- dev_env 环境
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_env (
    id              bigint       NOT NULL,
    code            varchar(32)  NOT NULL,
    name            varchar(64)  NOT NULL,
    type            smallint     NOT NULL,
    require_approval smallint    NOT NULL DEFAULT 0,
    release_window  varchar(64),
    approver_config jsonb,
    gate_config     jsonb,
    sort            integer      DEFAULT 1,
    status          smallint     NOT NULL DEFAULT 1,
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint     DEFAULT 0,
    CONSTRAINT pk_dev_env PRIMARY KEY (id)
);
COMMENT ON TABLE dev_env IS '环境表';
COMMENT ON COLUMN dev_env.type IS '类型 1=DEV 2=STAGING 3=PROD';
COMMENT ON COLUMN dev_env.require_approval IS '是否需要审批 0=否 1=是';
COMMENT ON COLUMN dev_env.release_window IS '发布窗口 HH:mm-HH:mm';
COMMENT ON COLUMN dev_env.approver_config IS '审批流配置 [{type:USER/ROLE,ids:[]}]';
COMMENT ON COLUMN dev_env.gate_config IS '发布门禁 [{metric,operator,threshold,promql}]';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_env_code ON dev_env (code) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_deploy_target 部署目标
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_deploy_target (
    id            bigint       NOT NULL,
    env_id        bigint       NOT NULL,
    name          varchar(64)  NOT NULL,
    type          smallint     NOT NULL,
    config_cipher text         NOT NULL,
    remark        varchar(255),
    status        smallint     NOT NULL DEFAULT 1,
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint     DEFAULT 0,
    CONSTRAINT pk_dev_deploy_target PRIMARY KEY (id)
);
COMMENT ON TABLE dev_deploy_target IS '部署目标表';
COMMENT ON COLUMN dev_deploy_target.type IS '类型 1=SSH 2=DOCKER 3=K8S';
COMMENT ON COLUMN dev_deploy_target.config_cipher IS '配置 JSON 的 AES-GCM 密文（SSH:host/port/user/password/key；DOCKER:host；K8S:kubeconfig）';
CREATE INDEX IF NOT EXISTS idx_dev_deploy_target_env ON dev_deploy_target (env_id);

-- ----------------------------------------------------------------------------
-- dev_env_variable 环境变量
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_env_variable (
    id           bigint       NOT NULL,
    env_id       bigint       NOT NULL,
    group_code   varchar(64)  NOT NULL DEFAULT 'default',
    key          varchar(128) NOT NULL,
    value_cipher text,
    secret       smallint     NOT NULL DEFAULT 0,
    remark       varchar(255),
    create_user  bigint,
    create_time  timestamp(0),
    update_user  bigint,
    update_time  timestamp(0),
    is_deleted   smallint     DEFAULT 0,
    CONSTRAINT pk_dev_env_variable PRIMARY KEY (id)
);
COMMENT ON TABLE dev_env_variable IS '环境变量表';
COMMENT ON COLUMN dev_env_variable.group_code IS '变量组编码，用于复用';
COMMENT ON COLUMN dev_env_variable.secret IS '是否敏感 0=否 1=是';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_env_variable ON dev_env_variable (env_id, group_code, key) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_app_env 应用-环境绑定
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_app_env (
    id            bigint      NOT NULL,
    app_id        bigint      NOT NULL,
    env_id        bigint      NOT NULL,
    target_id     bigint,
    deploy_params jsonb,
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint    DEFAULT 0,
    CONSTRAINT pk_dev_app_env PRIMARY KEY (id)
);
COMMENT ON TABLE dev_app_env IS '应用-环境绑定表';
COMMENT ON COLUMN dev_app_env.target_id IS '默认部署目标，为空时取环境下第一个目标';
COMMENT ON COLUMN dev_app_env.deploy_params IS '部署参数（namespace/workload/container/targetDir/ports/env 等）';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_app_env ON dev_app_env (app_id, env_id) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_pipeline 流水线
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_pipeline (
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
    is_deleted      smallint     DEFAULT 0,
    CONSTRAINT pk_dev_pipeline PRIMARY KEY (id)
);
COMMENT ON TABLE dev_pipeline IS '流水线表';
COMMENT ON COLUMN dev_pipeline.status IS '状态 1=启用 0=停用';
COMMENT ON COLUMN dev_pipeline.trigger_config IS '触发规则 [{eventType,branchPattern,pathFilter}]';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_pipeline_code ON dev_pipeline (app_id, code) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_pipeline_version 流水线版本
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_pipeline_version (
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
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_dev_pipeline_version PRIMARY KEY (id)
);
COMMENT ON TABLE dev_pipeline_version IS '流水线版本快照表';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_pipeline_version ON dev_pipeline_version (pipeline_id, version) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_run 运行
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_run (
    id             bigint        NOT NULL,
    app_id         bigint        NOT NULL,
    pipeline_id    bigint        NOT NULL,
    version        integer       NOT NULL,
    trigger_type   smallint      NOT NULL,
    trigger_user   bigint,
    trigger_account varchar(64),
    commit_sha     varchar(64),
    commit_message varchar(1000),
    branch         varchar(128),
    env_id         bigint,
    status         smallint      NOT NULL DEFAULT 0,
    definition     jsonb,
    build_no       integer,
    queued_at      timestamp(0),
    started_at     timestamp(0),
    finished_at    timestamp(0),
    duration       integer,
    error_msg      varchar(2000),
    delivery_id    varchar(128),
    create_user    bigint,
    create_time    timestamp(0),
    update_user    bigint,
    update_time    timestamp(0),
    is_deleted     smallint      DEFAULT 0,
    CONSTRAINT pk_dev_run PRIMARY KEY (id)
);
COMMENT ON TABLE dev_run IS '流水线运行表';
COMMENT ON COLUMN dev_run.trigger_type IS '触发方式 1=PUSH 2=MR 3=MANUAL 4=TAG';
COMMENT ON COLUMN dev_run.status IS '状态 0=排队 1=运行中 2=成功 3=失败 4=已取消 5=等待审批';
CREATE INDEX IF NOT EXISTS idx_dev_run_pipeline_created ON dev_run (pipeline_id, create_time DESC);
CREATE INDEX IF NOT EXISTS idx_dev_run_app_created ON dev_run (app_id, create_time DESC);
CREATE INDEX IF NOT EXISTS idx_dev_run_status ON dev_run (status);
-- 同一 commit 同一流水线的自动触发只允许一次，手动触发可重跑
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_run_commit_auto ON dev_run (pipeline_id, commit_sha, trigger_type)
    WHERE trigger_type IN (1, 2, 4) AND is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_run_stage 运行阶段
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_run_stage (
    id          bigint        NOT NULL,
    run_id      bigint        NOT NULL,
    stage_key   varchar(64)   NOT NULL,
    stage_name  varchar(128)  NOT NULL,
    stage_type  smallint      NOT NULL,
    executor    smallint      NOT NULL,
    status      smallint      NOT NULL DEFAULT 0,
    build_no    integer,
    order_num   integer       NOT NULL DEFAULT 0,
    started_at  timestamp(0),
    finished_at timestamp(0),
    duration    integer,
    error_msg   varchar(2000),
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint      DEFAULT 0,
    CONSTRAINT pk_dev_run_stage PRIMARY KEY (id)
);
COMMENT ON TABLE dev_run_stage IS '运行阶段表';
COMMENT ON COLUMN dev_run_stage.status IS '状态 0=未开始 1=运行中 2=成功 3=失败 4=跳过 5=已取消';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_run_stage ON dev_run_stage (run_id, stage_key, build_no);

-- ----------------------------------------------------------------------------
-- dev_run_task 运行任务
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_run_task (
    id          bigint       NOT NULL,
    run_id      bigint       NOT NULL,
    stage_id    bigint       NOT NULL,
    task_key    varchar(64)  NOT NULL,
    plugin      varchar(64)  NOT NULL,
    params      jsonb,
    status      smallint     NOT NULL DEFAULT 0,
    exit_code   integer,
    log_segment text,
    started_at  timestamp(0),
    finished_at timestamp(0),
    duration    integer,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     DEFAULT 0,
    CONSTRAINT pk_dev_run_task PRIMARY KEY (id)
);
COMMENT ON TABLE dev_run_task IS '运行任务表';
CREATE INDEX IF NOT EXISTS idx_dev_run_task_stage ON dev_run_task (stage_id);

-- ----------------------------------------------------------------------------
-- dev_artifact 制品
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_artifact (
    id          bigint        NOT NULL,
    app_id      bigint        NOT NULL,
    run_id      bigint,
    registry    varchar(255),
    image       varchar(255)  NOT NULL,
    tag         varchar(128)  NOT NULL,
    digest      varchar(128)  NOT NULL,
    size        bigint,
    commit_sha  varchar(64),
    branch      varchar(128),
    promoted    smallint      NOT NULL DEFAULT 0,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint      DEFAULT 0,
    CONSTRAINT pk_dev_artifact PRIMARY KEY (id)
);
COMMENT ON TABLE dev_artifact IS '制品表';
COMMENT ON COLUMN dev_artifact.promoted IS '是否晋级 0=否 1=是';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_artifact_run ON dev_artifact (run_id) WHERE run_id IS NOT NULL AND is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_dev_artifact_app_created ON dev_artifact (app_id, create_time DESC);

-- ----------------------------------------------------------------------------
-- dev_release 发布单
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_release (
    id            bigint        NOT NULL,
    app_id        bigint        NOT NULL,
    env_id        bigint        NOT NULL,
    artifact_id   bigint        NOT NULL,
    type          smallint      NOT NULL DEFAULT 1,
    status        smallint      NOT NULL DEFAULT 1,
    strategy      smallint      NOT NULL DEFAULT 1,
    change_desc   varchar(1000),
    operator      bigint,
    deploy_params jsonb,
    rollback_from bigint,
    started_at    timestamp(0),
    finished_at   timestamp(0),
    duration      integer,
    error_msg     varchar(2000),
    create_user   bigint,
    create_time   timestamp(0),
    update_user   bigint,
    update_time   timestamp(0),
    is_deleted    smallint      DEFAULT 0,
    CONSTRAINT pk_dev_release PRIMARY KEY (id)
);
COMMENT ON TABLE dev_release IS '发布单表';
COMMENT ON COLUMN dev_release.type IS '类型 1=RELEASE 2=ROLLBACK';
COMMENT ON COLUMN dev_release.status IS '状态 0=草稿 1=待审批 2=审批通过 3=部署中 4=已部署 5=失败 6=已回滚 7=已拒绝 8=已过期 9=已取消';
COMMENT ON COLUMN dev_release.strategy IS '策略 1=ROLLING 2=RESTART';
COMMENT ON COLUMN dev_release.rollback_from IS '回滚来源发布单id';
CREATE INDEX IF NOT EXISTS idx_dev_release_app_env_status ON dev_release (app_id, env_id, status);
CREATE INDEX IF NOT EXISTS idx_dev_release_artifact ON dev_release (artifact_id);

-- ----------------------------------------------------------------------------
-- dev_release_stage 发布阶段
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_release_stage (
    id          bigint        NOT NULL,
    release_id  bigint        NOT NULL,
    stage_key   varchar(64)   NOT NULL,
    stage_name  varchar(128)  NOT NULL,
    status      smallint      NOT NULL DEFAULT 0,
    order_num   integer       NOT NULL DEFAULT 0,
    log_segment text,
    started_at  timestamp(0),
    finished_at timestamp(0),
    duration    integer,
    error_msg   varchar(2000),
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint      DEFAULT 0,
    CONSTRAINT pk_dev_release_stage PRIMARY KEY (id)
);
COMMENT ON TABLE dev_release_stage IS '发布阶段表';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_release_stage ON dev_release_stage (release_id, stage_key) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_gate_result 门禁结果
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_gate_result (
    id          bigint        NOT NULL,
    scope       smallint      NOT NULL,
    run_id      bigint,
    release_id  bigint,
    stage_key   varchar(64),
    task_key    varchar(64),
    metric      smallint      NOT NULL,
    operator    varchar(4)    NOT NULL,
    threshold   numeric(18,4),
    actual      numeric(18,4),
    passed      smallint      NOT NULL,
    source      varchar(16)   NOT NULL,
    report_url  varchar(1000),
    detail      jsonb,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint      DEFAULT 0,
    CONSTRAINT pk_dev_gate_result PRIMARY KEY (id)
);
COMMENT ON TABLE dev_gate_result IS '门禁结果表';
COMMENT ON COLUMN dev_gate_result.scope IS '范围 1=STAGE 2=RELEASE';
COMMENT ON COLUMN dev_gate_result.metric IS '指标 1=coverage 2=branch_coverage 3=quality_rating 4=critical_vuln 5=high_vuln 6=sast_finding 7=smoke 8=error_rate 9=p95 10=success_rate';
COMMENT ON COLUMN dev_gate_result.operator IS '比较符 >= <= ==';
COMMENT ON COLUMN dev_gate_result.source IS '来源 JENKINS/PLATFORM/EXEMPT';
CREATE INDEX IF NOT EXISTS idx_dev_gate_result_run ON dev_gate_result (run_id);
CREATE INDEX IF NOT EXISTS idx_dev_gate_result_release ON dev_gate_result (release_id);

-- ----------------------------------------------------------------------------
-- dev_approval 审批
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_approval (
    id              bigint       NOT NULL,
    release_id      bigint,
    run_id          bigint,
    stage_key       varchar(64),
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
    is_deleted      smallint     DEFAULT 0,
    CONSTRAINT pk_dev_approval PRIMARY KEY (id)
);
COMMENT ON TABLE dev_approval IS '审批表';
COMMENT ON COLUMN dev_approval.type IS '类型 1=RELEASE 2=EXEMPT';
COMMENT ON COLUMN dev_approval.status IS '状态 0=待处理 1=通过 2=拒绝 3=过期';
COMMENT ON COLUMN dev_approval.channel IS '处理渠道 0=平台 1=企微 2=钉钉';
CREATE INDEX IF NOT EXISTS idx_dev_approval_release ON dev_approval (release_id, status);
CREATE INDEX IF NOT EXISTS idx_dev_approval_run ON dev_approval (run_id, status);
CREATE INDEX IF NOT EXISTS idx_dev_approval_expire ON dev_approval (status, expire_at);

-- ----------------------------------------------------------------------------
-- dev_notify_channel 通知渠道
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_notify_channel (
    id             bigint       NOT NULL,
    name           varchar(64)  NOT NULL,
    type           smallint     NOT NULL,
    webhook_cipher text,
    secret_cipher  text,
    events         varchar(255),
    enabled        smallint     NOT NULL DEFAULT 1,
    remark         varchar(255),
    create_user    bigint,
    create_time    timestamp(0),
    update_user    bigint,
    update_time    timestamp(0),
    is_deleted     smallint     DEFAULT 0,
    CONSTRAINT pk_dev_notify_channel PRIMARY KEY (id)
);
COMMENT ON TABLE dev_notify_channel IS '通知渠道表';
COMMENT ON COLUMN dev_notify_channel.type IS '类型 1=WECOM 2=DINGTALK';
COMMENT ON COLUMN dev_notify_channel.events IS '订阅事件编码，逗号分隔';

-- ----------------------------------------------------------------------------
-- dev_notify_record 通知记录
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_notify_record (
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
    is_deleted   smallint     DEFAULT 0,
    CONSTRAINT pk_dev_notify_record PRIMARY KEY (id)
);
COMMENT ON TABLE dev_notify_record IS '通知记录表';
COMMENT ON COLUMN dev_notify_record.status IS '状态 0=待发送 1=成功 2=失败';
CREATE INDEX IF NOT EXISTS idx_dev_notify_record_created ON dev_notify_record (create_time DESC);

-- ----------------------------------------------------------------------------
-- dev_outbox 事件投递
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_outbox (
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
    is_deleted    smallint     DEFAULT 0,
    CONSTRAINT pk_dev_outbox PRIMARY KEY (id)
);
COMMENT ON TABLE dev_outbox IS '事件outbox表';
CREATE INDEX IF NOT EXISTS idx_dev_outbox_pending ON dev_outbox (sent_at, next_retry_at);

-- ----------------------------------------------------------------------------
-- dev_audit_log 审计
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_audit_log (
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
    is_deleted    smallint     DEFAULT 0,
    CONSTRAINT pk_dev_audit_log PRIMARY KEY (id)
);
COMMENT ON TABLE dev_audit_log IS '操作审计表，只追加';
CREATE INDEX IF NOT EXISTS idx_dev_audit_log_created ON dev_audit_log (create_time DESC);
CREATE INDEX IF NOT EXISTS idx_dev_audit_log_target ON dev_audit_log (target, target_id);

-- ----------------------------------------------------------------------------
-- dev_ai_analysis 失败归因
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_ai_analysis (
    id           bigint        NOT NULL,
    run_id       bigint        NOT NULL,
    stage_key    varchar(64),
    category     smallint      NOT NULL DEFAULT 9,
    conclusion   varchar(1000),
    evidence     text,
    suggestion   text,
    confidence   numeric(5,2),
    raw_response text,
    status       smallint      NOT NULL DEFAULT 0,
    feedback     smallint,
    feedback_user bigint,
    create_user  bigint,
    create_time  timestamp(0),
    update_user  bigint,
    update_time  timestamp(0),
    is_deleted   smallint      DEFAULT 0,
    CONSTRAINT pk_dev_ai_analysis PRIMARY KEY (id)
);
COMMENT ON TABLE dev_ai_analysis IS 'AI失败归因表';
COMMENT ON COLUMN dev_ai_analysis.status IS '状态 0=待分析 1=成功 2=跳过 3=失败';
COMMENT ON COLUMN dev_ai_analysis.feedback IS '反馈 1=有用 2=无用';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_ai_analysis_run ON dev_ai_analysis (run_id) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- dev_stat_daily 统计预聚合
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_stat_daily (
    id              bigint       NOT NULL,
    stat_date       date         NOT NULL,
    app_id          bigint       NOT NULL,
    total           integer      NOT NULL DEFAULT 0,
    success         integer      NOT NULL DEFAULT 0,
    avg_duration    integer      NOT NULL DEFAULT 0,
    p95_duration    integer      NOT NULL DEFAULT 0,
    release_total   integer      NOT NULL DEFAULT 0,
    release_fail    integer      NOT NULL DEFAULT 0,
    rollback        integer      NOT NULL DEFAULT 0,
    create_user     bigint,
    create_time     timestamp(0),
    update_user     bigint,
    update_time     timestamp(0),
    is_deleted      smallint     DEFAULT 0,
    CONSTRAINT pk_dev_stat_daily PRIMARY KEY (id)
);
COMMENT ON TABLE dev_stat_daily IS '每日统计预聚合表';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_stat_daily ON dev_stat_daily (stat_date, app_id) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- 二期表（M12 任务市场）：一期只建表与官方插件标记，界面不做
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dev_plugin (
    id          bigint       NOT NULL,
    code        varchar(64)  NOT NULL,
    name        varchar(64)  NOT NULL,
    scope       varchar(16)  NOT NULL DEFAULT 'OFFICIAL',
    official    smallint     NOT NULL DEFAULT 1,
    status      smallint     NOT NULL DEFAULT 1,
    description varchar(500),
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint     DEFAULT 0,
    CONSTRAINT pk_dev_plugin PRIMARY KEY (id)
);
COMMENT ON TABLE dev_plugin IS '插件表（二期）';

CREATE TABLE IF NOT EXISTS dev_plugin_version (
    id           bigint      NOT NULL,
    plugin_id    bigint      NOT NULL,
    version      varchar(32) NOT NULL,
    param_schema jsonb,
    image        varchar(255),
    remark       varchar(255),
    create_user  bigint,
    create_time  timestamp(0),
    update_user  bigint,
    update_time  timestamp(0),
    is_deleted   smallint    DEFAULT 0,
    CONSTRAINT pk_dev_plugin_version PRIMARY KEY (id)
);
COMMENT ON TABLE dev_plugin_version IS '插件版本表（二期）';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_plugin_version ON dev_plugin_version (plugin_id, version) WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS dev_plugin_grant (
    id          bigint      NOT NULL,
    plugin_id   bigint      NOT NULL,
    project_id  bigint      NOT NULL,
    create_user bigint,
    create_time timestamp(0),
    update_user bigint,
    update_time timestamp(0),
    is_deleted  smallint    DEFAULT 0,
    CONSTRAINT pk_dev_plugin_grant PRIMARY KEY (id)
);
COMMENT ON TABLE dev_plugin_grant IS '插件授权表（二期）';
CREATE UNIQUE INDEX IF NOT EXISTS uk_dev_plugin_grant ON dev_plugin_grant (plugin_id, project_id) WHERE is_deleted = 0;

-- ----------------------------------------------------------------------------
-- 初始化项目与默认环境（可按需调整）
-- ----------------------------------------------------------------------------
INSERT INTO dev_project (id, code, name, description, max_concurrency, max_artifact_mb)
VALUES (1, 'default', '默认项目', '平台默认项目', 5, 1024)
ON CONFLICT (id) DO NOTHING;
