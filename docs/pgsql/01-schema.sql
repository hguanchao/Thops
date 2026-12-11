-- ----------------------------------------------------------------------------
-- Thops 系统管理域表结构（PostgreSQL 16）
-- 由 DevOps 项目 MySQL DDL 转换，只保留 sys_* 表
--
-- 转换约定：
--   1. tinyint / tinyint(1)  -> smallint        （无 boolean，与实体 Integer 对齐）
--   2. int                   -> integer
--   3. datetime              -> timestamp(0)    （不带时区，与 Java LocalDateTime 对齐）
--   4. date                  -> date
--   5. bigint 主键           -> bigint          （雪花 ID 由应用生成，不用 identity）
--   6. tenant_id             -> 保留列，默认 '000000'（不做多租户，插入不再强制传值）
--   7. 表/列注释             -> COMMENT ON
--   8. 三张关联表原 MySQL 无主键 -> 补复合主键，避免重复行
--
-- 使用方式：
--   createdb -E UTF8 thops
--   psql -d thops -f 01-schema.sql
-- ----------------------------------------------------------------------------

SET client_encoding = 'UTF8';
SET TIME ZONE 'Asia/Shanghai';
SET search_path TO public;

-- ----------------------------------------------------------------------------
-- sys_config 系统配置表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_dept 部门表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_dict 字典数据表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_menu 菜单权限表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_post 岗位信息表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_region 区域表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_role 角色信息表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_role_menu 角色和菜单关联表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_role_dept 角色和部门关联表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_tenant 租户表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_user 用户信息表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- sys_user_role 用户和角色关联表
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- 常用查询索引（列表、树、登录后权限装载）
-- ----------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_sys_config_code ON sys_config (code);
CREATE INDEX IF NOT EXISTS idx_sys_config_tenant_id ON sys_config (tenant_id);

CREATE INDEX IF NOT EXISTS idx_sys_dept_parent_sort ON sys_dept (parent_id, sort);
CREATE INDEX IF NOT EXISTS idx_sys_dept_code ON sys_dept (code);

CREATE INDEX IF NOT EXISTS idx_sys_dict_code ON sys_dict (code);
CREATE INDEX IF NOT EXISTS idx_sys_dict_parent_sort ON sys_dict (parent_id, sort);

CREATE INDEX IF NOT EXISTS idx_sys_menu_parent_sort ON sys_menu (parent_id, sort);

CREATE INDEX IF NOT EXISTS idx_sys_post_code ON sys_post (code);

CREATE INDEX IF NOT EXISTS idx_sys_role_code ON sys_role (code);
CREATE INDEX IF NOT EXISTS idx_sys_role_status ON sys_role (status);

CREATE INDEX IF NOT EXISTS idx_sys_user_dept_id ON sys_user (dept_id);
CREATE INDEX IF NOT EXISTS idx_sys_user_status ON sys_user (status);

CREATE INDEX IF NOT EXISTS idx_sys_tenant_code ON sys_tenant (code);
