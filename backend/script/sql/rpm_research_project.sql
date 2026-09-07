 -- ============================================================================================
-- 科研项目管理系统（RPM - Research Project Management）数据库表结构
-- 适用：MySQL 5.7+ / 8.0+，与 RuoYi-Vue-Plus 基础库（ry_vue_5.X.sql）配合使用
--
-- 说明：
-- 1. 主键 bigint 建议由应用层雪花算法生成（与框架一致）；若需自增可改为 AUTO_INCREMENT。
-- 2. 申报阶段 apply_status：0 草稿、1 预申报、2 正式申报（与立项后「在研」等状态解耦）。
-- 3. 项目类别 project_category：A / B / C（也可用数据字典扩展说明）。
-- 4. 审批可走 warm-flow（flow_instance 等表），本脚本提供业务侧审批留痕表，便于列表展示与审计。
-- 5. 执行前请确保已存在 sys_user、sys_dept、sys_tenant 等基础表。
-- ============================================================================================

-- ----------------------------
-- 1、科研项目主表
-- ----------------------------
CREATE TABLE rpm_project
(
    project_id           bigint(20)      NOT NULL                   COMMENT '项目主键',
    tenant_id            varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_no           varchar(64)     DEFAULT NULL               COMMENT '项目编号（正式立项后生成，租户内唯一）',
    project_name         varchar(200)    NOT NULL                   COMMENT '项目名称',
    project_category     char(1)         NOT NULL                   COMMENT '项目类别（A/B/C）',
    apply_status         char(1)         NOT NULL DEFAULT '0'       COMMENT '申报阶段（0草稿 1预申报 2正式申报）',
    project_status       varchar(20)     NOT NULL DEFAULT 'PREPARING' COMMENT '项目生命周期状态（见表尾枚举说明）',
    leader_user_id       bigint(20)      NOT NULL                   COMMENT '项目负责人（关联 sys_user.user_id）',
    applicant_user_id    bigint(20)      DEFAULT NULL               COMMENT '申报人用户ID（填报时登录用户）',
    applicant_name       varchar(100)    DEFAULT NULL               COMMENT '申报人姓名（快照）',
    undertaking_dept_id  bigint(20)      NOT NULL                   COMMENT '承担部门（关联 sys_dept.dept_id）',
    reporting_unit       varchar(200)    DEFAULT NULL               COMMENT '填报单位（申报表封面，可与部门名称不同）',
    partner_dept_ids     varchar(500)    DEFAULT NULL               COMMENT '协作部门ID，逗号分隔',
    plan_start_date      date            DEFAULT NULL               COMMENT '计划开始日期',
    plan_end_date        date            DEFAULT NULL               COMMENT '计划结束日期',
    apply_fill_date      date            DEFAULT NULL               COMMENT '申报表填报日期',
    actual_start_date    date            DEFAULT NULL               COMMENT '实际开始日期',
    actual_end_date      date            DEFAULT NULL               COMMENT '实际结束日期',
    research_summary     text                                       COMMENT '项目简介/研究内容摘要',
    background_necessity text                                       COMMENT '研究背景、目的、意义与必要性',
    research_foundation  text                                       COMMENT '研究工作基础及条件',
    progress_plan        text                                       COMMENT '项目进度安排',
    expected_target      text                                       COMMENT '预期目标与考核指标',
    technical_route      text                                       COMMENT '研究方法与技术路线',
    innovation_points    text                                       COMMENT '创新点及关键技术问题',
    expected_benefits    text                                       COMMENT '预期经济/社会效益与成果应用',
    keywords             varchar(500)    DEFAULT NULL               COMMENT '关键词',
    total_budget_amount  decimal(18, 2)  DEFAULT 0.00               COMMENT '项目总经费/预算总额（冗余汇总，单位元）',
    applied_budget_amount decimal(18, 2) DEFAULT NULL               COMMENT '申请经费（元，申报表封面「申请经费」）',
    flow_instance_id     bigint(20)      DEFAULT NULL               COMMENT '当前关联工作流实例ID（warm-flow flow_instance.id，可空）',
    pre_apply_time       datetime        DEFAULT NULL               COMMENT '提交预申报时间',
    formal_apply_time    datetime        DEFAULT NULL               COMMENT '提交正式申报时间',
    approve_pass_time    datetime        DEFAULT NULL               COMMENT '立项审批通过时间',
    version              int(11)         DEFAULT 0                  COMMENT '乐观锁版本号',
    remark               varchar(500)    DEFAULT NULL               COMMENT '备注',
    apply_attachment_oss_ids varchar(2000) DEFAULT NULL             COMMENT '申报附件OSS，逗号分隔',
    create_dept          bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by            bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time          datetime                                   COMMENT '创建时间',
    update_by            bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time          datetime                                   COMMENT '更新时间',
    del_flag             char(1)         DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (project_id),
    KEY idx_rpm_project_tenant_dept (tenant_id, undertaking_dept_id),
    KEY idx_rpm_project_leader (leader_user_id),
    KEY idx_rpm_project_apply (tenant_id, apply_status),
    KEY idx_rpm_project_status (tenant_id, project_status),
    UNIQUE KEY uk_rpm_project_no (tenant_id, project_no)
) ENGINE = innodb COMMENT = '科研项目主表';

