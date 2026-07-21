-- ============================================================================================
-- RPM 公告通知 + 统一站内信收件箱 + 里程碑临期提醒幂等日志
--
-- 分库执行（勿整文件对单一库 SOURCE）：
--   1) 从库 rpm_research_project：仅执行「从库 DDL」段
--   2) 主库 ry_vue_5.x：执行「主库 字典 / 菜单 / 角色绑定」段
-- 幂等：DDL IF NOT EXISTS；菜单/字典/角色绑定用 NOT EXISTS / INSERT IGNORE
-- ============================================================================================

-- ----- 从库 DDL（rpm_research_project）-----
CREATE TABLE IF NOT EXISTS rpm_notice
(
    notice_id          bigint(20)      NOT NULL                   COMMENT '公告ID',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    title              varchar(200)    NOT NULL                   COMMENT '标题',
    content            text                                       COMMENT '内容',
    notice_type        varchar(32)     DEFAULT 'NOTICE'           COMMENT '类型：NOTICE通知 ANNOUNCEMENT公告',
    status             varchar(16)     DEFAULT 'DRAFT'            COMMENT 'DRAFT草稿 PUBLISHED已发布 CLOSED关闭',
    publish_time       datetime        DEFAULT NULL               COMMENT '发布时间',
    publisher_user_id  bigint(20)      DEFAULT NULL               COMMENT '发布人',
    remark             varchar(500)    DEFAULT NULL               COMMENT '备注',
    create_dept        bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by          bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time        datetime                                   COMMENT '创建时间',
    update_by          bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time        datetime                                   COMMENT '更新时间',
    del_flag           char(1)         DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (notice_id),
    KEY idx_rpm_notice_tenant_status (tenant_id, status),
    KEY idx_rpm_notice_publish_time (publish_time)
) ENGINE = innodb COMMENT = 'RPM公告通知';

CREATE TABLE IF NOT EXISTS rpm_notice_dept
(
    id                 bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    notice_id          bigint(20)      NOT NULL                   COMMENT '公告ID',
    dept_id            bigint(20)      NOT NULL                   COMMENT '目标部门ID（含下级解析）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rpm_notice_dept (notice_id, dept_id),
    KEY idx_rpm_notice_dept_dept (dept_id)
) ENGINE = innodb COMMENT = 'RPM公告目标组织';

CREATE TABLE IF NOT EXISTS rpm_user_message
(
    message_id         bigint(20)      NOT NULL                   COMMENT '消息ID',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    user_id            bigint(20)      NOT NULL                   COMMENT '收件人',
    biz_type           varchar(32)     NOT NULL                   COMMENT 'ANNOUNCEMENT / MILESTONE_REMIND / PERIOD_REMIND',
    biz_id             bigint(20)      NOT NULL                   COMMENT '业务主键（公告/里程碑等）',
    remind_seq         int(11)         NOT NULL DEFAULT 0         COMMENT '提醒序号：公告为0；里程碑为7/3/1',
    title              varchar(200)    NOT NULL                   COMMENT '标题',
    content            varchar(2000)   DEFAULT NULL               COMMENT '内容摘要',
    link_url           varchar(500)    DEFAULT NULL               COMMENT '跳转路径',
    read_flag          char(1)         DEFAULT '0'                COMMENT '0未读 1已读',
    read_time          datetime        DEFAULT NULL               COMMENT '已读时间',
    create_time        datetime                                   COMMENT '创建时间',
    update_time        datetime                                   COMMENT '更新时间',
    remark             varchar(500)    DEFAULT NULL               COMMENT '备注',
    PRIMARY KEY (message_id),
    UNIQUE KEY uk_rpm_user_message (tenant_id, user_id, biz_type, biz_id, remind_seq),
    KEY idx_rpm_user_message_user_read (user_id, read_flag, create_time),
    KEY idx_rpm_user_message_biz (biz_type, biz_id)
) ENGINE = innodb COMMENT = 'RPM统一站内信收件箱';

