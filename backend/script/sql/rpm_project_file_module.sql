-- ============================================================================================
-- 项目材料模块：类型配置表 + 附件元数据表（概要设计「独立文件类型配置 + 文件存储」）
-- 从库：rpm_research_project（与 rpm 业务表同库）
-- 主库：ry_vue_5.x（sys_menu、sys_role_menu）
-- 幂等：表已存在时可跳过 DDL；种子与菜单用 NOT EXISTS / INSERT IGNORE
-- ============================================================================================

-- ----- 从库 DDL -----
CREATE TABLE IF NOT EXISTS rpm_project_doc_type
(
    doc_type_id   bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id     varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    type_code     varchar(64)     NOT NULL                   COMMENT '类型编码（租户内唯一）',
    type_name     varchar(200)    NOT NULL                   COMMENT '类型名称',
    biz_phase     varchar(32)     DEFAULT 'COMMON'           COMMENT '业务阶段 APPLY立项 EXECUTE执行 ACCEPTANCE验收 COMMON通用',
    sort_order    int(11)         DEFAULT 0                  COMMENT '排序',
    status        char(1)         DEFAULT '0'                COMMENT '0正常 1停用',
    remark        varchar(500)    DEFAULT NULL               COMMENT '备注',
    create_dept   bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by     bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time   datetime                                   COMMENT '创建时间',
    update_by     bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time   datetime                                   COMMENT '更新时间',
    del_flag      char(1)         DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (doc_type_id),
    UNIQUE KEY uk_rpm_doc_type_code (tenant_id, type_code),
    KEY idx_rpm_doc_type_tenant (tenant_id)
) ENGINE = innodb COMMENT = '项目材料类型配置';

CREATE TABLE IF NOT EXISTS rpm_project_file
(
    file_id       bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id     varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_id    bigint(20)      NOT NULL                   COMMENT '项目ID',
    doc_type_id   bigint(20)      NOT NULL                   COMMENT '材料类型ID',
    oss_id        bigint(20)      NOT NULL                   COMMENT 'OSS对象ID（sys_oss）',
    file_name     varchar(500)    DEFAULT NULL               COMMENT '文件名快照',
    remark        varchar(500)    DEFAULT NULL               COMMENT '备注',
    create_dept   bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by     bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time   datetime                                   COMMENT '创建时间',
    update_by     bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time   datetime                                   COMMENT '更新时间',
    del_flag      char(1)         DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (file_id),
    KEY idx_rpm_proj_file_project (project_id),
    KEY idx_rpm_proj_file_oss (oss_id)
) ENGINE = innodb COMMENT = '项目材料附件（关联 OSS）';

-- 默认材料类型（租户 000000）
INSERT IGNORE INTO rpm_project_doc_type (doc_type_id, tenant_id, type_code, type_name, biz_phase, sort_order, status, remark, create_time)
VALUES
(9100100000000000001, '000000', 'APPLY_REPORT', '立项/开题与任务书', 'APPLY', 10, '0', '申报与立项阶段材料', NOW()),
(9100100000000000002, '000000', 'EXEC_RECORD', '执行过程材料', 'EXECUTE', 20, '0', '在研过程文档', NOW()),
(9100100000000000003, '000000', 'ACCEPT_REPORT', '验收与结题材料', 'ACCEPTANCE', 30, '0', '结题报告、验收意见等', NOW()),
(9100100000000000004, '000000', 'FUNDING_ATTACH', '经费相关附件', 'EXECUTE', 25, '0', '经费说明、批复等', NOW()),
(9100100000000000005, '000000', 'OTHER', '其他', 'COMMON', 99, '0', NULL, NOW()),
(9100100000000000006, '000000', 'RESOLUTION_MINUTES', '决议会议纪要', 'APPLY', 12, '0', '立项/评审决议与会议纪要（概要设计补充）', NOW()),
(9100100000000000007, '000000', 'ACCEPT_MATERIAL_LIST', '验收资料清单', 'ACCEPTANCE', 27, '0', '结题验收支撑材料目录或清单', NOW()),
(9100100000000000008, '000000', 'TECH_NOVELTY_SEARCH', '科技查新报告', 'ACCEPTANCE', 28, '0', '结题/验收用科技查新等材料', NOW());

-- ----- 主库 菜单（科研管理 parent_id=1700）-----
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1888, '项目材料', 1700, 11, 'projectFile', 'rpm/project/projectFile/index', '', 1, 0, 'C', '0', '0', 'rpm:projectFile:list', 'documentation', 103, 1, NOW(), NULL, NULL, '项目材料类型与 OSS 附件'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1888 OR component = 'rpm/project/projectFile/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1889, '项目材料查询', 1888, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1889);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1890, '项目材料新增', 1888, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:add', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1890);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1891, '项目材料修改', 1888, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:edit', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1891);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1892, '项目材料删除', 1888, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:remove', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1892);

-- 绑定到科研专员（2001），负责人/管理员继承链后续脚本已覆盖
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE perms IN (
  'rpm:projectFile:list','rpm:projectFile:query','rpm:projectFile:add','rpm:projectFile:edit','rpm:projectFile:remove'
);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_role_menu WHERE role_id = 2001;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_role_menu WHERE role_id = 2002;
