-- 用户多组织隶属：建表 + 存量迁移（幂等）
-- 库：主库（本机 ry_vue_5.x / 远程 base_hk_project_v2）
-- 本机与远程必须执行同一脚本，勿分叉修改

CREATE TABLE IF NOT EXISTS sys_user_dept (
  user_id     bigint(20)   NOT NULL COMMENT '用户ID',
  dept_id     bigint(20)   NOT NULL COMMENT '部门/组织ID',
  is_primary  char(1)      NOT NULL DEFAULT 'N' COMMENT '是否主组织（Y/N）',
  is_leader   char(1)      NOT NULL DEFAULT 'N' COMMENT '是否组织负责人（Y/N）',
  order_num   int(4)                DEFAULT 0 COMMENT '显示顺序',
  tenant_id   varchar(20)           DEFAULT '000000' COMMENT '租户编号',
  create_by   bigint(20)            DEFAULT NULL COMMENT '创建者',
  create_time datetime              DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (user_id, dept_id),
  KEY idx_sys_user_dept_dept (dept_id),
  KEY idx_sys_user_dept_primary (user_id, is_primary)
) ENGINE=InnoDB COMMENT='用户与组织关联表';

-- 存量：有主组织的用户写入一条主隶属；若为 sys_dept.leader 则标记 is_leader
INSERT INTO sys_user_dept (
  user_id, dept_id, is_primary, is_leader, order_num, tenant_id, create_by, create_time
)
SELECT
  u.user_id,
  u.dept_id,
  'Y',
  CASE WHEN d.leader IS NOT NULL AND d.leader = u.user_id THEN 'Y' ELSE 'N' END,
  0,
  IFNULL(NULLIF(u.tenant_id, ''), '000000'),
  u.create_by,
  NOW()
FROM sys_user u
LEFT JOIN sys_dept d ON d.dept_id = u.dept_id AND IFNULL(d.del_flag, '0') = '0'
WHERE u.dept_id IS NOT NULL
  AND IFNULL(u.del_flag, '0') = '0'
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_dept ud
    WHERE ud.user_id = u.user_id AND ud.dept_id = u.dept_id
  );