-- project_status 建议取值（varchar，可与字典表对齐）：
-- PREPARING 筹备/未立项；APPROVING 立项审批中；IN_PROGRESS 在研；SUSPENDED 暂停；
-- CHANGING 重大变更审批中；PENDING_ACCEPTANCE 待验收；CLOSED 已结题；ARCHIVED 已归档


-- ----------------------------
-- 2、项目成员表（含申报表「主要成员」自由填写行；可与系统用户 user_id 关联，申报行通常为空）
-- ----------------------------
CREATE TABLE rpm_project_member
(
    member_id       bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id       varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id      bigint(20)     NOT NULL                   COMMENT '项目ID',
    member_name     varchar(64)    DEFAULT NULL               COMMENT '姓名（申报表）',
    gender          varchar(8)     DEFAULT NULL               COMMENT '性别',
    age             int(11)        DEFAULT NULL               COMMENT '年龄',
    education       varchar(64)    DEFAULT NULL               COMMENT '学历',
    major           varchar(128)   DEFAULT NULL               COMMENT '专业',
    member_title    varchar(64)    DEFAULT NULL               COMMENT '职称',
    member_position varchar(64)    DEFAULT NULL               COMMENT '职务',
    project_role    varchar(500)   DEFAULT NULL               COMMENT '在项目中作用',
    dept_id         bigint(20)     DEFAULT NULL               COMMENT '成员所在部门',
    user_id         bigint(20)     DEFAULT NULL               COMMENT '成员用户ID（与 sys_user 关联时可填；申报表手工行可空）',
    member_role     varchar(32)    NOT NULL DEFAULT 'DECL'   COMMENT '成员角色（DECL申报表行/LEADER/CORE等）',
    join_date       date           DEFAULT NULL               COMMENT '加入日期',
    leave_date      date           DEFAULT NULL               COMMENT '退出日期',
    workload_ratio  decimal(5, 2) DEFAULT NULL               COMMENT '投入占比（0-100）',
    sort_order      int(4)         DEFAULT 0                  COMMENT '排序',
    remark          varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept     bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by       bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time     datetime                                  COMMENT '创建时间',
    update_by       bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time     datetime                                  COMMENT '更新时间',
    del_flag        char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (member_id),
    KEY idx_rpm_member_project (project_id),
    KEY idx_rpm_member_user (user_id)
) ENGINE = innodb COMMENT = '科研项目成员表';


