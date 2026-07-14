-- 将管理租户（000000）企业名称更新为华北地质勘查局五一七大队
-- 执行库：master（如 base_hk_project_v2 / ry_vue_5.x）
-- 执行后需清理 Redis：global:sys_tenant 相关缓存（或重启 ruoyi-admin）

UPDATE sys_tenant
SET company_name = '华北地质勘查局五一七大队',
    update_time = NOW()
WHERE tenant_id = '000000'
  AND del_flag = '0';
