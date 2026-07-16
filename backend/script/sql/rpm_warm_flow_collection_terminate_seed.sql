-- Main DB: collection submit + terminate warm-flow v1 nodes (ASCII, idempotent)
-- 2026-07-16: prefer rpm_warm_flow_v2_topology_seed.sql for published topology (dept leader + admin).

-- rpm_collection_submit nodes (def 2041050000000000001)
INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041050000000000010, 0, 2041050000000000001, 'start', 'start', NULL, '0', '200,200|200,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041050000000000010);

INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041050000000000011, 1, 2041050000000000001, 'submit', 'submit', '', '0', '380,200|380,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041050000000000011);

INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041050000000000012, 1, 2041050000000000001, 'admin_approve', 'admin_approve', 'role:2003', '0', '580,200|580,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041050000000000012);

INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041050000000000013, 2, 2041050000000000001, 'end', 'end', NULL, '0', '780,200|780,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041050000000000013);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041050000000000020, 2041050000000000001, 'start', 0, 'submit', 1, NULL, 'PASS', NULL, '220,200;320,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041050000000000020);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041050000000000021, 2041050000000000001, 'submit', 1, 'admin_approve', 1, NULL, 'PASS', NULL, '420,200;520,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041050000000000021);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041050000000000022, 2041050000000000001, 'admin_approve', 1, 'end', 2, NULL, 'PASS', NULL, '620,200;740,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041050000000000022);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041050000000000023, 2041050000000000001, 'admin_approve', 1, 'submit', 1, NULL, 'REJECT', NULL, '580,160;380,160', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041050000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041050000000000023);

-- rpm_project_terminate nodes (def 2041060000000000001)
INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041060000000000010, 0, 2041060000000000001, 'start', 'start', NULL, '0', '200,200|200,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041060000000000010);

INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041060000000000011, 1, 2041060000000000001, 'submit', 'submit', '', '0', '380,200|380,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041060000000000011);

INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041060000000000012, 1, 2041060000000000001, 'admin_approve', 'admin_approve', 'role:2003', '0', '580,200|580,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041060000000000012);

INSERT INTO flow_node (id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate, any_node_skip, listener_type, listener_path, form_custom, form_path, version, create_time, create_by, update_time, update_by, ext, del_flag, tenant_id)
SELECT 2041060000000000013, 2, 2041060000000000001, 'end', 'end', NULL, '0', '780,200|780,200', NULL, NULL, NULL, 'N', NULL, '1', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = 2041060000000000013);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041060000000000020, 2041060000000000001, 'start', 0, 'submit', 1, NULL, 'PASS', NULL, '220,200;320,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041060000000000020);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041060000000000021, 2041060000000000001, 'submit', 1, 'admin_approve', 1, NULL, 'PASS', NULL, '420,200;520,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041060000000000021);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041060000000000022, 2041060000000000001, 'admin_approve', 1, 'end', 2, NULL, 'PASS', NULL, '620,200;740,200', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041060000000000022);

INSERT INTO flow_skip (id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type, skip_name, skip_type, skip_condition, coordinate, create_time, create_by, update_time, update_by, del_flag, tenant_id)
SELECT 2041060000000000023, 2041060000000000001, 'admin_approve', 1, 'submit', 1, NULL, 'REJECT', NULL, '580,160;380,160', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = 2041060000000000001 AND del_flag = '0') AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = 2041060000000000023);