-- ----------------------------
-- 3、项目审批记录表（业务留痕，可与工作流并行）
-- ----------------------------
CREATE TABLE rpm_project_approval
(
    approval_id      bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id        varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id       bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id bigint(20)  DEFAULT NULL               COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id   bigint(20)     DEFAULT NULL               COMMENT '项目负责人（与项目主表冗余，数据权限）',
    approval_stage   varchar(64)    NOT NULL                   COMMENT '审批阶段编码（如 PRE_APPLY/FORMAL_APPLY/CHANGE/CLOSURE）',
    approval_title   varchar(200)   DEFAULT NULL               COMMENT '审批标题摘要',
    flow_instance_id bigint(20)     DEFAULT NULL               COMMENT '工作流实例ID',
    node_code        varchar(100)   DEFAULT NULL               COMMENT '流程节点编码（对接工作流时填写）',
    approver_user_id bigint(20)     NOT NULL                   COMMENT '审批人用户ID',
    approval_result  char(1)        NOT NULL DEFAULT '0'       COMMENT '结果（0待处理 1通过 2驳回 3转办 4撤回）',
    approval_opinion varchar(2000)  DEFAULT NULL               COMMENT '审批意见',
    unit_opinion     varchar(2000)  DEFAULT NULL               COMMENT '申报单位意见',
    committee_opinion varchar(2000) DEFAULT NULL               COMMENT '科技创新委员会（专家组）意见',
    committee_director_opinion varchar(2000) DEFAULT NULL      COMMENT '科技创新委员会主任意见',
    approval_time    datetime       DEFAULT NULL               COMMENT '审批时间',
    sort_order       int(4)         DEFAULT 0                  COMMENT '同一阶段内顺序',
    remark           varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept      bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by        bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time      datetime                                  COMMENT '创建时间',
    update_by        bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time      datetime                                  COMMENT '更新时间',
    del_flag         char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (approval_id),
    KEY idx_rpm_appr_project (project_id),
    KEY idx_rpm_appr_flow (flow_instance_id)
) ENGINE = innodb COMMENT = '科研项目审批记录表';


-- ----------------------------
-- 4、项目预算主表（支持多版本）
-- ----------------------------
CREATE TABLE rpm_project_budget
(
    budget_id     bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id     varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id    bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id bigint(20) DEFAULT NULL             COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id bigint(20)   DEFAULT NULL               COMMENT '项目负责人（与项目主表冗余，数据权限）',
    version_no    int(11)        NOT NULL DEFAULT 1         COMMENT '预算版本号（递增）',
    budget_name   varchar(100)   DEFAULT NULL               COMMENT '预算名称/说明',
    total_amount  decimal(18, 2) NOT NULL DEFAULT 0.00      COMMENT '预算总金额（明细汇总，元）',
    budget_status char(1)        NOT NULL DEFAULT '0'      COMMENT '状态（0草稿 1已提交 2已锁定 3已变更作废）',
    lock_time     datetime       DEFAULT NULL               COMMENT '锁定时间',
    remark        varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept   bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by     bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time   datetime                                  COMMENT '创建时间',
    update_by     bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time   datetime                                  COMMENT '更新时间',
    del_flag      char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (budget_id),
    KEY idx_rpm_budget_project (project_id),
    UNIQUE KEY uk_rpm_budget_ver (project_id, version_no)
) ENGINE = innodb COMMENT = '科研项目预算主表';


-- ----------------------------
-- 5、项目预算明细表
-- ----------------------------
CREATE TABLE rpm_project_budget_item
(
    item_id       bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id     varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    budget_id     bigint(20)     NOT NULL                   COMMENT '预算主表ID',
    undertaking_dept_id bigint(20) DEFAULT NULL             COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id bigint(20)   DEFAULT NULL               COMMENT '项目负责人（与项目主表冗余，数据权限）',
    subject_code  varchar(64)    DEFAULT NULL               COMMENT '预算科目编码（可对接字典）',
    subject_name  varchar(200)   NOT NULL                   COMMENT '预算科目名称',
    amount        decimal(18, 2) NOT NULL DEFAULT 0.00      COMMENT '预算金额（元）',
    ratio_percent decimal(5, 2)  DEFAULT NULL               COMMENT '占预算总额比例（%）',
    sort_order    int(4)         DEFAULT 0                  COMMENT '排序',
    remark        varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept   bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by     bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time   datetime                                  COMMENT '创建时间',
    update_by     bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time   datetime                                  COMMENT '更新时间',
    del_flag      char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (item_id),
    KEY idx_rpm_budget_item_budget (budget_id)
) ENGINE = innodb COMMENT = '科研项目预算明细表';


