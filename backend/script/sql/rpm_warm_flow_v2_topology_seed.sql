-- =============================================================================
-- RPM 科研六条 Warm-Flow v2 拓扑种子（升版发布，不破坏 v1 在途实例）
-- 目标拓扑：
--   start → submit → skip_leader_gw(SERIAL)
--     ├─ skipDeptLeader=0 → dept_leader → admin_approve → end
--     └─ skipDeptLeader=1 → admin_approve → end
--   REJECT: dept_leader/admin_approve → submit
-- 办理人：
--   dept_leader = #{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}
--   admin_approve = role:2003
-- 变量约定（发起时写入）：undertakingDeptId, skipDeptLeader('0'|'1')
-- 分管领导：库中无院领导角色，本版不做第三级（终止也两级）
-- 幂等：v2 definition 已存在则跳过插入；执行末尾统一：旧版取消发布、v2 发布
-- 生成时间：2026-07-16T11:52:17
-- =============================================================================

-- ----- rpm_project_approval v2 (old v1 id=2041010000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042010000000000001, 'rpm_project_approval', '科研项目立项审批', 'CLASSICS', NULL, '2', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042010000000000010, 0, 2042010000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042010000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042010000000000011, 1, 2042010000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042010000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042010000000000012, 3, 2042010000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042010000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042010000000000013, 1, 2042010000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042010000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042010000000000014, 1, 2042010000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042010000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042010000000000015, 2, 2042010000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042010000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000020, 2042010000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000021, 2042010000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000022, 2042010000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000023, 2042010000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000024, 2042010000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000025, 2042010000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000026, 2042010000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042010000000000027, 2042010000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042010000000000027);

-- ----- rpm_project_status_request v2 (old v1 id=2041020000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042020000000000001, 'rpm_project_status_request', '科研项目状态变更申请', 'CLASSICS', NULL, '2', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042020000000000010, 0, 2042020000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042020000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042020000000000011, 1, 2042020000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042020000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042020000000000012, 3, 2042020000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042020000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042020000000000013, 1, 2042020000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042020000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042020000000000014, 1, 2042020000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042020000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042020000000000015, 2, 2042020000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042020000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000020, 2042020000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000021, 2042020000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000022, 2042020000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000023, 2042020000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000024, 2042020000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000025, 2042020000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000026, 2042020000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042020000000000027, 2042020000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042020000000000027);

-- ----- rpm_project_change v2 (old v1 id=2041030000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042030000000000001, 'rpm_project_change', '科研项目字段变更申请', 'CLASSICS', NULL, '2', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042030000000000010, 0, 2042030000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042030000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042030000000000011, 1, 2042030000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042030000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042030000000000012, 3, 2042030000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042030000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042030000000000013, 1, 2042030000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042030000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042030000000000014, 1, 2042030000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042030000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042030000000000015, 2, 2042030000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042030000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000020, 2042030000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000021, 2042030000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000022, 2042030000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000023, 2042030000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000024, 2042030000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000025, 2042030000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000026, 2042030000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042030000000000027, 2042030000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042030000000000027);

-- ----- rpm_project_acceptance v2 (old v1 id=2041040000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042040000000000001, 'rpm_project_acceptance', '科研项目验收评审申请', 'CLASSICS', NULL, '2', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042040000000000010, 0, 2042040000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042040000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042040000000000011, 1, 2042040000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042040000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042040000000000012, 3, 2042040000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042040000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042040000000000013, 1, 2042040000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042040000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042040000000000014, 1, 2042040000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042040000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042040000000000015, 2, 2042040000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042040000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000020, 2042040000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000021, 2042040000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000022, 2042040000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000023, 2042040000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000024, 2042040000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000025, 2042040000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000026, 2042040000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042040000000000027, 2042040000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042040000000000027);

-- ----- rpm_collection_submit v2 (old v1 id=2041050000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042050000000000001, 'rpm_collection_submit', '科研项目归集报批', 'CLASSICS', NULL, '2', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042050000000000010, 0, 2042050000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042050000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042050000000000011, 1, 2042050000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042050000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042050000000000012, 3, 2042050000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042050000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042050000000000013, 1, 2042050000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042050000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042050000000000014, 1, 2042050000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042050000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042050000000000015, 2, 2042050000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042050000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000020, 2042050000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000021, 2042050000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000022, 2042050000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000023, 2042050000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000024, 2042050000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000025, 2042050000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000026, 2042050000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042050000000000027, 2042050000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042050000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042050000000000027);

-- ----- rpm_project_terminate v2 (old v1 id=2041060000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042060000000000001, 'rpm_project_terminate', '科研项目终止申请', 'CLASSICS', NULL, '2', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042060000000000010, 0, 2042060000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042060000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042060000000000011, 1, 2042060000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042060000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042060000000000012, 3, 2042060000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042060000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042060000000000013, 1, 2042060000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042060000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042060000000000014, 1, 2042060000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042060000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042060000000000015, 2, 2042060000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042060000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000020, 2042060000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000021, 2042060000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000022, 2042060000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000023, 2042060000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000024, 2042060000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000025, 2042060000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000026, 2042060000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042060000000000027, 2042060000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042060000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042060000000000027);

-- ----- publish switch: unpublish other versions, publish v2 -----
UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_project_approval'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042010000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042010000000000001;

UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_project_status_request'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042020000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042020000000000001;

UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_project_change'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042030000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042030000000000001;

UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_project_acceptance'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042040000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042040000000000001;

UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_collection_submit'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042050000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042050000000000001;

UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_project_terminate'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042060000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042060000000000001;


-- 验证：
-- SELECT flow_code, id, version, is_publish, del_flag, flow_name
-- FROM flow_definition WHERE flow_code LIKE 'rpm_%' ORDER BY flow_code, version;
