-- Phase C backup REMOTE 20260716_115057
-- database snapshot for rollback reference

-- flow_definition
-- DEF (2041050000000000001, 'rpm_collection_submit', '????????????', '1', 1, '1', '3F3F3F3F3F3F3F3F3F3F3F3F')
UPDATE flow_definition SET flow_name='????????????', del_flag='1', is_publish=1, version='1' WHERE id=2041050000000000001; -- restore hint
-- DEF (2041040000000000001, 'rpm_project_acceptance', '科研项目验收评审申请', '1', 1, '0', 'E7A791E7A094E9A1B9E79BAEE9AA8CE694B6E8AF84E5AEA1E794B3E8AFB7')
UPDATE flow_definition SET flow_name='科研项目验收评审申请', del_flag='0', is_publish=1, version='1' WHERE id=2041040000000000001; -- restore hint
-- DEF (2041060000000000001, 'rpm_project_terminate', 'rpm_project_terminate', '1', 1, '0', '72706D5F70726F6A6563745F7465726D696E617465')
UPDATE flow_definition SET flow_name='rpm_project_terminate', del_flag='0', is_publish=1, version='1' WHERE id=2041060000000000001; -- restore hint

-- flow_node
-- NODE (2041050000000000010, 'rpm_collection_submit', 'start', 0, 'start', None, None, '1')
UPDATE flow_node SET form_path=None, node_name='start', del_flag='1' WHERE id=2041050000000000010; -- restore hint
-- NODE (2041050000000000011, 'rpm_collection_submit', 'submit', 1, 'submit', None, '', '1')
UPDATE flow_node SET form_path=None, node_name='submit', del_flag='1' WHERE id=2041050000000000011; -- restore hint
-- NODE (2041050000000000012, 'rpm_collection_submit', 'admin_approve', 1, 'admin_approve', None, 'role:2003', '1')
UPDATE flow_node SET form_path=None, node_name='admin_approve', del_flag='1' WHERE id=2041050000000000012; -- restore hint
-- NODE (2041050000000000013, 'rpm_collection_submit', 'end', 2, 'end', None, None, '1')
UPDATE flow_node SET form_path=None, node_name='end', del_flag='1' WHERE id=2041050000000000013; -- restore hint
-- NODE (2041040000000000010, 'rpm_project_acceptance', 'start', 0, '开始', None, None, '0')
UPDATE flow_node SET form_path=None, node_name='开始', del_flag='0' WHERE id=2041040000000000010; -- restore hint
-- NODE (2041040000000000011, 'rpm_project_acceptance', 'submit', 1, '申请人提交', None, '', '0')
UPDATE flow_node SET form_path=None, node_name='申请人提交', del_flag='0' WHERE id=2041040000000000011; -- restore hint
-- NODE (2041040000000000012, 'rpm_project_acceptance', 'admin_approve', 1, '科研管理员审批', None, 'role:2003', '0')
UPDATE flow_node SET form_path=None, node_name='科研管理员审批', del_flag='0' WHERE id=2041040000000000012; -- restore hint
-- NODE (2041040000000000013, 'rpm_project_acceptance', 'end', 2, '结束', None, None, '0')
UPDATE flow_node SET form_path=None, node_name='结束', del_flag='0' WHERE id=2041040000000000013; -- restore hint
-- NODE (2041060000000000010, 'rpm_project_terminate', 'start', 0, 'start', None, None, '0')
UPDATE flow_node SET form_path=None, node_name='start', del_flag='0' WHERE id=2041060000000000010; -- restore hint
-- NODE (2041060000000000011, 'rpm_project_terminate', 'submit', 1, 'submit', None, '', '0')
UPDATE flow_node SET form_path=None, node_name='submit', del_flag='0' WHERE id=2041060000000000011; -- restore hint
-- NODE (2041060000000000012, 'rpm_project_terminate', 'admin_approve', 1, 'admin_approve', None, 'role:2003', '0')
UPDATE flow_node SET form_path=None, node_name='admin_approve', del_flag='0' WHERE id=2041060000000000012; -- restore hint
-- NODE (2041060000000000013, 'rpm_project_terminate', 'end', 2, 'end', None, None, '0')
UPDATE flow_node SET form_path=None, node_name='end', del_flag='0' WHERE id=2041060000000000013; -- restore hint

-- flow_skip
-- SKIP (2041050000000000020, 'rpm_collection_submit', 'start', 'submit', 'PASS', '1')
UPDATE flow_skip SET del_flag='1' WHERE id=2041050000000000020; -- restore hint
-- SKIP (2041050000000000021, 'rpm_collection_submit', 'submit', 'admin_approve', 'PASS', '1')
UPDATE flow_skip SET del_flag='1' WHERE id=2041050000000000021; -- restore hint
-- SKIP (2041050000000000022, 'rpm_collection_submit', 'admin_approve', 'end', 'PASS', '1')
UPDATE flow_skip SET del_flag='1' WHERE id=2041050000000000022; -- restore hint
-- SKIP (2041050000000000023, 'rpm_collection_submit', 'admin_approve', 'submit', 'REJECT', '1')
UPDATE flow_skip SET del_flag='1' WHERE id=2041050000000000023; -- restore hint
-- SKIP (2041040000000000020, 'rpm_project_acceptance', 'start', 'submit', 'PASS', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041040000000000020; -- restore hint
-- SKIP (2041040000000000021, 'rpm_project_acceptance', 'submit', 'admin_approve', 'PASS', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041040000000000021; -- restore hint
-- SKIP (2041040000000000022, 'rpm_project_acceptance', 'admin_approve', 'end', 'PASS', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041040000000000022; -- restore hint
-- SKIP (2041040000000000023, 'rpm_project_acceptance', 'admin_approve', 'submit', 'REJECT', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041040000000000023; -- restore hint
-- SKIP (2041060000000000020, 'rpm_project_terminate', 'start', 'submit', 'PASS', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041060000000000020; -- restore hint
-- SKIP (2041060000000000021, 'rpm_project_terminate', 'submit', 'admin_approve', 'PASS', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041060000000000021; -- restore hint
-- SKIP (2041060000000000022, 'rpm_project_terminate', 'admin_approve', 'end', 'PASS', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041060000000000022; -- restore hint
-- SKIP (2041060000000000023, 'rpm_project_terminate', 'admin_approve', 'submit', 'REJECT', '0')
UPDATE flow_skip SET del_flag='0' WHERE id=2041060000000000023; -- restore hint