-- ----------------------------
-- 6、预算执行/核销记录（过程跟踪）
-- ----------------------------
CREATE TABLE rpm_budget_execution
(
    execution_id   bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id      varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id     bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id bigint(20) DEFAULT NULL             COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id bigint(20)    DEFAULT NULL                COMMENT '项目负责人（与项目主表冗余，数据权限）',
    budget_item_id bigint(20)     DEFAULT NULL               COMMENT '关联预算明细ID（可空：未分项时）',
    amount         decimal(18, 2) NOT NULL                   COMMENT '发生金额（元，支出为正）',
    occur_date     date           NOT NULL                   COMMENT '发生日期',
    voucher_no     varchar(64)    DEFAULT NULL               COMMENT '凭证号/报账单号',
    summary        varchar(500)   DEFAULT NULL               COMMENT '摘要说明',
    remark         varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept    bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by      bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time    datetime                                  COMMENT '创建时间',
    update_by      bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time    datetime                                  COMMENT '更新时间',
    del_flag       char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (execution_id),
    KEY idx_rpm_exec_project (project_id),
    KEY idx_rpm_exec_item (budget_item_id),
    KEY idx_rpm_exec_date (occur_date)
) ENGINE = innodb COMMENT = '科研预算执行记录表';


-- ----------------------------
-- 7、项目里程碑表
-- ----------------------------
CREATE TABLE rpm_project_milestone
(
    milestone_id    bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id       varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id      bigint(20)     NOT NULL                   COMMENT '项目ID',
    milestone_name  varchar(200)   NOT NULL                   COMMENT '里程碑名称',
    milestone_desc  varchar(1000)  DEFAULT NULL               COMMENT '描述/交付物说明',
    milestone_type  varchar(32)    DEFAULT NULL               COMMENT '节点类型（字典 rpm_milestone_type）',
    report_period   varchar(64)    DEFAULT NULL               COMMENT '报告周期/期次（如 2024-03）',
    plan_date       date           DEFAULT NULL               COMMENT '计划完成日期',
    actual_date     date           DEFAULT NULL               COMMENT '实际完成日期',
    milestone_status char(1)       NOT NULL DEFAULT '0'      COMMENT '状态（0未开始 1进行中 2已完成 3延期）',
    completion_note varchar(2000)  DEFAULT NULL               COMMENT '完成情况说明',
    document_url    varchar(500)   DEFAULT NULL               COMMENT '报告或文档外链地址',
    attachment_oss_ids varchar(500) DEFAULT NULL             COMMENT '附件OSS主键，逗号分隔',
    sort_order      int(4)         DEFAULT 0                  COMMENT '排序',
    remark          varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept     bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by       bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time     datetime                                  COMMENT '创建时间',
    update_by       bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time     datetime                                  COMMENT '更新时间',
    del_flag        char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (milestone_id),
    KEY idx_rpm_ms_project (project_id)
) ENGINE = innodb COMMENT = '科研项目里程碑表';


-- ----------------------------
-- 8、项目状态与申报阶段变更履历
-- ----------------------------
CREATE TABLE rpm_project_status_log
(
    log_id         bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id      varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id     bigint(20)     NOT NULL                   COMMENT '项目ID',
    change_type    varchar(32)    NOT NULL                   COMMENT '变更类型（APPLY_STATUS申报阶段/PROJECT_STATUS项目状态/OTHER）',
    field_code     varchar(64)    DEFAULT NULL               COMMENT '字段编码（如 apply_status、project_status）',
    before_value   varchar(100)   DEFAULT NULL               COMMENT '变更前值',
    after_value    varchar(100)   DEFAULT NULL               COMMENT '变更后值',
    change_reason  varchar(2000)  DEFAULT NULL               COMMENT '变更原因',
    operator_id    bigint(20)     DEFAULT NULL               COMMENT '操作人用户ID',
    operate_time   datetime       NOT NULL                   COMMENT '操作时间',
    remark         varchar(500)   DEFAULT NULL               COMMENT '备注',
    PRIMARY KEY (log_id),
    KEY idx_rpm_log_project (project_id),
    KEY idx_rpm_log_time (operate_time)
) ENGINE = innodb COMMENT = '科研项目状态变更履历表';


