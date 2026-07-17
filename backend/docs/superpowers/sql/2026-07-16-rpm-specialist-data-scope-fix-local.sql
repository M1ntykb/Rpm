-- =====================================================================
-- 科研专员(role_id=2001 / rpm_specialist) 数据权限修复脚本（本机 ry_vue_5.x）
-- 2026-07-16
-- 背景：
--   上一轮已放开科研专员菜单/按钮权限(system:user:list/dept:query 等)，
--   但移动端首页「在研项目/结题归档/项目总量」全 0，项目列表也空。
-- 根因（带证据）：
--   1) RpmProjectMapper.selectVoPage / selectVoList 标注 @DataPermission：
--        @DataColumn(key="deptName", value="undertaking_dept_id")
--        @DataColumn(key="userName",  value="leader_user_id")
--      见 ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/mapper/RpmProjectMapper.java
--   2) DataScopeType.SELF(code=5) 的 SQL 模板为
--        "#{#userName} = #{#user.userId}"
--      见 ruoyi-common/ruoyi-common-mybatis/.../enums/DataScopeType.java
--      => 查询条件等价于 leader_user_id = 当前用户id
--   3) 前端「在研项目/结题归档/项目总量」三数字均来自 listProject 接口
--      (/rpm/project/list -> queryPageList -> selectVoPage)
--      见 plus-ui-ts/src/views/rpm/project/manage/index.vue 的 loadInProgress/loadArchived
--   4) 当 sys_role.data_scope='5'(SELF) 时，科研专员只能看到自己作为负责人的项目；
--      本部门其他同事申报、承担的项目一律不可见 => 列表空、统计 0。
--   5) 多组织 deptIds 并集对 SELF 不生效：SELF 模板不引用 deptIds，仅按 leader_user_id 过滤。
-- 修复：
--   将 2001 的 data_scope 由 5(SELF) 改为 6(DEPT_AND_CHILD_OR_SELF)：
--     SQL 模板 = "undertaking_dept_id IN (getDeptAndChildByIds(user.deptIds))
--                 OR leader_user_id = user.userId"
--   => 科研专员可见「主+兼职部门及其子部门承担的项目」+「自己负责的所有项目」。
--   多组织并集已在 DataScopeType.DEPPT_AND_CHILD_OR_SELF 与
--   SysDataScopeServiceImpl.getDeptAndChildByIds 中实现（deptIds 逐个展开后并集）。
-- 注意：本脚本仅改 2001；2002/2003 视业务需要另行评估。
-- =====================================================================

USE `ry_vue_5.x`;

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

-- 4) 缓存清理：data_scope 通过 LoginUser.roles 缓存到 sa-token 会话，
--    科研专员需重新登录生效（无需手动清 Redis，重新登录即重载角色）。
--    如需强制即时生效，可清 sys_role_custom / sys_dept_and_child 缓存（CUSTOM/DEPT 才用）：
--    本次改的是角色行的 data_scope 列，由登录时 SysPermissionService 加载，重新登录即可。

-- 5) 数据自检：科研专员(user_name=rpm_specialist, user_id=2001) 的主+兼职部门
SELECT u.user_id, u.user_name, u.dept_id, u.dept_ids
FROM sys_user u
WHERE u.user_id = 2001;

-- 6) 自检：本部门(含兼职)及子部门承担的项目数（应 > 0）
--    若为 0，说明 rpm_project 在该 tenant 下确实没有承担组织落在科研专员部门及子部门的项目，
--    需进一步核对 rpm_project.undertaking_dept_id 与科研专员 dept_ids。
--    注：此查询在 rpm_research_project 库执行（slave 数据源）
USE rpm_research_project;
SELECT COUNT(*) AS projects_visible_under_specialist_depts
FROM rpm_project p
WHERE p.del_flag = '0'
  AND p.tenant_id = '000000'
  AND (
    p.undertaking_dept_id IN (
      SELECT dept_id FROM `ry_vue_5.x`.sys_dept
      WHERE FIND_IN_SET(dept_id,
        (SELECT GROUP_CONCAT(child.dept_id) FROM `ry_vue_5.x`.sys_dept child
         WHERE child.ancestors LIKE CONCAT('%',(
            SELECT d.dept_id FROM `ry_vue_5.x`.sys_dept d
            WHERE d.dept_id IN (SELECT u.dept_id FROM `ry_vue_5.x`.sys_user u WHERE u.user_id=2001)
            LIMIT 1
         ),'%') OR child.dept_id = (
            SELECT d.dept_id FROM `ry_vue_5.x`.sys_dept d
            WHERE d.dept_id IN (SELECT u.dept_id FROM `ry_vue_5.x`.sys_user u WHERE u.user_id=2001)
            LIMIT 1
         ))
      )
    )
    OR p.leader_user_id = 2001
  );