CREATE TABLE IF NOT EXISTS rpm_milestone_remind_log
(
    log_id             bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    milestone_id       bigint(20)      NOT NULL                   COMMENT '里程碑ID',
    project_id         bigint(20)      DEFAULT NULL               COMMENT '项目ID',
    days_before        int(11)         NOT NULL                   COMMENT '到期前天数：7/3/1',
    remind_time        datetime        DEFAULT NULL               COMMENT '提醒执行时间',
    create_time        datetime                                   COMMENT '创建时间',
    update_time        datetime                                   COMMENT '更新时间',
    remark             varchar(500)    DEFAULT NULL               COMMENT '备注',
    PRIMARY KEY (log_id),
    UNIQUE KEY uk_rpm_milestone_remind (tenant_id, milestone_id, days_before),
    KEY idx_rpm_milestone_remind_ms (milestone_id),
    KEY idx_rpm_milestone_remind_time (remind_time)
) ENGINE = innodb COMMENT = '里程碑临期提醒日志（幂等）';

-- ----- 主库 字典（ry_vue_5.x）-----
INSERT INTO sys_dict_type (dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
SELECT 9200101, '000000', 'RPM公告类型', 'rpm_notice_type', 103, 1, NOW(), 'RPM公告模块'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'rpm_notice_type');

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
SELECT 920010101, '000000', 1, '通知', 'NOTICE', 'rpm_notice_type', '', 'primary', 'Y', 103, 1, NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_notice_type' AND dict_value = 'NOTICE');

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
SELECT 920010102, '000000', 2, '公告', 'ANNOUNCEMENT', 'rpm_notice_type', '', 'success', 'N', 103, 1, NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_notice_type' AND dict_value = 'ANNOUNCEMENT');

INSERT INTO sys_dict_type (dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
SELECT 9200102, '000000', 'RPM公告状态', 'rpm_notice_status', 103, 1, NOW(), 'RPM公告模块'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'rpm_notice_status');

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
SELECT 920010201, '000000', 1, '草稿', 'DRAFT', 'rpm_notice_status', '', 'info', 'Y', 103, 1, NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_notice_status' AND dict_value = 'DRAFT');

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
SELECT 920010202, '000000', 2, '已发布', 'PUBLISHED', 'rpm_notice_status', '', 'success', 'N', 103, 1, NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_notice_status' AND dict_value = 'PUBLISHED');

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
SELECT 920010203, '000000', 3, '关闭', 'CLOSED', 'rpm_notice_status', '', 'danger', 'N', 103, 1, NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_notice_status' AND dict_value = 'CLOSED');

-- ----- 主库 菜单 / 角色绑定（ry_vue_5.x，科研管理 parent_id=1700）-----
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1893, '公告管理', 1700, 20, 'notice', 'rpm/notice/index', '', 1, 0, 'C', '0', '0', 'rpm:notice:list', 'message', 103, 1, NOW(), NULL, NULL, 'RPM公告管理'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1893 OR component = 'rpm/notice/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1894, '公告查询', 1893, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:notice:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1894);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1895, '公告新增', 1893, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:notice:add', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1895);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1896, '公告修改', 1893, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:notice:edit', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1896);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1897, '公告删除', 1893, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:notice:remove', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1897);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1898, '公告发布', 1893, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:notice:publish', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1898);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1899, '我的消息', 1700, 21, 'message', 'rpm/message/index', '', 1, 0, 'C', '0', '0', 'rpm:message:list', 'email', 103, 1, NOW(), NULL, NULL, 'RPM站内信收件箱'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1899 OR component = 'rpm/message/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1900, '消息已读', 1899, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:message:read', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1900);

-- 科研专员：仅我的消息（不授公告管理 / add/edit/remove/publish）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE menu_id IN (1899, 1900);

-- 部门负责人 / 科研管理员：公告全权限 + 我的消息
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_menu WHERE menu_id BETWEEN 1893 AND 1900;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_menu WHERE menu_id BETWEEN 1893 AND 1900;