-- ----------------------------
-- 8.1、项目状态变更申请（在研生命周期协商变更，与履历表 rpm_project_status_log 配合）
-- ----------------------------
CREATE TABLE rpm_project_status_request
(
    request_id          bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id           varchar(20)    DEFAULT '000000'           COMMENT '租户',
    project_id          bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id bigint(20)     DEFAULT NULL               COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id      bigint(20)     DEFAULT NULL               COMMENT '项目负责人（与项目主表冗余，数据权限）',
    from_project_status varchar(32)    NOT NULL                   COMMENT '申请时当前状态快照',
    to_project_status   varchar(32)    NOT NULL                   COMMENT '目标状态',
    apply_reason        varchar(2000)  NOT NULL                   COMMENT '申请说明',
    attachment_oss_ids  varchar(500)   DEFAULT NULL               COMMENT '附件OSS id 逗号分隔',
    request_status      varchar(20)    NOT NULL DEFAULT 'SUBMITTED' COMMENT 'SUBMITTED/APPROVED/REJECTED',
    approve_remark      varchar(500)   DEFAULT NULL               COMMENT '审批意见',
    submit_user_id      bigint(20)     DEFAULT NULL               COMMENT '提交人',
    approve_user_id     bigint(20)     DEFAULT NULL               COMMENT '审批人',
    submit_time         datetime       DEFAULT NULL               COMMENT '提交时间',
    finish_time         datetime       DEFAULT NULL               COMMENT '审批结束时间',
    flow_instance_id    bigint(20)     DEFAULT NULL               COMMENT '工作流实例ID（warm-flow，business_id=request_id）',
    remark              varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept         bigint(20)     DEFAULT NULL,
    create_by           bigint(20)     DEFAULT NULL,
    create_time         datetime       DEFAULT NULL,
    update_by           bigint(20)     DEFAULT NULL,
    update_time         datetime       DEFAULT NULL,
    del_flag            char(1)        DEFAULT '0',
    PRIMARY KEY (request_id),
    KEY idx_rpm_sreq_project (project_id),
    KEY idx_rpm_sreq_status (request_status),
    KEY idx_rpm_sreq_flow (flow_instance_id)
) ENGINE = innodb COMMENT = '项目状态变更申请';


-- ----------------------------
-- 9、项目重大变更申请表
-- ----------------------------
CREATE TABLE rpm_project_change
(
    change_id        bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id        varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id       bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id bigint(20) DEFAULT NULL               COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id   bigint(20)     DEFAULT NULL                 COMMENT '项目负责人（与项目主表冗余，数据权限）',
    change_title     varchar(200)   NOT NULL                   COMMENT '变更标题',
    change_content   text                                       COMMENT '变更说明',
    before_snapshot  text                                       COMMENT '变更前关键信息快照（JSON 或文本）',
    after_snapshot   text                                       COMMENT '变更后关键信息快照（JSON 或文本）',
    change_status    varchar(20)    NOT NULL DEFAULT 'DRAFT'    COMMENT '状态（DRAFT/APPROVING/APPROVED/REJECTED）',
    flow_instance_id bigint(20)     DEFAULT NULL               COMMENT '工作流实例ID',
    apply_user_id    bigint(20)     NOT NULL                   COMMENT '申请人',
    apply_time       datetime       DEFAULT NULL               COMMENT '申请时间',
    finish_time      datetime       DEFAULT NULL               COMMENT '审批结束时间',
    remark           varchar(500)   DEFAULT NULL               COMMENT '备注',
    is_overdue_extension char(1)    DEFAULT '0'                COMMENT '是否超期延期申请（0否 1是）',
    overdue_reason   varchar(500)   DEFAULT NULL               COMMENT '超期延期原因',
    create_dept      bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by        bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time      datetime                                  COMMENT '创建时间',
    update_by        bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time      datetime                                  COMMENT '更新时间',
    del_flag         char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (change_id),
    KEY idx_rpm_chg_project (project_id),
    KEY idx_rpm_chg_flow (flow_instance_id)
) ENGINE = innodb COMMENT = '科研项目重大变更申请表';


