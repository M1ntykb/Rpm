-- ============================================================================================
-- 成果发布门户菜单与权限
-- 执行库：ry_vue_5.x
-- 前置：rpm_project_menu_dict.sql（1700 科研管理）
-- ============================================================================================

INSERT IGNORE INTO sys_menu VALUES
(1845, '成果发布门户', 1700, 14, 'achievementPublish', 'rpm/project/achievementPublish/index', '', 1, 0, 'C', '0', '0', 'rpm:achievementPublish:list', 'guide', 103, 1, sysdate(), NULL, NULL, '已发布成果公开展示（只读）');
INSERT IGNORE INTO sys_menu VALUES
(1846, '门户查询', 1845, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievementPublish:query', '#', 103, 1, sysdate(), NULL, NULL, '');

INSERT IGNORE INTO sys_menu VALUES
(1746, '成果发布', 1740, 6, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievement:publish', '#', 103, 1, sysdate(), NULL, NULL, '将成果发布至门户');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1845 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2002, 1845 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2003, 1845 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1846 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2002, 1846 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2003, 1846 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1746 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2002, 1746 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2003, 1746 FROM DUAL;
