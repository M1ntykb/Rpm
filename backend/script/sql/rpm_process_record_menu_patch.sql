-- 过程记录菜单改名 + 独立权限（查看：RPM 业务角色；编辑/导出：仅超级管理员，不绑定 2001~2003）
-- 幂等：可重复执行
-- mysql -h127.0.0.1 -uroot -p --default-character-set=utf8mb4 ry_vue_5.x < rpm_process_record_menu_patch.sql

SET NAMES utf8mb4;

-- 若尚未安装过程记录页，先执行 rpm_project_process_trace_menu_patch.sql

-- 侧栏目录：流程留痕 → 过程记录
UPDATE sys_menu
SET menu_name = '过程记录',
    perms     = 'rpm:processRecord:list',
    remark    = '项目运行期操作时间线（只读聚合）；编辑/导出仅超级管理员'
WHERE menu_id = 1920;

-- 查询按钮
UPDATE sys_menu
SET menu_name = '过程记录查询',
    perms     = 'rpm:processRecord:query'
WHERE menu_id = 1921;

-- 编辑/导出按钮（不写入 sys_role_menu，仅超级管理员 role_id=1 默认可用全部权限）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1922, '过程记录编辑', 1920, 2, '#', '', NULL, 1, 0, 'F', '0', '0', 'rpm:processRecord:edit', '#', 103, 1, NOW(), NULL, NULL, '过程记录导出等管理操作，仅超级管理员'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1922);

-- 业务角色仅绑定 list + query（1922 不绑定）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(2001, 1920), (2001, 1921),
(2002, 1920), (2002, 1921),
(2003, 1920), (2003, 1921);

-- 兼容：按 path 兜底改名（非 1920 环境）
UPDATE sys_menu
SET menu_name = '过程记录',
    perms     = 'rpm:processRecord:list'
WHERE path = 'processTrace'
  AND menu_type = 'C'
  AND menu_id <> 1920
  AND (menu_name LIKE '%留痕%' OR perms = 'rpm:project:list');
