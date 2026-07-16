-- =============================================================================
-- RPM-EPIC-MTWF：多租户 × Warm-Flow 专项巡检（主库只读）
-- 库：ry_vue_5.x（含 sys_tenant、flow_definition、flow_node）
-- =============================================================================

-- 1) 各活跃租户已发布 rpm_* 流程数量
SELECT 'mtwf_tenant_rpm_publish' AS chk,
       t.tenant_id,
       t.company_name,
       COUNT(DISTINCT CASE
           WHEN d.flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')
               AND IFNULL(d.del_flag, '0') = '0'
               AND d.is_publish = 1
               THEN d.flow_code END) AS published_rpm_flow_count
FROM sys_tenant t
         LEFT JOIN flow_definition d ON d.tenant_id = t.tenant_id
WHERE IFNULL(t.del_flag, '0') = '0'
  AND IFNULL(t.status, '0') = '0'
GROUP BY t.tenant_id, t.company_name
ORDER BY t.tenant_id;

-- 2) 节点 tenant_id 与定义不一致（应为 0 行）
SELECT 'mtwf_node_tenant_mismatch' AS chk,
       d.tenant_id  AS def_tenant_id,
       d.flow_code,
       n.node_code,
       n.tenant_id  AS node_tenant_id
FROM flow_node n
         INNER JOIN flow_definition d ON n.definition_id = d.id
WHERE d.flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')
  AND IFNULL(d.del_flag, '0') = '0'
  AND IFNULL(n.del_flag, '0') = '0'
  AND IFNULL(n.tenant_id, '') <> IFNULL(d.tenant_id, '');

-- 3) 机读门禁：每个活跃租户至少 3 条已发布 rpm_* 流程
SELECT 'gate_mtwf_tenant_rpm_flows' AS chk,
       CASE
           WHEN (
               SELECT COUNT(*)
               FROM (
                        SELECT t.tenant_id
                        FROM sys_tenant t
                        WHERE IFNULL(t.del_flag, '0') = '0'
                          AND IFNULL(t.status, '0') = '0'
                          AND (
                            SELECT COUNT(DISTINCT d.flow_code)
                            FROM flow_definition d
                            WHERE d.tenant_id = t.tenant_id
                              AND d.flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')
                              AND IFNULL(d.del_flag, '0') = '0'
                              AND d.is_publish = 1
                        ) < 3
                    ) bad
           ) = 0 THEN 'PASS'
           ELSE 'FAIL'
           END AS result,
       'each active tenant needs >=3 published rpm_* flow definitions' AS detail;

-- 4) 机读门禁：节点 tenant 与定义 tenant 一致
SELECT 'gate_mtwf_node_tenant_match' AS chk,
       CASE
           WHEN (
               SELECT COUNT(*)
               FROM flow_node n
                        INNER JOIN flow_definition d ON n.definition_id = d.id
               WHERE d.flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')
                 AND IFNULL(d.del_flag, '0') = '0'
                 AND IFNULL(n.del_flag, '0') = '0'
                 AND IFNULL(n.tenant_id, '') <> IFNULL(d.tenant_id, '')
           ) = 0 THEN 'PASS'
           ELSE 'FAIL'
           END AS result,
       'flow_node.tenant_id must match flow_definition.tenant_id for rpm_* flows' AS detail;
