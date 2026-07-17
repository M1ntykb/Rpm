-- =============================================================================
-- RPM 预申报 / 结题完结 Warm-Flow 种子（与现网 v2 拓扑一致）
--   start → submit → skip_leader_gw
--     ├─ skipDeptLeader=0 → dept_leader → admin_approve → end
--     └─ skipDeptLeader=1 → admin_approve → end
--   REJECT: dept_leader/admin_approve → submit
-- 办理人：dept_leader=#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}; admin_approve=role:2003
-- 变量：undertakingDeptId, skipDeptLeader('0'|'1')
-- form_path=/workflow/rpmFlow/handle/index
-- 幂等：definition id 已存在则跳过节点/边插入；末尾发布本定义
-- 生成时间：2026-07-16T21:46:05
-- =============================================================================

-- ----- rpm_project_pre_apply (id=2042070000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042070000000000001, 'rpm_project_pre_apply', '科研项目预申报审批', 'CLASSICS', NULL, '1', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042070000000000010, 0, 2042070000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042070000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042070000000000011, 1, 2042070000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042070000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042070000000000012, 3, 2042070000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042070000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042070000000000013, 1, 2042070000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042070000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042070000000000014, 1, 2042070000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042070000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042070000000000015, 2, 2042070000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042070000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000020, 2042070000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000021, 2042070000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000022, 2042070000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000023, 2042070000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000024, 2042070000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000025, 2042070000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000026, 2042070000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042070000000000027, 2042070000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042070000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042070000000000027);

-- ----- rpm_project_closure (id=2042080000000000001) -----
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2042080000000000001, 'rpm_project_closure', '科研项目结题完结审批', 'CLASSICS', NULL, '1', 0, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042080000000000010, 0, 2042080000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042080000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042080000000000011, 1, 2042080000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042080000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042080000000000012, 3, 2042080000000000001, 'skip_leader_gw', '是否跳过组织负责人', NULL, '0', '520,200|520,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042080000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042080000000000013, 1, 2042080000000000001, 'dept_leader', '承担组织负责人审批', '#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}', '0', '700,120|700,120',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042080000000000013);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042080000000000014, 1, 2042080000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '900,200|900,200',
       NULL, NULL, NULL, 'N', '/workflow/rpmFlow/handle/index', '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042080000000000014);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2042080000000000015, 2, 2042080000000000001, 'end', '结束', NULL, '0', '1100,200|1100,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2042080000000000015);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000020, 2042080000000000001, 'start', 0, 'submit', 1,
       NULL, 'PASS', NULL, '220,200;320,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000021, 2042080000000000001, 'submit', 1, 'skip_leader_gw', 3,
       NULL, 'PASS', NULL, '420,200;480,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000022, 2042080000000000001, 'skip_leader_gw', 3, 'dept_leader', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|0', '540,180;640,120',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000023, 2042080000000000001, 'skip_leader_gw', 3, 'admin_approve', 1,
       NULL, 'PASS', 'eq@@skipDeptLeader|1', '540,220;840,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000023);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000024, 2042080000000000001, 'dept_leader', 1, 'admin_approve', 1,
       NULL, 'PASS', NULL, '760,120;860,180',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000024);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000025, 2042080000000000001, 'admin_approve', 1, 'end', 2,
       NULL, 'PASS', NULL, '960,200;1060,200',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000025);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000026, 2042080000000000001, 'dept_leader', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '700,80;380,80',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000026);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2042080000000000027, 2042080000000000001, 'admin_approve', 1, 'submit', 1,
       NULL, 'REJECT', NULL, '900,240;380,240',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2042080000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2042080000000000027);

-- ----- publish: unpublish other versions of these codes, publish seed defs -----
UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_project_pre_apply'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042070000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042070000000000001;

UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = 'rpm_project_closure'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> 2042080000000000001
  AND is_publish = 1;

UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = 2042080000000000001;


-- 验证：
-- SELECT flow_code, id, version, is_publish, flow_name
-- FROM flow_definition
-- WHERE flow_code IN ('rpm_project_pre_apply','rpm_project_closure')
-- ORDER BY flow_code;
