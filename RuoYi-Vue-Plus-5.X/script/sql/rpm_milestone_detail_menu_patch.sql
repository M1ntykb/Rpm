-- ============================================================================================
-- 项目里程碑「按项目详情」路由（默认不在侧边栏展示，由项目管理等入口跳转并带 projectId）
-- 执行库：ry_vue_5.x
-- 权限：与里程碑列表一致，使用 rpm:milestone:list
-- ============================================================================================

-- menu_id 勿与审批补丁冲突：曾用 1780 与 rpm_approval_menu_patch 撞号
INSERT IGNORE INTO sys_menu VALUES
(1875, '项目里程碑详情', 1700, 10, 'milestoneDetail', 'rpm/project/milestone/detail/index', '', 1, 0, 'C', '1', '0', 'rpm:milestone:list', 'reading', 103, 1, sysdate(), NULL, NULL, '按项目查看里程碑记录与结题申请入口');

-- 须绑定角色，否则动态路由不包含该页，项目管理「进度里程碑」等跳转会 404（若贵司 role_id 不同请改）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(2001, 1875), (2002, 1875), (2003, 1875);