-- ----------------------------
-- 10、项目成果表
-- ----------------------------
CREATE TABLE rpm_achievement
(
    achievement_id   bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id        varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id       bigint(20)     NOT NULL                   COMMENT '项目ID',
    achv_type        varchar(32)    NOT NULL                   COMMENT '成果类型（PAPER/PATENT/SOFTWARE_COPYRIGHT/BOOK/AWARD/STANDARD/OTHER）',
    achv_title       varchar(500)   NOT NULL                   COMMENT '成果名称/题名',
    achv_no          varchar(128)   DEFAULT NULL               COMMENT '登记号/专利号/论文DOI等',
    achv_level       varchar(64)    DEFAULT NULL               COMMENT '级别（如 SCI分区、专利类型等，可对接字典）',
    publish_org      varchar(200)   DEFAULT NULL               COMMENT '发表单位/授予单位',
    publish_date     date           DEFAULT NULL               COMMENT '发表/授权/获奖日期',
    authors          varchar(1000)  DEFAULT NULL               COMMENT '作者/完成人（文本或JSON）',
    main_oss_id      bigint(20)     DEFAULT NULL               COMMENT '主附件 OSS ID（关联框架 OSS）',
    extra_oss_ids    varchar(1000)  DEFAULT NULL               COMMENT '其他附件 OSS ID，逗号分隔',
    remark           varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept      bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by        bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time      datetime                                  COMMENT '创建时间',
    update_by        bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time      datetime                                  COMMENT '更新时间',
    del_flag         char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (achievement_id),
    KEY idx_rpm_achv_project (project_id),
    KEY idx_rpm_achv_type (achv_type)
) ENGINE = innodb COMMENT = '科研项目成果表';


-- ----------------------------
-- 11、设备资源台账表（企业级资产，多项目可关联）
-- ----------------------------
CREATE TABLE rpm_equipment
(
    equipment_id      bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id         varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    equipment_code    varchar(64)    NOT NULL                   COMMENT '设备资产编码（租户内唯一）',
    equipment_name    varchar(200)   NOT NULL                   COMMENT '设备名称',
    model             varchar(200)   DEFAULT NULL               COMMENT '型号',
    spec              varchar(500)   DEFAULT NULL               COMMENT '规格参数',
    dept_id           bigint(20)     NOT NULL                   COMMENT '归属部门',
    custodian_user_id bigint(20)     DEFAULT NULL               COMMENT '保管人',
    location          varchar(200)   DEFAULT NULL               COMMENT '存放位置',
    purchase_date     date           DEFAULT NULL               COMMENT '购置日期',
    asset_status      char(1)        NOT NULL DEFAULT '0'      COMMENT '资产状态（0在用 1闲置 2维修 3报废）',
    remark            varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept       bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by         bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time       datetime                                  COMMENT '创建时间',
    update_by         bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time       datetime                                  COMMENT '更新时间',
    del_flag          char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (equipment_id),
    UNIQUE KEY uk_rpm_equip_code (tenant_id, equipment_code),
    KEY idx_rpm_equip_dept (dept_id)
) ENGINE = innodb COMMENT = '科研设备资源台账表';


-- ----------------------------
-- 12、项目与设备关联（占用/预约/释放过程）
-- ----------------------------
CREATE TABLE rpm_project_equipment
(
    rel_id         bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id      varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id     bigint(20)     NOT NULL                   COMMENT '项目ID',
    equipment_id   bigint(20)     NOT NULL                   COMMENT '设备ID',
    relation_type  varchar(32)    NOT NULL                   COMMENT '关联类型（OCCUPY占用/RESERVE预约/RELEASE释放记录）',
    plan_start     datetime       DEFAULT NULL               COMMENT '计划开始',
    plan_end       datetime       DEFAULT NULL               COMMENT '计划结束',
    actual_start   datetime       DEFAULT NULL               COMMENT '实际开始',
    actual_end     datetime       DEFAULT NULL               COMMENT '实际结束/归还',
    usage_desc     varchar(1000)  DEFAULT NULL               COMMENT '用途说明',
    remark         varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept    bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by      bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time    datetime                                  COMMENT '创建时间',
    update_by      bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time    datetime                                  COMMENT '更新时间',
    del_flag       char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (rel_id),
    KEY idx_rpm_pe_project (project_id),
    KEY idx_rpm_pe_equip (equipment_id)
) ENGINE = innodb COMMENT = '科研项目设备关联表';


