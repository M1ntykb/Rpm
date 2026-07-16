INSERT IGNORE INTO sys_menu VALUES
(1935, '项目终止', 1701, 9, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:submitTerminate', '#', 103, 1, sysdate(), NULL, NULL, '在研项目主动终止');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1935 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2002, 1935 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2003, 1935 FROM DUAL;
