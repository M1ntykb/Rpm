-- ------------------------------------------------------------
-- RPM 里程碑依赖与提醒提前量（2026-09-02，业务优化 5.4）
-- predecessor_id：前置里程碑（同项目，未完成时禁止标记本里程碑完成）
-- remind_days_before：自定义提醒提前量（逗号分隔天数，如 14,7,1；NULL=默认 7/3/1）
-- ------------------------------------------------------------
ALTER TABLE rpm_project_milestone
    ADD COLUMN predecessor_id      bigint(20)   DEFAULT NULL COMMENT '前置里程碑ID（同项目，需先完成）' AFTER milestone_status,
    ADD COLUMN remind_days_before  varchar(50)  DEFAULT NULL COMMENT '提醒提前量天数（逗号分隔，空=默认7/3/1）' AFTER predecessor_id,
    ADD KEY idx_rpm_milestone_predecessor (predecessor_id);
