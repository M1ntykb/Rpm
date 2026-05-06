-- RPM 课题属性：独立字段 + 字典（幂等）
-- 目标库：rpm_research_project（从库）

SET @col_exists := (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'rpm_project'
    AND column_name = 'subject_attribute'
);
SET @ddl := IF(
  @col_exists = 0,
  'ALTER TABLE rpm_project ADD COLUMN subject_attribute varchar(32) NULL COMMENT ''课题属性：VERTICAL/HORIZONTAL/INTERNAL/OTHER'' AFTER project_category',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO sys_dict_type
(
  dict_id,
  tenant_id,
  dict_name,
  dict_type,
  create_dept,
  create_by,
  create_time,
  update_by,
  update_time,
  remark
)
SELECT
  (SELECT IFNULL(MAX(t.dict_id), 0) + 1 FROM sys_dict_type t),
  '000000',
  '课题属性',
  'rpm_subject_attribute',
  103,
  1,
  SYSDATE(),
  NULL,
  NULL,
  '科研-课题属性'
FROM dual
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_type d WHERE d.dict_type = 'rpm_subject_attribute'
);

SET @base_code := (SELECT IFNULL(MAX(d.dict_code), 0) FROM sys_dict_data d);

INSERT INTO sys_dict_data
(
  dict_code,
  tenant_id,
  dict_sort,
  dict_label,
  dict_value,
  dict_type,
  css_class,
  list_class,
  is_default,
  create_dept,
  create_by,
  create_time,
  update_by,
  update_time,
  remark
)
SELECT
  @base_code + x.dict_sort,
  '000000',
  x.dict_sort,
  x.dict_label,
  x.dict_value,
  'rpm_subject_attribute',
  '',
  x.list_class,
  x.is_default,
  103,
  1,
  SYSDATE(),
  NULL,
  NULL,
  '科研-课题属性'
FROM (
  SELECT 1 AS dict_sort, '纵向项目' AS dict_label, 'VERTICAL' AS dict_value, 'primary' AS list_class, 'Y' AS is_default
  UNION ALL
  SELECT 2, '横向项目', 'HORIZONTAL', 'success', 'N'
  UNION ALL
  SELECT 3, '内部项目', 'INTERNAL', 'warning', 'N'
  UNION ALL
  SELECT 4, '其他', 'OTHER', 'info', 'N'
) x
WHERE NOT EXISTS (
  SELECT 1
  FROM sys_dict_data d
  WHERE d.dict_type = 'rpm_subject_attribute'
    AND d.dict_value = x.dict_value
);
