-- ============================================================================================
-- 项目成员表 rpm_project_member：扩展申报表「主要成员」字段，user_id 可空，去掉 (project_id,user_id) 唯一约束
-- 前置：已执行 rpm_research_project.sql 中的 rpm_project_member 旧版建表
-- ============================================================================================

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND index_name = 'uk_rpm_member_proj_user'
    ),
    'ALTER TABLE rpm_project_member DROP INDEX uk_rpm_member_proj_user',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'user_id'
          AND is_nullable = 'NO'
    ),
    'ALTER TABLE rpm_project_member MODIFY user_id bigint(20) NULL COMMENT ''成员用户ID（申报表手工填写时可空）''',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'member_name'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN member_name varchar(64) DEFAULT NULL COMMENT ''姓名（申报表）'' AFTER project_id'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'gender'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN gender varchar(8) DEFAULT NULL COMMENT ''性别'' AFTER member_name'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'age'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN age int(11) DEFAULT NULL COMMENT ''年龄'' AFTER gender'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'education'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN education varchar(64) DEFAULT NULL COMMENT ''学历'' AFTER age'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'major'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN major varchar(128) DEFAULT NULL COMMENT ''专业'' AFTER education'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'member_title'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN member_title varchar(64) DEFAULT NULL COMMENT ''职称'' AFTER major'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'member_position'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN member_position varchar(64) DEFAULT NULL COMMENT ''职务'' AFTER member_title'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'project_role'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_member ADD COLUMN project_role varchar(500) DEFAULT NULL COMMENT ''在项目中作用'' AFTER member_position'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_member'
          AND column_name = 'member_role'
    ),
    'ALTER TABLE rpm_project_member MODIFY member_role varchar(32) NOT NULL DEFAULT ''DECL'' COMMENT ''成员角色（DECL申报表行/LEADER/CORE等）''',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