-- ----------------------------
-- 13、结题与归档表（与主表 1:1，也可仅存主表扩展字段；独立表便于归档审计）
-- ----------------------------
CREATE TABLE rpm_project_closure
(
    closure_id           bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id            varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id           bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id bigint(20)     DEFAULT NULL               COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id       bigint(20)     DEFAULT NULL               COMMENT '项目负责人（与项目主表冗余，数据权限）',
    closure_summary      text                                       COMMENT '结题总结摘要',
    report_oss_id        bigint(20)     DEFAULT NULL               COMMENT '结题报告 OSS ID',
    acceptance_result    varchar(500)   DEFAULT NULL               COMMENT '验收结论',
    acceptance_date      date           DEFAULT NULL               COMMENT '验收日期',
    archive_box_no       varchar(64)    DEFAULT NULL               COMMENT '档案盒号/档号',
    archive_location     varchar(200)   DEFAULT NULL               COMMENT '物理库房位置',
    archive_time         datetime       DEFAULT NULL               COMMENT '归档时间',
    archive_user_id      bigint(20)     DEFAULT NULL               COMMENT '归档操作人',
    digital_archive_path varchar(500)   DEFAULT NULL               COMMENT '电子档案路径（如对象存储目录）',
    remark               varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept          bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by            bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time          datetime                                  COMMENT '创建时间',
    update_by            bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time          datetime                                  COMMENT '更新时间',
    del_flag             char(1)        DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (closure_id),
    UNIQUE KEY uk_rpm_closure_project (project_id)
) ENGINE = innodb COMMENT = '科研项目结题归档表';


