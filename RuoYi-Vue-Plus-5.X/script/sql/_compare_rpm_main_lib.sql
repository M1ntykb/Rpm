-- 主库 RPM 相关对象概览（用于库间对比，不含密码）
SELECT 'dict_type' AS section, CAST(dict_id AS CHAR) AS k, dict_type AS v1, dict_name AS v2 FROM sys_dict_type WHERE dict_type LIKE 'rpm_%' ORDER BY dict_id;
SELECT 'dict_data_count' AS section, dict_type AS k, CAST(COUNT(*) AS CHAR) AS v1, '' AS v2 FROM sys_dict_data WHERE dict_type LIKE 'rpm_%' GROUP BY dict_type ORDER BY dict_type;
SELECT 'menu_rpm' AS section, CAST(menu_id AS CHAR) AS k, IFNULL(perms,'') AS v1, menu_name AS v2 FROM sys_menu WHERE (menu_id BETWEEN 1700 AND 1999 OR perms LIKE 'rpm:%' OR path LIKE 'rpm%') ORDER BY menu_id;
SELECT 'submitClosure_menu' AS section, CAST(menu_id AS CHAR) AS k, perms AS v1, menu_name AS v2 FROM sys_menu WHERE perms = 'rpm:project:submitClosure';
SELECT 'milestone_detail_menu' AS section, CAST(menu_id AS CHAR) AS k, perms AS v1, path AS v2 FROM sys_menu WHERE path = 'milestoneDetail';
