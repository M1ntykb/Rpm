-- =============================================================================
-- 阶段一角色 HTTP 冒烟：三类科研测试账号（与回归文档命名一致）
-- 库：主库 ry_vue_5.x；密码均为 admin123（BCrypt 与种子 admin 相同哈希，便于本机联调）
-- 幂等：INSERT IGNORE；若 user_id 冲突请改 ID 后执行
-- 执行后请重新登录或清缓存以使权限生效（一般无需）
-- =============================================================================

-- admin123 -> $2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2（与 ry_vue_5.X.sql 默认 admin 一致）
INSERT IGNORE INTO sys_user (user_id, tenant_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, login_ip, login_date, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
    (2000101, '000000', 103, 'rpm_specialist_t', 'RPM smoke 专员', 'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), NULL, NULL, 'rpm phase1 http smoke'),
    (2000102, '000000', 103, 'rpm_manager_t', 'RPM smoke 负责人', 'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), NULL, NULL, 'rpm phase1 http smoke'),
    (2000103, '000000', 103, 'rpm_admin_t', 'RPM smoke 管理员', 'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), NULL, NULL, 'rpm phase1 http smoke');

INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (2000101, 2001);
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (2000102, 2002);
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (2000103, 2003);