-- ----------------------------
-- 14、项目材料类型配置（概要设计：独立文件类型配置表）
-- ----------------------------
CREATE TABLE IF NOT EXISTS rpm_project_doc_type
(
    doc_type_id   bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id     varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    type_code     varchar(64)     NOT NULL                   COMMENT '类型编码（租户内唯一）',
    type_name     varchar(200)    NOT NULL                   COMMENT '类型名称',
    biz_phase     varchar(32)     DEFAULT 'COMMON'           COMMENT '业务阶段 APPLY/EXECUTE/ACCEPTANCE/COMMON',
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


-- ----------------------------
-- 15、项目材料附件（关联 OSS 元数据）
-- ----------------------------
CREATE TABLE IF NOT EXISTS rpm_project_file
(
    file_id       bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id     varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_id    bigint(20)      NOT NULL                   COMMENT '项目ID',
    doc_type_id   bigint(20)      NOT NULL                   COMMENT '材料类型ID',
    oss_id        bigint(20)      NOT NULL                   COMMENT 'OSS对象ID',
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
) ENGINE = innodb COMMENT = '项目材料附件';


-- ----------------------------
-- 16、项目月度/阶段填报（执行过程采集）
-- ----------------------------
CREATE TABLE IF NOT EXISTS rpm_project_period_record
(
    record_id          bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_id         bigint(20)      NOT NULL                   COMMENT '项目ID',
    record_mode        varchar(16)     NOT NULL                   COMMENT 'MONTHLY月度 PHASE阶段',
    biz_year_month     varchar(7)      DEFAULT NULL               COMMENT '自然月 YYYY-MM',
    phase_name         varchar(200)    DEFAULT NULL               COMMENT '阶段名称',
    report_date        date            DEFAULT NULL               COMMENT '填报/归属日期',
    progress_summary   text                                       COMMENT '进展与问题',
    equipment_usage    text                                       COMMENT '设备使用说明',
    personnel_note     text                                       COMMENT '人员投入说明',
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


-- ----------------------------
-- 17、项目填报-人员工时 / 设备使用明细（RPM-EPIC-TIME）
-- ----------------------------
CREATE TABLE IF NOT EXISTS rpm_project_period_personnel
(
    line_id        bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id      varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    record_id      bigint(20)      NOT NULL                   COMMENT '填报记录ID',
    project_id     bigint(20)      NOT NULL                   COMMENT '项目ID',
    person_name    varchar(64)     NOT NULL                   COMMENT '人员姓名',
    role_title     varchar(64)     DEFAULT NULL               COMMENT '角色/职称',
    work_hours     decimal(10, 2)  NOT NULL                   COMMENT '工时（小时）',
    work_content   varchar(500)    DEFAULT NULL               COMMENT '工作内容摘要',
    sort_order     int(11)         DEFAULT 0                  COMMENT '排序',
    create_dept    bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by      bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time    datetime                                   COMMENT '创建时间',
    update_by      bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time    datetime                                   COMMENT '更新时间',
    del_flag       char(1)         DEFAULT '0'                COMMENT '删除标志',
    PRIMARY KEY (line_id),
    KEY idx_rpm_period_personnel_record (record_id),
    KEY idx_rpm_period_personnel_proj (project_id, person_name)
) ENGINE = innodb COMMENT = '项目填报-人员工时明细';

CREATE TABLE IF NOT EXISTS rpm_project_period_equipment
(
    line_id         bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id       varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    record_id       bigint(20)      NOT NULL                   COMMENT '填报记录ID',
    project_id      bigint(20)      NOT NULL                   COMMENT '项目ID',
    equipment_name  varchar(128)    NOT NULL                   COMMENT '设备名称',
    usage_hours     decimal(10, 2)  DEFAULT NULL               COMMENT '使用时长（小时）',
    usage_desc      varchar(500)    DEFAULT NULL               COMMENT '用途说明',
    sort_order      int(11)         DEFAULT 0                  COMMENT '排序',
    create_dept     bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by       bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time     datetime                                   COMMENT '创建时间',
    update_by       bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time     datetime                                   COMMENT '更新时间',
    del_flag        char(1)         DEFAULT '0'                COMMENT '删除标志',
    PRIMARY KEY (line_id),
    KEY idx_rpm_period_equipment_record (record_id),
    KEY idx_rpm_period_equipment_proj (project_id)
) ENGINE = innodb COMMENT = '项目填报-设备使用明细';


-- ----------------------------
-- 项目材料类型默认种子（与 rpm_project_file_module.sql 对齐；已建库可另跑 rpm_project_doc_type_design_supplement_patch.sql 补三类）
-- ----------------------------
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


-- ----------------------------
-- FIND-02 工作流起流 Outbox（从库）。已建库请执行 rpm_workflow_outbox_module.sql
-- ----------------------------
CREATE TABLE IF NOT EXISTS rpm_workflow_outbox
(
    outbox_id           bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id           varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    idempotency_key     varchar(160)    NOT NULL                   COMMENT 'tenantId|businessId，跨库起流幂等键',
    flow_code           varchar(64)     NOT NULL                   COMMENT 'Warm-Flow 流程编码',
    business_id         varchar(128)    NOT NULL                   COMMENT 'Warm-Flow businessId（entityId:flowCode[:version]）',
    entity_type         varchar(32)     NOT NULL                   COMMENT 'PROJECT/CLOSURE_REQUEST/STATUS_REQUEST/CHANGE/ACCEPTANCE/TERMINATE/UPGRADE',
    entity_id           bigint(20)      NOT NULL                   COMMENT '业务主键',
    project_id          bigint(20)      NOT NULL                   COMMENT '项目ID',
    payload_json        mediumtext      NOT NULL                   COMMENT 'StartProcess 快照 JSON',
    status              varchar(20)     NOT NULL                   COMMENT 'PENDING/PROCESSING/FAILED/SUCCEEDED/DEAD/REVERTED',
    attempt_count       int(11)         NOT NULL DEFAULT 0         COMMENT '已尝试次数',
    max_attempts        int(11)         NOT NULL DEFAULT 8         COMMENT '最大尝试次数',
    next_retry_time     datetime        DEFAULT NULL               COMMENT '下次可执行时间',
    last_error          varchar(1000)   DEFAULT NULL               COMMENT '最近一次失败摘要',
    flow_instance_id    bigint(20)      DEFAULT NULL               COMMENT '已启动的流程实例ID',
    initiator_user_id   bigint(20)      DEFAULT NULL               COMMENT '提交人（调度补偿起流时回放）',
    initiator_dept_id   bigint(20)      DEFAULT NULL               COMMENT '提交人部门',
    processed_time      datetime        DEFAULT NULL               COMMENT '成功处理时间',
    claim_token         varchar(36)     DEFAULT NULL               COMMENT '本次领取令牌，条件回写防多节点互踩',
    create_dept         bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by           bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time         datetime                                   COMMENT '创建时间',
    update_by           bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time         datetime                                   COMMENT '更新时间',
    PRIMARY KEY (outbox_id),
    UNIQUE KEY uk_rpm_wf_outbox_idem (idempotency_key),
    KEY idx_rpm_wf_outbox_due (status, next_retry_time),
    KEY idx_rpm_wf_outbox_entity (entity_type, entity_id, status),
    KEY idx_rpm_wf_outbox_project (project_id, status)
) ENGINE = innodb COMMENT = '科研工作流起流 Outbox（从库）';
