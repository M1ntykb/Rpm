-- =====================================================================
-- 科研专员(role_id=2001 / rpm_specialist) 数据权限修复脚本（远程 base_hk_project_v2 @172.16.17.102）
-- 2026-07-16
-- 与本机脚本同源；远程 sys_role 表位于 base_hk_project_v2 库。
-- 根因与修复策略详见 docs/superpowers/sql/2026-07-16-rpm-specialist-data-scope-fix-local.sql
-- 摘要：
--   sys_role.data_scope=5(SELF) => 查询条件 leader_user_id=当前用户id
--   科研专员看不到本部门其他同事申报/承担的项目，首页统计与列表全 0。
--   改为 6(DEPT_AND_CHILD_OR_SELF)：本部门及以下承担的项目 + 自己负责的所有项目。
-- 多组织 deptIds 并集已在 DataScopeType.DEPPT_AND_CHILD_OR_SELF 模板与
--   SysDataScopeServiceImpl.getDeptAndChildByIds 中生效。
-- =====================================================================

USE base_hk_project_v2;

-- 1) 修复前快照
SELECT role_id, role_name, role_key, data_scope
FROM sys_role
WHERE role_id = 2001;

-- 2) 将科研专员数据权限改为「本部门及以下 或 本人」
UPDATE sys_role
SET data_scope = '6'
WHERE role_id = 2001;

-- 3) 修复后核对
SELECT role_id, role_name, role_key, data_scope,
       CASE data_scope
         WHEN '1' THEN 'ALL 全部'
         WHEN '2' THEN 'CUSTOM 自定义'
         WHEN '3' THEN 'DEPT 本部门'
         WHEN '4' THEN 'DEPT_AND_CHILD 本部门及以下'
         WHEN '5' THEN 'SELF 仅本人'
         WHEN '6' THEN 'DEPT_AND_CHILD_OR_SELF 本部门及以下或本人'
         ELSE '未知' END AS data_scope_desc
FROM sys_role
WHERE role_id = 2001;

-- 4) 科研专员需重新登录生效（sa-token 会话在登录时加载角色 data_scope）。

-- 5) 数据自检：科研专员(user_name=rpm_specialist, user_id=2001) 的主+兼职部门
SELECT u.user_id, u.user_name, u.dept_id, u.dept_ids
FROM sys_user u
WHERE u.user_id = 2001;
