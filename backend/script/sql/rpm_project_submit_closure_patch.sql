-- ============================================================================================
-- 在研项目「结题申请」（完结）独立权限 + 菜单按钮 + 角色绑定
-- 执行库：ry_vue_5.x
-- 说明：与后端 RpmProjectController.submitComplete 的 @SaCheckPermission("rpm:project:submitClosure") 对应
-- ============================================================================================

-- 按钮挂在「项目申报」下，排序在正式申报之后（与既有 sys_menu 列顺序保持一致，无 query 列）
-- 注意：menu_id 勿用 1708（部分现网已占用为计划等菜单），固定使用 1795
INSERT IGNORE INTO sys_menu VALUES
(1795, '结题申请', 1701, 7, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:submitClosure', '#', 103, 1, sysdate(), NULL, NULL, '在研项目完结（结题），科研专员/负责人/管理员');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1795 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2002, 1795 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2003, 1795 FROM DUAL;
