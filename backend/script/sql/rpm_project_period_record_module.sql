-- ============================================================================================
-- 月度/阶段填报（概要设计：定期采集进展、设备与人员投入）
-- 从库：rpm_research_project
-- 主库：ry_vue_5.x（字典 + sys_menu + sys_role_menu）
-- ============================================================================================

-- ----- 从库 DDL -----
CREATE TABLE IF NOT EXISTS rpm_project_period_record
(
    record_id          bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_id         bigint(20)      NOT NULL                   COMMENT '项目ID',
    record_mode        varchar(16)     NOT NULL                   COMMENT 'MONTHLY月度 PHASE阶段',
    biz_year_month     varchar(7)      DEFAULT NULL               COMMENT '月度填报自然月 YYYY-MM',
    phase_name         varchar(200)    DEFAULT NULL               COMMENT '阶段填报名称',
    report_date        date            DEFAULT NULL               COMMENT '填报/归属日期',
    progress_summary   text                                       COMMENT '进展、问题与下步计划',
    equipment_usage    text                                       COMMENT '设备使用情况说明',
    personnel_note     text                                       COMMENT '人员投入与工时说明',
    remark             varchar(500)    DEFAULT NULL               COMMENT '备注',
    create_dept        bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by          bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time        datetime                                   COMMENT '创建时间',
    update_by          bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time        datetime                                   COMMENT '更新时间',
    del_flag           char(1)         DEFAULT '0'                COMMENT '删除标志',
    PRIMARY KEY (record_id),
    KEY idx_rpm_period_proj_mode_ym (project_id, record_mode, biz_year_month),
    KEY idx_rpm_period_proj (project_id)
) ENGINE = innodb COMMENT = '项目月度/阶段填报';

-- ----- 主库 字典（填报类型）-----
INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(211, '000000', '项目填报类型', 'rpm_period_record_mode', 103, 1, NOW(), NULL, NULL, '月度/阶段');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(21101, '000000', 1, '月度填报', 'MONTHLY', 'rpm_period_record_mode', '', 'primary', 'Y', 103, 1, NOW(), NULL, NULL, ''),
(21102, '000000', 2, '阶段填报', 'PHASE', 'rpm_period_record_mode', '', 'success', 'N', 103, 1, NOW(), NULL, NULL, '');

-- ----- 主库 菜单 -----
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1910, '月度阶段填报', 1700, 12, 'periodRecord', 'rpm/project/periodRecord/index', '', 1, 0, 'C', '0', '0', 'rpm:periodRecord:list', 'date', 103, 1, NOW(), NULL, NULL, '月度与阶段执行情况采集'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1910 OR component = 'rpm/project/periodRecord/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1911, '填报查询', 1910, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1911);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1912, '填报新增', 1910, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:add', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1912);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1913, '填报修改', 1910, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:edit', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1913);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1914, '填报删除', 1910, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:remove', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1914);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE perms IN (
  'rpm:periodRecord:list','rpm:periodRecord:query','rpm:periodRecord:add','rpm:periodRecord:edit','rpm:periodRecord:remove'
);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_role_menu WHERE role_id = 2001;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_role_menu WHERE role_id = 2002;