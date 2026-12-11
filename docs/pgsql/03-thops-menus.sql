-- ----------------------------------------------------------------------------
-- Thops 菜单与权限码（对应 B3 一期动作）
-- 目录 + 页面菜单 + 按钮权限码，perms 与后端 @PreAuthorize / 前端 can() 一致。
-- 生产库按需调整 id、图标与角色授权。
-- ----------------------------------------------------------------------------
SET client_encoding = 'UTF8';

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
VALUES (970000000000001041, 970000000000000007, 'pageList', 2, NULL, NULL, NULL, 'thops:deployTarget:pageList', 1, 0, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001042, 970000000000000007, 'save', 2, NULL, NULL, NULL, 'thops:deployTarget:save', 1, 0, 1, 1, 6)
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001043, 970000000000000007, 'detail', 2, NULL, NULL, NULL, 'thops:deployTarget:detail', 1, 0, 1, 1, 7)
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001044, 970000000000000007, 'deleted', 2, NULL, NULL, NULL, 'thops:deployTarget:deleted', 1, 0, 1, 1, 8)
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001045, 970000000000000007, 'test', 2, NULL, NULL, NULL, 'thops:deployTarget:test', 1, 0, 1, 1, 9)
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
VALUES (970000000000001049, 970000000000000007, 'pageList', 2, NULL, NULL, NULL, 'thops:appEnv:pageList', 1, 0, 1, 1, 13)
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001050, 970000000000000007, 'save', 2, NULL, NULL, NULL, 'thops:appEnv:save', 1, 0, 1, 1, 14)
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001051, 970000000000000007, 'deleted', 2, NULL, NULL, NULL, 'thops:appEnv:deleted', 1, 0, 1, 1, 15)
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

-- 示例角色：平台管理员（把用户授权到该角色即可获得全部 thops:* 权限）
INSERT INTO sys_role (id, code, name, status, data_scope, sort, remark)
VALUES (970000000000009000, 'thops-admin', 'CI/CD 平台管理员', 1, 1, 20, 'Thops 一期菜单与按钮权限')
ON CONFLICT (id) DO NOTHING;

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
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001049) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001050) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001051) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001052) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001053) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001054) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001055) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001056) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001057) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001058) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001059) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001060) ON CONFLICT (role_id, menu_id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 二期 M12 任务市场
-- ----------------------------------------------------------------------------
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

INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000061) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001061) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001062) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001063) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001064) ON CONFLICT (role_id, menu_id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 规划项：测试管理
-- ----------------------------------------------------------------------------
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000062, 970000000000000000, '测试管理', 1, NULL, '/tests', NULL, 'thops:test:pageList', 1, 0, 1, 1, 11)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001065, 970000000000000062, 'save', 2, NULL, NULL, NULL, 'thops:test:save', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001066, 970000000000000062, 'execute', 2, NULL, NULL, NULL, 'thops:test:execute', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000062) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001065) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001066) ON CONFLICT (role_id, menu_id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 规划项：RAG 知识问答
-- ----------------------------------------------------------------------------
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000000063, 970000000000000000, '知识库', 1, NULL, '/kb', NULL, 'thops:kb:pageList', 1, 0, 1, 1, 12)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001067, 970000000000000063, 'save', 2, NULL, NULL, NULL, 'thops:kb:save', 1, 0, 1, 1, 1)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_menu (id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort)
VALUES (970000000000001068, 970000000000000063, 'ask', 2, NULL, NULL, NULL, 'thops:kb:ask', 1, 0, 1, 1, 2)
ON CONFLICT (id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000000063) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001067) ON CONFLICT (role_id, menu_id) DO NOTHING;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (970000000000009000, 970000000000001068) ON CONFLICT (role_id, menu_id) DO NOTHING;
