-- ============================================================================================
-- 科研模块 Warm-Flow 流程定义种子 v1（主库 ry_vue_5.x，与 workflow 模块同一数据源）
-- 流程编码：rpm_project_approval、rpm_project_status_request、rpm_project_change、rpm_project_acceptance
-- 前置：已执行 ry_workflow.sql / warm-flow 表结构
-- 说明：
--   - 若 tenant 下已存在同 flow_code 的流程定义（任意版本/发布状态），整段跳过，避免与流程设计器冲突。
--   - 中间节点 permission_flag 使用 role:2003（种子角色「科研管理员」ID；若不一致请改 SQL）。
--   - 2026-07-16：业务拓扑已升至 v2（组织负责人 + 科研管理员 + 跳过网关）。
--     新环境请在本文件后执行 rpm_warm_flow_v2_topology_seed.sql（或 docs/superpowers/sql 同名文件）。
-- ============================================================================================

-- 立项审批
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2041010000000000001, 'rpm_project_approval', '科研项目立项审批', 'CLASSICS', NULL, '1', 1, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM flow_definition WHERE tenant_id = '000000' AND del_flag = '0' AND flow_code = 'rpm_project_approval'
);

-- 状态变更申请
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2041020000000000001, 'rpm_project_status_request', '科研项目状态变更申请', 'CLASSICS', NULL, '1', 1, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM flow_definition WHERE tenant_id = '000000' AND del_flag = '0' AND flow_code = 'rpm_project_status_request'
);

-- 节点：rpm_project_approval
INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041010000000000010, 0, 2041010000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041010000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041010000000000011, 1, 2041010000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041010000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041010000000000012, 1, 2041010000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '580,200|580,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041010000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041010000000000013, 2, 2041010000000000001, 'end', '结束', NULL, '0', '780,200|780,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041010000000000013);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041010000000000020, 2041010000000000001, 'start', 0, 'submit', 1, NULL, 'PASS', NULL, '220,200;320,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041010000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041010000000000021, 2041010000000000001, 'submit', 1, 'admin_approve', 1, NULL, 'PASS', NULL, '420,200;520,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041010000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041010000000000022, 2041010000000000001, 'admin_approve', 1, 'end', 2, NULL, 'PASS', NULL, '620,200;740,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041010000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041010000000000023, 2041010000000000001, 'admin_approve', 1, 'submit', 1, NULL, 'REJECT', NULL, '580,160;380,160', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041010000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041010000000000023);

-- 节点：rpm_project_status_request
INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041020000000000010, 0, 2041020000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041020000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041020000000000011, 1, 2041020000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041020000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041020000000000012, 1, 2041020000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '580,200|580,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041020000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041020000000000013, 2, 2041020000000000001, 'end', '结束', NULL, '0', '780,200|780,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041020000000000013);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041020000000000020, 2041020000000000001, 'start', 0, 'submit', 1, NULL, 'PASS', NULL, '220,200;320,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041020000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041020000000000021, 2041020000000000001, 'submit', 1, 'admin_approve', 1, NULL, 'PASS', NULL, '420,200;520,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041020000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041020000000000022, 2041020000000000001, 'admin_approve', 1, 'end', 2, NULL, 'PASS', NULL, '620,200;740,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041020000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041020000000000023, 2041020000000000001, 'admin_approve', 1, 'submit', 1, NULL, 'REJECT', NULL, '580,160;380,160', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041020000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041020000000000023);

-- 验收评审申请
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2041040000000000001, 'rpm_project_acceptance', '科研项目验收评审申请', 'CLASSICS', NULL, '1', 1, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM flow_definition WHERE tenant_id = '000000' AND del_flag = '0' AND flow_code = 'rpm_project_acceptance'
);

-- 项目字段变更申请（与 RpmProjectChangeWorkflowHandler.FLOW_CODE 一致）
INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    2041030000000000001, 'rpm_project_change', '科研项目字段变更申请', 'CLASSICS', NULL, '1', 1, 'N', NULL,
    1, NULL, NULL, '{"autoPass":false}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM flow_definition WHERE tenant_id = '000000' AND del_flag = '0' AND flow_code = 'rpm_project_change'
);

-- 节点：rpm_project_acceptance
INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041040000000000010, 0, 2041040000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041040000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041040000000000011, 1, 2041040000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041040000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041040000000000012, 1, 2041040000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '580,200|580,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041040000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041040000000000013, 2, 2041040000000000001, 'end', '结束', NULL, '0', '780,200|780,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041040000000000013);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041040000000000020, 2041040000000000001, 'start', 0, 'submit', 1, NULL, 'PASS', NULL, '220,200;320,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041040000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041040000000000021, 2041040000000000001, 'submit', 1, 'admin_approve', 1, NULL, 'PASS', NULL, '420,200;520,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041040000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041040000000000022, 2041040000000000001, 'admin_approve', 1, 'end', 2, NULL, 'PASS', NULL, '620,200;740,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041040000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041040000000000023, 2041040000000000001, 'admin_approve', 1, 'submit', 1, NULL, 'REJECT', NULL, '580,160;380,160', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041040000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041040000000000023);

-- 节点：rpm_project_change
INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041030000000000010, 0, 2041030000000000001, 'start', '开始', NULL, '0', '200,200|200,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041030000000000010);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041030000000000011, 1, 2041030000000000001, 'submit', '申请人提交', '', '0', '380,200|380,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041030000000000011);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041030000000000012, 1, 2041030000000000001, 'admin_approve', '科研管理员审批', 'role:2003', '0', '580,200|580,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041030000000000012);

INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT 2041030000000000013, 2, 2041030000000000001, 'end', '结束', NULL, '0', '780,200|780,200',
       NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041030000000000013);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041030000000000020, 2041030000000000001, 'start', 0, 'submit', 1, NULL, 'PASS', NULL, '220,200;320,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041030000000000020);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041030000000000021, 2041030000000000001, 'submit', 1, 'admin_approve', 1, NULL, 'PASS', NULL, '420,200;520,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041030000000000021);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041030000000000022, 2041030000000000001, 'admin_approve', 1, 'end', 2, NULL, 'PASS', NULL, '620,200;740,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041030000000000022);

INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT 2041030000000000023, 2041030000000000001, 'admin_approve', 1, 'submit', 1, NULL, 'REJECT', NULL, '580,160;380,160', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041030000000000001 AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041030000000000023);
