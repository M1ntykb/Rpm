-- RPM 子表数据权限字段冗余（与 rpm_project.undertaking_dept_id / leader_user_id 对齐）
-- 依据：docs/rpm_role_permission_matrix.md（科研专员：本人/本部门项目）
-- 目标库：rpm_research_project（从库）
-- 执行：mysql SOURCE 本文件（或客户端执行），可重复执行前请先确认列是否已存在

SET NAMES utf8mb4;

-- 1) rpm_project_budget
ALTER TABLE rpm_project_budget
    ADD COLUMN undertaking_dept_id bigint(20) DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）' AFTER project_id,
    ADD COLUMN leader_user_id bigint(20) DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）' AFTER undertaking_dept_id;

-- 若列已存在，上面 ALTER 会失败；已建库可改用：
-- ALTER TABLE rpm_project_budget ADD COLUMN IF NOT EXISTS ...  （MySQL 8.0.12+ 不支持 IF NOT EXISTS 于 ADD COLUMN，需手工跳过）

UPDATE rpm_project_budget b
    INNER JOIN rpm_project p ON b.project_id = p.project_id
SET b.undertaking_dept_id = p.undertaking_dept_id,
    b.leader_user_id      = p.leader_user_id;

-- 2) rpm_project_budget_item
ALTER TABLE rpm_project_budget_item
    ADD COLUMN undertaking_dept_id bigint(20) DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）' AFTER budget_id,
    ADD COLUMN leader_user_id bigint(20) DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）' AFTER undertaking_dept_id;

UPDATE rpm_project_budget_item i
    INNER JOIN rpm_project_budget b ON i.budget_id = b.budget_id
    INNER JOIN rpm_project p ON b.project_id = p.project_id
SET i.undertaking_dept_id = p.undertaking_dept_id,
    i.leader_user_id      = p.leader_user_id;

-- 3) rpm_budget_execution
ALTER TABLE rpm_budget_execution
    ADD COLUMN undertaking_dept_id bigint(20) DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）' AFTER project_id,
    ADD COLUMN leader_user_id bigint(20) DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）' AFTER undertaking_dept_id;

UPDATE rpm_budget_execution e
    INNER JOIN rpm_project p ON e.project_id = p.project_id
SET e.undertaking_dept_id = p.undertaking_dept_id,
    e.leader_user_id      = p.leader_user_id;

-- 4) rpm_project_closure
ALTER TABLE rpm_project_closure
    ADD COLUMN undertaking_dept_id bigint(20) DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）' AFTER project_id,
    ADD COLUMN leader_user_id bigint(20) DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）' AFTER undertaking_dept_id;

UPDATE rpm_project_closure c
    INNER JOIN rpm_project p ON c.project_id = p.project_id
SET c.undertaking_dept_id = p.undertaking_dept_id,
    c.leader_user_id      = p.leader_user_id;

-- 5) rpm_project_change
ALTER TABLE rpm_project_change
    ADD COLUMN undertaking_dept_id bigint(20) DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）' AFTER project_id,
    ADD COLUMN leader_user_id bigint(20) DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）' AFTER undertaking_dept_id;

UPDATE rpm_project_change c
    INNER JOIN rpm_project p ON c.project_id = p.project_id
SET c.undertaking_dept_id = p.undertaking_dept_id,
    c.leader_user_id      = p.leader_user_id;

-- 6) rpm_project_status_request
ALTER TABLE rpm_project_status_request
    ADD COLUMN undertaking_dept_id bigint(20) DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）' AFTER project_id,
    ADD COLUMN leader_user_id bigint(20) DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）' AFTER undertaking_dept_id;

UPDATE rpm_project_status_request r
    INNER JOIN rpm_project p ON r.project_id = p.project_id
SET r.undertaking_dept_id = p.undertaking_dept_id,
    r.leader_user_id      = p.leader_user_id;

-- 7) rpm_project_approval
ALTER TABLE rpm_project_approval
    ADD COLUMN undertaking_dept_id bigint(20) DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）' AFTER project_id,
    ADD COLUMN leader_user_id bigint(20) DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）' AFTER undertaking_dept_id;

UPDATE rpm_project_approval a
    INNER JOIN rpm_project p ON a.project_id = p.project_id
SET a.undertaking_dept_id = p.undertaking_dept_id,
    a.leader_user_id      = p.leader_user_id;
