-- =============================================================================
-- 阶段一 RoleHttpSmoke 环境修复补丁（幂等）
-- 目标：
--   1) 提供不冲突的三类 HTTP 冒烟账号（避免 selectOne 命中重复 user_name）
--   2) 在从库补齐 sys_role_dept（避免 rpm_manager 数据权限查询报表缺失）
--
-- 执行说明：
--   - 本脚本需分别在主库 ry_vue_5.x 与从库 rpm_research_project 执行对应段落
--   - 账号默认口令：admin123（哈希与历史 smoke 种子一致）
-- =============================================================================

-- -----------------------------------------------------------------------------
-- A. 主库（ry_vue_5.x）执行：创建唯一 smoke 账号并绑定科研角色
-- -----------------------------------------------------------------------------
-- admin123 -> $2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2
INSERT IGNORE INTO sys_user (user_id, tenant_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, login_ip, login_date, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
    (2000111, '000000', 103, 'rpm_specialist_u1', 'RPM smoke专员u1', 'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), NULL, NULL, 'rpm phase1 http smoke env fix'),
    (2000112, '000000', 103, 'rpm_manager_u1', 'RPM smoke负责人u1', 'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), NULL, NULL, 'rpm phase1 http smoke env fix'),
    (2000113, '000000', 103, 'rpm_admin_u1', 'RPM smoke管理员u1', 'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), NULL, NULL, 'rpm phase1 http smoke env fix');

INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES
    (2000111, 2001),
    (2000112, 2002),
    (2000113, 2003);

-- -----------------------------------------------------------------------------
-- B. 从库（rpm_research_project）执行：补齐 sys_role_dept 与科研角色映射
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role_dept (
    role_id BIGINT NOT NULL COMMENT '角色ID',
    dept_id BIGINT NOT NULL COMMENT '部门ID',
    PRIMARY KEY (role_id, dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色和部门关联表';

INSERT IGNORE INTO sys_role_dept(role_id, dept_id) VALUES
    (2001, 103),
    (2002, 103),
    (2003, 103);

-- -----------------------------------------------------------------------------
-- C. 建议联调命令（PowerShell）
-- -----------------------------------------------------------------------------
-- $env:RPM_SMOKE_USER_SPECIALIST='rpm_specialist_u1'
-- $env:RPM_SMOKE_USER_MANAGER='rpm_manager_u1'
-- $env:RPM_SMOKE_USER_ADMIN='rpm_admin_u1'
-- $env:RPM_SMOKE_PWD='admin123'
-- .\script\shell\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke -RoleHttpSmoke -MainInspection
