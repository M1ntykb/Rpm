-- =============================================================================
-- 科技创新工作委员会：角色 + 演示账号 + 组织挂载（主库）
-- 组织锚点：科技创新工作委员会 dept_id = 2077582398139064322
-- 本轮：只建科技委委员/主任，不建队长、党委书记；不改 Warm-Flow 拓扑
-- 幂等：INSERT IGNORE / NOT EXISTS
-- =============================================================================

SET @committee_dept_id := 2077582398139064322;
-- 与演示账号 rpm_specialist / rpm_manager 相同约定密码：123456（各自历史盐值哈希）
SET @pwd_member := '$2a$10$SbmBH7NpHGrtCf.tcNX04ungxqij0xV2Tu7sk2SWxpXLKUgfurHUm';
SET @pwd_director := '$2a$10$eeGSBVHr9/smVShskIIAIuu4hTpo3rkOZvfzL7y.6ZvDHbrTUihuq';

-- ----- 1) 角色 -----
INSERT IGNORE INTO sys_role (
    role_id, tenant_id, role_name, role_key, role_sort, data_scope,
    menu_check_strictly, dept_check_strictly, status, del_flag,
    create_dept, create_by, create_time, update_by, update_time, remark
) VALUES
(2004, '000000', '科技委委员', 'rpm_committee_member', 104, '4', 1, 1, '0', '0',
 103, 1, NOW(), NULL, NULL, '科技创新工作委员会委员：查阅与待办办理（预留流程节点 role:2004）'),
(2005, '000000', '科技委主任', 'rpm_committee_director', 105, '4', 1, 1, '0', '0',
 103, 1, NOW(), NULL, NULL, '科技创新工作委员会主任：委员会审批节点（预留流程节点 role:2005）');

-- 数据范围：自定义(4) 时绑定科技委组织，便于后续按组织扩展
INSERT IGNORE INTO sys_role_dept (role_id, dept_id) VALUES
(2004, @committee_dept_id),
(2005, @committee_dept_id);

-- ----- 2) 菜单权限 -----
-- 委员：科研只读基线 + 我的任务（含待办/已办/抄送/我发起的）+ 审批管理只读
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2004, m.menu_id
FROM sys_menu m
WHERE m.menu_id IN (
     1700, 1850, 1860, 1930, 1780, 1920, 1921,
     11616, 11618, 11619, 11620, 11629, 11632, 11633, 11700, 11850
   )
   OR m.perms IN (
     'rpm:project:list', 'rpm:project:query',
     'rpm:plan:list', 'rpm:plan:query',
     'rpm:milestone:list', 'rpm:milestone:query',
     'rpm:budget:list', 'rpm:budget:query',
     'rpm:budgetExec:list', 'rpm:budgetExec:query',
     'rpm:achievement:list', 'rpm:achievement:query',
     'rpm:statusReq:list', 'rpm:statusReq:query',
     'rpm:changeReq:list', 'rpm:changeReq:query',
     'rpm:acceptance:list', 'rpm:acceptance:query',
     'rpm:terminate:list', 'rpm:terminate:query',
     'rpm:approval:list', 'rpm:approval:query',
     'rpm:processRecord:list', 'rpm:processRecord:query',
     'workflow:task:list', 'workflow:task:start', 'workflow:task:approve',
     'workflow:definition:list', 'workflow:definition:query',
     'system:oss:upload'
   );

-- 主任：继承委员 + 审批管理办理 + 流程监控只读入口（无计划规则写）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2005, rm.menu_id FROM sys_role_menu rm WHERE rm.role_id = 2004;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2005, m.menu_id
FROM sys_menu m
WHERE m.perms IN (
  'rpm:approval:approve',
  'workflow:task:approve',
  'workflow:task:monitor'
)
   OR m.menu_id IN (11630, 11631);

-- ----- 3) 演示用户（主组织=科技委） -----
INSERT IGNORE INTO sys_user (
    user_id, tenant_id, dept_id, user_name, nick_name, user_type,
    email, phonenumber, sex, avatar, password, status, del_flag,
    login_ip, login_date, create_dept, create_by, create_time, update_by, update_time, remark
) VALUES
(2004, '000000', @committee_dept_id, 'rpm_committee_member', '科技委委员', 'sys_user',
 '', '', '0', NULL, @pwd_member, '0', '0',
 '', NULL, 103, 1, NOW(), NULL, NULL, '科技创新工作委员会演示账号（委员）'),
(2005, '000000', @committee_dept_id, 'rpm_committee_director', '科技委主任', 'sys_user',
 '', '', '0', NULL, @pwd_director, '0', '0',
 '', NULL, 103, 1, NOW(), NULL, NULL, '科技创新工作委员会演示账号（主任）');

INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES
(2004, 2004),
(2005, 2005);

-- 多组织隶属：委员普通成员；主任标记为组织负责人
INSERT IGNORE INTO sys_user_dept (
    user_id, dept_id, is_primary, is_leader, order_num, tenant_id, create_by, create_time
) VALUES
(2004, @committee_dept_id, 'Y', 'N', 0, '000000', 1, NOW()),
(2005, @committee_dept_id, 'Y', 'Y', 0, '000000', 1, NOW());

-- 部门 leader 指向主任用户（供 SpEL 组织负责人回退）
UPDATE sys_dept
SET leader = 2005, update_time = NOW()
WHERE dept_id = @committee_dept_id
  AND IFNULL(del_flag, '0') = '0'
  AND (leader IS NULL OR leader = 0 OR leader = 2005);

-- ----- 4) 校验提示 -----
-- SELECT role_id, role_name, role_key FROM sys_role WHERE role_id IN (2004,2005);
-- SELECT user_id, user_name, dept_id FROM sys_user WHERE user_id IN (2004,2005);
-- SELECT * FROM sys_user_dept WHERE dept_id = 2077582398139064322;
