-- ============================================================================================
-- 项目成员表 rpm_project_member：申报成员所在部门（多部门协作可见性）
-- 目标库：rpm_research_project（从库）
-- ============================================================================================

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'dept_id'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN dept_id bigint(20) DEFAULT NULL COMMENT ''成员所在部门'' AFTER project_role'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
