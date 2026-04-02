SELECT menu_id, menu_name, perms FROM sys_menu WHERE perms = 'rpm:project:submitClosure';
SELECT r.role_id, r.role_key, m.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id JOIN sys_menu m ON m.menu_id = rm.menu_id WHERE m.perms = 'rpm:project:submitClosure' ORDER BY r.role_id;
