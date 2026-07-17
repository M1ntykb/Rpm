# -*- coding: utf-8 -*-
"""Generate RPM technical report docx from structured content."""
from pathlib import Path
from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn

OUTPUT = Path(r"e:\OneDrive\桌面\w\科研项目管理系统\科研项目技术报告_详细版_v2.docx")


def set_run_font(run, name="宋体", size=12, bold=False):
    run.font.name = name
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    run.font.size = Pt(size)
    run.bold = bold


def add_heading(doc, text, level=1):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(12 if level == 1 else 6)
    p.paragraph_format.space_after = Pt(6)
    run = p.add_run(text)
    sizes = {1: 16, 2: 14, 3: 12}
    set_run_font(run, size=sizes.get(level, 12), bold=True)
    return p


def add_body(doc, text, first_line_indent=True):
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.5
    if first_line_indent:
        p.paragraph_format.first_line_indent = Cm(0.74)
    run = p.add_run(text)
    set_run_font(run)
    return p


def add_bullets(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.line_spacing = 1.5
        run = p.add_run(item)
        set_run_font(run)


def add_table(doc, headers, rows):
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = "Table Grid"
    hdr = table.rows[0].cells
    for i, h in enumerate(headers):
        hdr[i].text = h
        for p in hdr[i].paragraphs:
            for r in p.runs:
                set_run_font(r, bold=True, size=10)
    for ri, row in enumerate(rows):
        for ci, val in enumerate(row):
            table.rows[ri + 1].cells[ci].text = str(val)
            for p in table.rows[ri + 1].cells[ci].paragraphs:
                for r in p.runs:
                    set_run_font(r, size=10)
    doc.add_paragraph()


def build_document():
    doc = Document()
    for section in doc.sections:
        section.top_margin = Cm(2.54)
        section.bottom_margin = Cm(2.54)
        section.left_margin = Cm(3.17)
        section.right_margin = Cm(3.17)

    # Cover
    for _ in range(3):
        doc.add_paragraph()
    t = doc.add_paragraph()
    t.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = t.add_run("华北有色工程勘察院有限公司")
    set_run_font(r, size=14, bold=True)

    t = doc.add_paragraph()
    t.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = t.add_run("科 研 项 目 技 术 报 告")
    set_run_font(r, size=18, bold=True)

    doc.add_paragraph()
    for line in [
        "项目名称：科研项目管理系统",
        "",
        "编制单位：技术创新中心",
        "编制日期：2026.06.12",
    ]:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        run = p.add_run(line)
        set_run_font(run, size=12)

    doc.add_page_break()

    # Title page info
    t = doc.add_paragraph()
    t.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = t.add_run("科研项目管理系统\n技 术 报 告")
    set_run_font(r, size=16, bold=True)
    doc.add_paragraph()
    for line in [
        "科研项目编号：HKYGS2026-CZ1",
        "实 施/承担单位：技术创新中心",
        "项 目 负 责 人：袁恺擘",
        "课 题 组 成 员：孙江浩、章爱卫、高学通、柴陆军、姜关涛、魏庆云、吴海霆",
        "编  制  日  期：2026.06.12",
    ]:
        p = doc.add_paragraph()
        run = p.add_run(line)
        set_run_font(run)

    doc.add_page_break()

    # Section 1
    add_heading(doc, "1 项目来源及研究内容", 1)

    add_heading(doc, "1.1 来源及立项依据", 2)
    add_body(doc, "随着单位科研课题数量持续增长，课题管理涵盖立项申报、多级审批、在研过程监管、经费执行、成果登记与结题归档等环节，业务链条长、参与角色多、资料类型杂。原有管理方式主要依赖 Excel 台账、Word 申报表纸质流转和分散邮件沟通，存在以下突出问题：一是申报计划与时间窗缺乏系统约束，易出现超期申报、重复申报；二是审批过程与业务表单脱节，待办办理需多次跳转；三是在研阶段里程碑、经费、成果、过程材料分散存储，难以形成统一项目视图；四是结题条件（里程碑完成、成果数量、必备附件等）依赖人工核对，效率低且易遗漏。")
    add_body(doc, "为落实科研管理数字化转型要求，提升课题管理规范化、协同化与可视化水平，华北有色工程勘察院有限公司技术创新中心立项开展「科研项目管理系统」（以下简称 RPM 系统）建设。项目基于 RuoYi-Vue-Plus 5.X 开源框架进行定制扩展，采用前后端分离架构，形成可部署、可扩展、可验收的企业级软件平台。")

    add_heading(doc, "1.2 研究目的任务", 2)
    add_body(doc, "本项目总体目标是建设一套覆盖科研课题全生命周期的信息管理系统，具体任务包括：")
    add_bullets(doc, [
        "建立统一申报入口，实现在线计划发布、规则校验、预申报与正式申报分层提交；",
        "集成 Warm-Flow 工作流引擎，实现立项审批、状态变更、字段变更等流程在线办理；",
        "建设在研业务模块群，贯通里程碑、科研经费、预算执行、过程填报、成果登记与项目材料管理；",
        "实现结题申请前置校验与历史项目补录归档，保障结题资料完整合规；",
        "引入申报表智能识别、MinIO 附件统一管理、过程记录时间线聚合等能力，降低录入成本、提升追溯能力；",
        "建立科研专员、部门负责人、科研管理员三角色权限矩阵，实现分级授权与流程二次鉴权。",
    ])

    add_heading(doc, "1.3 主要研究内容", 2)
    add_body(doc, "本项目研究内容分为两个子项：")
    add_body(doc, "第一子项——科研课题全生命周期业务流程平台研究。涵盖申报计划与规则管理、科研项目申报、审批管理、在研执行（里程碑/经费/过程/成果/材料）、变更与状态申请、结题归档及历史项目补录等核心业务模块，共涉及 22 个后端 Controller、26 个以上前端功能页面。")
    add_body(doc, "第二子项——申报智能解析与过程数据归集技术研究。涵盖 DOC/DOCX/PDF 申报表结构化解析、草稿辅助填充与正式合规校验分离、MinIO 对象存储全场景接入、17 类过程事件时间线聚合、月度填报提醒及 5 项外扩 Epic（TIME/MSG/BUDVER/MTWF/TRACE-UI）交付。")

    add_heading(doc, "1.4 研究方法", 2)
    add_bullets(doc, [
        "需求驱动与文档先行：编制全生命周期验收文档、角色权限矩阵、解析指南和开发路线图，作为设计与验收依据；",
        "前后端分离与模块化扩展：后端 Spring Boot 3 分层服务（Controller-Service-Mapper），前端 Vue3 + TypeScript + Element Plus 组件化开发；",
        "主从库分离：系统库（ry_vue_5.x）承载用户/菜单/流程定义，科研业务从库（rpm_research_project）承载 24 张 rpm_* 业务表；",
        "自动化验证：P0 门禁脚本、集成验收脚本（13/13 通过）、申报解析冒烟脚本及 130+ 单元测试；",
        "增量交付：优先完成申报—审批—在研—结题主链路，再迭代 Epic 扩展能力。",
    ])

    add_heading(doc, "1.5 预期的社会经济效益", 2)
    add_bullets(doc, [
        "管理效益：课题流程全面在线化，减少重复填报与线下流转，审批与监管效率显著提升；",
        "数据效益：形成统一项目主数据与 17 类过程留痕，支撑统计分析与审计追溯；",
        "应用效益：申报表智能识别降低 60% 以上手工录入工作量（估算），MinIO 归档提升资料完整性；",
        "推广效益：系统架构清晰、权限模型完备，已预留云之家、移动端、人事/财务联调接口，可在单位内部持续扩展。",
    ])

    doc.add_page_break()

    # Section 2
    add_heading(doc, "2 第一子项研究", 1)
    add_heading(doc, "2.1 研究目的", 2)
    add_body(doc, "构建科研课题全生命周期业务流程平台，实现从申报计划发布、项目草稿/预申报/正式申报、立项审批、在研执行到结题/归档的端到端在线管理，并与 Warm-Flow 工作流引擎、Sa-Token 权限体系深度集成，形成可重复验收的业务闭环。")

    add_heading(doc, "2.2 研究现状", 2)
    add_body(doc, "实施前，科研管理信息化程度较低：申报计划靠人工通知，预算规则无系统校验；审批环节与业务表单分离；在研数据分散在多个 Excel 文件中；结题材料以纸质或网盘文件夹形式保存，难以与项目主数据关联。通用 OA 或项目管理系统虽具备流程能力，但无法适配本单位科研申报样表结构、三类角色权限模型及结题门禁规则，必须进行专项定制开发。")

    add_heading(doc, "2.3 研究内容", 2)
    add_body(doc, "第一子项共建设申报、审批、在研、结题四大业务域，各模块功能如下。")

    add_heading(doc, "2.3.1 申报域模块", 3)
    add_table(doc, ["模块名称", "接口路径", "主要功能"], [
        ["申报计划管理", "/rpm/apply/plan", "计划 CRUD；发布/关闭/禁用/重开草稿；publishedOptions 供申报表单选用"],
        ["申报规则管理", "/rpm/apply/rule", "按项目类别、申报阶段配置校验规则；预算上限与表达式规则维护"],
        ["科研项目申报", "/rpm/project", "新建/编辑/删除；草稿→预申报→正式申报；成员列表与申报正文；项目导出"],
        ["申报经费预算表", "/rpm/project/applyBudget", "D01–D31/I01/I02 科目预算；万元录入/元存储；正式申报锁定后只读"],
    ])
    add_body(doc, "申报状态（apply_status）分为：0-草稿、1-预申报、2-正式申报。项目生命周期状态（project_status）包括 PREPARING（准备中）、APPROVING（审批中）、IN_PROGRESS（在研）、SUSPENDED（暂停）、COMPLETED（已结题）、CLOSED（已关闭）、ARCHIVED（已归档）等。审批通过后系统自动生成项目编号，格式为 RP+年份+类别+5位流水号。")

    add_heading(doc, "2.3.2 审批域模块", 3)
    add_table(doc, ["模块名称", "接口路径", "主要功能"], [
        ["审批管理（手工）", "/rpm/approval/manage", "待审列表、详情/历史、通过/驳回；formalApprovalChannel 区分审批页与流程中心"],
        ["Warm-Flow 工作流", "/workflow/task/*", "待办/已办办理；rpm_project_approval 等流程；统一办理页 /workflow/rpmFlow/handle"],
        ["状态变更申请", "/rpm/project/statusRequest", "暂停/恢复/关闭等状态变更发起与审批"],
        ["字段变更申请", "/rpm/project/changeRequest", "项目字段快照对比变更；成员变更走同一套审批"],
        ["项目终止申请", "/rpm/project/terminate", "终止申请、审批与恢复在研"],
        ["验收评审申请", "/rpm/project/acceptance", "待验收项目验收评审提交与审批"],
        ["归集报批申请", "changeRequest/collectionSubmit", "成果/经费等归集后的报批单提交"],
    ])
    add_body(doc, "审批域采用「手工审批 + 工作流待办」双通道设计：科研管理员可在审批管理页直接办理；部门负责人通过「我的待办」进入 Warm-Flow 统一办理页，按 flowCode 自动加载对应业务表单（立项审批、状态变更、字段变更等），流程办结后自动回写项目状态。")

    add_heading(doc, "2.3.3 在研域模块", 3)
    add_table(doc, ["模块名称", "接口路径", "主要功能"], [
        ["项目管理/工作台", "/rpm/project/dashboard/*", "在研概览、待办、趋势统计；单项目/批量管理卡片"],
        ["科研经费主表", "/rpm/project/budget", "预算 CRUD；overview；BUDVER 版本 submit/lock/revise"],
        ["科研经费明细", "/rpm/project/budget/item", "科目明细 CRUD；applyTable 批量保存；回算总预算"],
        ["预算执行流水", "/rpm/project/budgetExecution", "执行记录 CRUD；累计执行 ≤ 总预算（结题强校验）"],
        ["经费管理看板", "/rpm/project/budgetManage", "项目/全局看板；按月执行数据导出"],
        ["项目里程碑", "/rpm/project/milestone", "里程碑 CRUD；summary 汇总；结题需 FINAL_CLOSURE 类型已完成"],
        ["过程填报", "/rpm/project/periodRecord", "月度 MONTHLY/阶段 PHASE 记录；人员/设备明细；仅 IN_PROGRESS 可写"],
        ["成果登记", "/rpm/project/achievement", "成果 CRUD；统计；单项目导出；发布入口"],
        ["成果归集", "/rpm/project/achievementCollection", "组合/portfolio 汇总；跨项目/单项目导出"],
        ["项目材料", "/rpm/project/file", "文档类型字典；附件元数据 CRUD（MinIO）；结题必填类型校验"],
    ])
    add_body(doc, "在研域模块统一接入项目状态守卫：写操作要求 project_status 为 IN_PROGRESS（在研）；读操作允许在研与已结题/归档项目查看历史数据。结题前系统强制校验：至少 1 条成果登记；材料类型 ACCEPT_MATERIAL_LIST（验收材料清单）、TECH_NOVELTY_SEARCH（科技查新报告）各至少 1 个附件；里程碑含已完成 FINAL_CLOSURE 类型；预算执行累计不超过总预算。")

    add_heading(doc, "2.3.4 结题与归档模块", 3)
    add_table(doc, ["模块名称", "接口路径", "主要功能"], [
        ["结题申请", "PUT /rpm/project/submit/complete/{id}", "前置校验通过后提交结题，project_status→COMPLETED"],
        ["结题归档信息", "/rpm/project/closure/{id}", "结题后归档字段只读展示"],
        ["历史项目归档", "/rpm/projectArchive", "历史草稿新建/编辑/确认归档；结题项目资料补全（supplement 流程）"],
    ])

    add_heading(doc, "2.3.5 系统支撑", 3)
    add_bullets(doc, [
        "权限体系：rpm:* 业务权限 + workflow:task:* 流程权限；三角色矩阵（科研专员/部门负责人/科研管理员）；",
        "多租户：框架级多租户支持，MTWF Epic 完成 Warm-Flow 按租户流程发布巡检；",
        "数据导出：项目列表、过程记录、工时报表、成果等支持 Excel 导出；",
        "首页统计：真实统计卡片（在研/审批/结题数量）、近期事项、快捷入口按权限显示。",
    ])

    add_heading(doc, "2.4 研究过程及工作简述", 2)
    add_bullets(doc, [
        "2025 Q4—2026 Q1：完成框架选型、RPM 模块骨架、申报计划/规则/项目申报核心 CRUD；",
        "2026 Q1：集成 Warm-Flow，完成立项审批流程发布与统一办理页；建设审批管理、状态/变更申请模块；",
        "2026 Q2：在研模块群（里程碑、预算、预算执行、过程填报、成果、材料）逐模块交付；",
        "2026 Q2：结题门禁校验、历史项目归档、过程记录 TRACE-UI Epic 交付；",
        "2026 Q2：权限矩阵 SQL 补丁、P0 门禁脚本、集成验收脚本、演示账号与演示数据配置；",
        "全程：24 张业务表 DDL、幂等 SQL 补丁、130+ 单元测试、全生命周期验收文档编制。",
    ])

    add_heading(doc, "2.5 研究成果分析", 2)
    add_body(doc, "第一子项已形成可运行、可验收的业务平台。系统共建设 22 个后端 Controller、26 个以上前端功能页面、24 张科研业务表。集成验收脚本 rpm_integration_acceptance.ps1 覆盖 P0 门禁、MTWF 租户流程巡检、API 串行验收、在研冒烟、过程追溯只读冒烟等，执行结果 13/13 通过。P0 门禁脚本 rpm_p0_guard.ps1 可一键验证 HTTP 服务、流程发布、主库权限补丁与从库健康状态。")

    add_heading(doc, "2.6 本章小结", 2)
    add_body(doc, "第一子项完成了科研课题全生命周期业务流程平台建设，覆盖申报、审批、在研、结题四大业务域共 20 余个功能模块，解决了各环节分散管理、权限不清、结题难校验等问题，为第二子项的智能解析与数据归集提供了稳定业务载体。")

    doc.add_page_break()

    # Section 3
    add_heading(doc, "3 第二子项研究", 1)
    add_heading(doc, "3.1 研究目的", 2)
    add_body(doc, "在业务流程平台基础上，研究申报表智能识别、非结构化附件统一存储与过程数据归集技术，降低申报录入成本，提升资料管理规范性和全过程数据可追溯性。")

    add_heading(doc, "3.2 研究现状", 2)
    add_body(doc, "传统申报依赖人工逐项录入 Word 申报表，封面 4 项、正文 8 段、成员表（最多 8 人，职称/职务分列）、预算表（D01–D31 等科目）结构复杂，单次录入耗时 30–60 分钟且易出错。过程材料以文件夹或邮件附件形式分散保存，缺少与项目 ID 的强关联。流程节点审批记录与业务事件（里程碑变更、预算执行、材料上传等）缺少统一时间线视图，管理审计困难。")

    add_heading(doc, "3.3 研究内容", 2)

    add_heading(doc, "3.3.1 申报表智能解析", 3)
    add_body(doc, "设计 IApplyFormParser 可插拔接口，分别实现 DOC（Word 97-2003）、DOCX、PDF 三类解析器，采用 Strategy 模式便于后续 OCR/AI 扩展。解析能力覆盖：")
    add_bullets(doc, [
        "封面 4 项：项目名称、申报单位、负责人、填报日期等；",
        "正文 8 段：研究背景与必要性、研究基础、进度安排、预期目标、技术路线、创新点、预期效益、关键词等；",
        "成员表：最多 8 人，职称与职务严格分列识别；",
        "预算表：D17/D18/D16 等行识别，前端 merge 后调用 applyBudget/save 持久化。",
    ])
    add_body(doc, "核心设计原则：parse 仅是「数据提取 + 建议合并」，不直接落库、不触发状态流转。仅 apply_status=0（草稿）项目允许调用 parse 接口；正式提交仍走 IRpmApplyValidationService 全量规则（计划窗口、预算上限、表达式规则、成员校验等），确保智能辅助不绕过合规门禁。")

    add_heading(doc, "3.3.2 MinIO 附件统一管理", 3)
    add_body(doc, "基于 RuoYi-Vue-Plus 框架 OSS 模块，接入 MinIO 对象存储（桶名 rpm），实现申报附件、计划附件、项目材料、用户头像等全场景文件管理。私有桶采用预签名 URL（默认 86400 秒有效期）供浏览器预览与下载。前端 FileUpload 组件统一替换，集成验收脚本 rpm_minio_oss_acceptance.ps1 验证 13/13 通过。")

    add_heading(doc, "3.3.3 过程记录时间线聚合（TRACE-UI Epic）", 3)
    add_body(doc, "将项目全生命周期事件统一聚合为过程记录，支持跨项目列表与单项目时间线两种视图，支持 Excel 导出。共 17 类 traceType：")
    add_body(doc, "STATUS_LOG（状态日志）、APPROVAL（审批记录）、WORKFLOW_TASK（工作流任务）、STATUS_REQUEST（状态变更申请）、CHANGE_REQUEST（字段变更申请）、TERMINATE_REQUEST（终止申请）、ACCEPTANCE_REVIEW（验收评审）、BUDGET_REVISION（预算版本修订）、MILESTONE（里程碑）、PERIOD_RECORD（过程填报）、PROJECT_FILE（项目材料）、ACHIEVEMENT（成果登记）、BUDGET_EXEC（预算执行）、ARCHIVE（归档）、CLOSURE_APPLY（结题申请）、TERMINATE_RESTORE（终止恢复）、TERMINATE_EFFECT（终止生效）。")

    add_heading(doc, "3.3.4 外扩 Epic 能力", 3)
    add_table(doc, ["Epic 代号", "名称", "实现说明"], [
        ["TIME", "工时报表", "基于过程填报人员明细，按项目/月份汇总工时，支持导出"],
        ["MSG", "月度填报提醒", "Scheduler 定时任务 + SSE 站内信；可扩展 SMS/云之家"],
        ["BUDVER", "预算版本管理", "submit→lock→revise 版本链，支持预算修订追溯"],
        ["MTWF", "多租户×Warm-Flow", "三条 RPM 流程按租户发布与巡检 gate"],
        ["TRACE-UI", "流程时间线增强", "Warm-Flow 节点 + 流程图跳转 + 17 类事件聚合 UI"],
    ])

    add_heading(doc, "3.4 研究过程及工作简述", 2)
    add_bullets(doc, [
        "解析器架构：RpmApplyFormDocxParser、RpmApplyFormDocParser、RpmApplyFormPdfBoxParser 分别实现 IApplyFormParser；",
        "段落边界算法：findSectionHeaderIndex + refreshSectionBoundaries 避免字段串段；",
        "前端联调：申报弹窗「从申报附件识别填充」按钮，支持字段选择性覆盖 merge；",
        "MinIO 联调：dev/prod yml 配置、docker-compose 账号、预签名策略与 FileUpload 组件替换；",
        "Epic 交付：TIME/MSG/BUDVER/MTWF/TRACE-UI 五项扩展全部 done 并登记验收。",
    ])

    add_heading(doc, "3.5 研究成果分析", 2)
    add_body(doc, "第二子项主要成果：申报表智能解析 MVP 支持 DOC/DOCX/PDF 三种格式，草稿阶段一键填充；MinIO 附件全场景闭环；17 类过程事件聚合与 Excel 导出；5 项 Epic 扩展全部交付。申报表解析可将单次录入时间从 30–60 分钟缩短至 5–10 分钟（识别后人工核对修正）；过程记录聚合为管理审计和结题验收提供了完整、可导出的证据链。")

    add_heading(doc, "3.6 本章小结", 2)
    add_body(doc, "第二子项实现了申报智能识别、附件统一管理与过程数据归集，与第一子项业务流程平台协同，形成了「规范流程 + 智能录入 + 全程留痕」的整体解决方案。")

    doc.add_page_break()

    # Section 4
    add_heading(doc, "4 项目主要创新点和技术成果", 1)
    add_heading(doc, "4.1 项目创新点", 2)
    add_bullets(doc, [
        "申报合规引擎：计划时间窗、预算上限、规则表达式与申报阶段绑定，草稿宽松保存、正式严格校验的分层门禁；",
        "申报表智能解析：面向本单位样表定制 DOC/DOCX/PDF 结构化解析，IApplyFormParser 可插拔架构；",
        "工作流—业务一体化：Warm-Flow 统一办理页适配多 flowCode，流程办结自动回写项目状态；",
        "全过程归集与追溯：17 类过程事件统一聚合，从申报到结题全链路可视化；",
        "角色化精细治理：专员/负责人/管理员权限矩阵 + 工作流二次鉴权；",
        "结题门禁自动化：里程碑/成果/材料/预算执行多维度系统自动校验，减少人工核对。",
    ])

    add_heading(doc, "4.2 主要技术成果", 2)
    add_heading(doc, "4.2.1 科技论文", 3)
    add_body(doc, "暂无公开发表科技论文。（系统建设类项目，成果以软件平台及技术文档为主。）")

    add_heading(doc, "4.2.2 专利", 3)
    add_body(doc, "暂无授权专利。（后续可根据解析算法、过程追溯聚合方法等提炼知识产权。）")

    add_heading(doc, "4.2.3 QC 成果", 3)
    add_body(doc, "暂无正式 QC 小组注册成果。")

    add_body(doc, "软件与技术文档成果（本项目核心交付物）：")
    add_table(doc, ["序号", "成果名称", "成果形式", "说明"], [
        ["1", "科研项目管理系统（RPM）", "可运行软件", "22 Controller、26+ 页面、24 张业务表"],
        ["2", "系统技术文档", "文档", "全生命周期验收、权限矩阵、解析指南、路线图等"],
        ["3", "数据库设计与脚本", "SQL", "幂等补丁、菜单权限种子、演示数据"],
        ["4", "自动化验收脚本", "PowerShell", "P0 门禁、集成验收 13/13、解析冒烟"],
        ["5", "单元测试集", "JUnit", "ruoyi-rpm 模块 130+ 用例通过"],
    ])
    add_body(doc, "关键技术栈：Spring Boot 3、MyBatis-Plus、MySQL 主从库、MinIO、Redis/Redisson、Sa-Token、Warm-Flow、Vue3、TypeScript、Element Plus、ECharts、Apache POI、PDFBox。")

    doc.add_page_break()

    # Section 5
    add_heading(doc, "5 科研费用使用情况", 1)
    add_body(doc, "（请按项目财务台账填实，以下为格式模板）")
    add_table(doc, ["费用科目", "预算金额（万元）", "实际使用（万元）", "说明"], [
        ["人工费", "—", "—", "项目组开发实施"],
        ["设备与软件", "—", "—", "服务器、开发环境等"],
        ["材料费", "—", "—", "—"],
        ["测试化验加工费", "—", "—", "—"],
        ["其他", "—", "—", "—"],
        ["合计", "—", "—", "—"],
    ])

    # Section 6
    add_heading(doc, "6 主要结论及建议", 1)
    add_heading(doc, "6.1 主要结论", 2)
    add_bullets(doc, [
        "本项目按期完成了「科研项目管理系统」建设，实现了科研课题申报—审批—在研—结题/归档全生命周期在线管理目标；",
        "系统采用 Spring Boot 3 + Vue3 前后端分离架构，22 个 Controller、24 张业务表、26 个以上功能页面，模块边界清晰，具备持续扩展能力；",
        "第一子项业务流程平台与第二子项智能解析及数据归集能力协同生效，集成验收 13/13 通过，单元测试 130+ 通过；",
        "项目在申报合规引擎、申报表智能解析、工作流业务一体化、结题门禁自动化和全过程追溯方面形成了具有应用价值的工程化成果。",
    ])

    add_heading(doc, "6.2 建议", 2)
    add_bullets(doc, [
        "生产部署：完成 MinIO 生产桶策略加固、数据库连接池优化后正式上线；",
        "协同拓展：优先推进云之家消息推送与待办通知对接，缩短审批响应周期；",
        "移动赋能：基于现有 REST API 与 Sa-Token JWT 鉴权，分阶段建设 H5/小程序移动端；",
        "系统互联：按预留接口规范与人事、财务等周边系统开展联调与数据对账；",
        "运维保障：建立角色权限变更、流程定义发布、SQL 补丁执行的标准操作规程；",
        "推广应用：先在技术创新中心试点运行，收集用户反馈后逐步推广至全院科研管理场景。",
    ])

    add_heading(doc, "6.3 后续可拓展项（规划）", 2)
    add_body(doc, "本项目在交付全生命周期核心能力的同时，已从架构层面预留与云之家、移动端、人事/财务等周边系统的对接能力。下列拓展项按优先级与现有代码基础排列，便于结题后持续迭代。")

    add_heading(doc, "6.3.1 云之家协同对接", 3)
    add_body(doc, "MSG Epic 已交付消息通道抽象层，当前生产环境默认启用 SSE 站内信与 LOG 日志通道；云之家（YUNZHIJIA）、短信（SMS）通道已在代码中注册占位，Webhook 通道可用于云之家网关或自建消息中转服务。")
    add_bullets(doc, [
        "待办与审批通知：立项审批、状态变更、字段变更等待办节点办结/超期时，经 RpmMessageDispatchService 推送至云之家工作通知；",
        "月度填报提醒：RpmProjectPeriodReminderScheduler 已支持每月 5 日/10 日两次提醒（生产 cron 可配置），联调完成后将 channels 扩展为 SSE,YUNZHIJIA 或 WEBHOOK；",
        "Webhook 中转：rpm.message.webhook 配置 URL 与 HMAC-SHA256 签名（X-Rpm-Signature），由中间网关转发至云之家 OpenAPI；",
        "云之家原生 SDK：RpmYunzhijiaMessageChannel 预留正式 OpenAPI 对接位，待获取 appId/secret 后实现 send 方法；",
        "单点登录（可选）：结合框架 JustAuth/SSO 扩展，实现云之家账号与 RPM 用户映射，减少重复登录。",
    ])

    add_heading(doc, "6.3.2 移动端建设", 3)
    add_body(doc, "系统后端已采用标准 RESTful API + Sa-Token JWT 无状态鉴权，天然支持移动端/第三方客户端调用；前端当前为 Vue3 PC 管理端，移动端可作为独立迭代方向。")
    add_bullets(doc, [
        "一期（H5 响应式）：对待办办理、过程填报、里程碑查看、消息通知等高频页面做移动端适配，复用现有 /workflow/task/*、/rpm/project/periodRecord/* 等接口；",
        "二期（小程序/uni-app）：建设轻量办理端，支持扫码进入项目、拍照上传过程材料、审批一键通过/驳回；",
        "三期（离线能力）：过程填报草稿本地缓存、弱网环境附件队列上传（仍经 MinIO 预签名）；",
        "安全约束：移动端沿用 RBAC 权限标识与数据权限插件，敏感接口可启用框架 API 加密（AES+RSA）策略。",
    ])

    add_heading(doc, "6.3.3 预留接口与开放能力", 3)
    add_body(doc, "系统在模块划分与配置项设计上预留了多项对外集成接口，降低后续联调改造成本：")
    add_table(doc, ["预留能力", "配置/代码落点", "用途"], [
        ["OpenAPI 文档", "springdoc.api-docs（框架级）", "对外发布 Swagger 接口文档，供财务/人事等系统查阅"],
        ["Webhook 出站", "rpm.message.webhook.*", "消息、提醒、状态变更事件推送至外部网关"],
        ["人事主数据", "rpm.hr.external.* + RpmHrMasterDataProvider", "预算锁定前同步项目负责人与人事主数据"],
        ["消息多通道", "RpmMessageChannelType 枚举", "SSE/WEBHOOK/YUNZHIJIA/SMS 可插拔扩展"],
        ["申报解析器", "IApplyFormParser 策略接口", "PDF/OCR/AI 等新格式即插即用"],
        ["流程扩展字段", "Warm-Flow ext 字段", "流程实例携带业务扩展 JSON，便于跨系统关联"],
        ["项目外部来源", "rpm_project.entry_source", "区分 SYSTEM/HISTORICAL，支持外部系统导入项目"],
        ["过程追溯导出", "POST .../processTrace/export", "审计/归档场景批量导出 Excel 证据链"],
    ])

    add_heading(doc, "6.3.4 财务及其他系统联调", 3)
    add_body(doc, "科研经费管理是本系统核心模块之一，已与申报预算、预算执行、经费看板形成内部闭环；与单位财务核算系统的对接可在下列方向展开：")
    add_bullets(doc, [
        "财务系统联调：以预算执行流水（rpm_budget_execution）为对账基准，按项目编号/科目编码向财务系统推送执行明细或接收付款凭证回写；支持按月度/季度批量导出后与财务 ERP 对账；",
        "人事系统联调：BUDVER Epic 已预留 RpmExternalHrMasterDataProvider，配置 rpm.hr.external.enabled 与 baseUrl 后可对接人事主数据，自动校验项目负责人与组织关系；",
        "OA/云之家联调：审批待办双向同步——RPM 产生待办推送云之家，云之家办理结果回调 RPM 完成流程节点（经 Webhook 或专用回调 Controller）；",
        "档案系统联调：结题材料（MinIO OSS ID）与过程追溯导出包，按项目编号推送至电子档案系统，实现结题资料一键归档；",
        "数据交换原则：优先采用「RPM 为主、周边只读/增量回写」模式；跨库事务通过消息队列或定时对账任务保障最终一致，避免强耦合双写。",
    ])

    add_heading(doc, "6.3.5 拓展路线图建议", 3)
    add_table(doc, ["阶段", "时间建议", "重点内容", "前置条件"], [
        ["近期", "2026 Q3", "云之家 Webhook 联调、PDF/OCR 解析收尾", "MSG 通道配置、云之家网关 URL"],
        ["中期", "2026 Q4", "移动端 H5 待办/填报、人事主数据 HTTP 对接", "OpenAPI 文档发布、用户映射方案"],
        ["远期", "2027 H1", "财务执行对账接口、小程序办理端", "财务科目编码映射规范、对账规则确认"],
        ["可选", "2027+", "AI 辅助解析、全院多租户推广", "样表库积累、性能基线达标"],
    ])

    doc.add_page_break()

    # Appendix
    add_heading(doc, "附件：科研成果证明材料", 1)
    add_heading(doc, "一、科技论文", 2)
    add_body(doc, "暂无。")
    add_heading(doc, "二、专利技术", 2)
    add_body(doc, "暂无。")
    add_heading(doc, "三、QC 成果", 2)
    add_body(doc, "暂无。")
    add_body(doc, "建议附以下软件成果证明材料：")
    add_bullets(doc, [
        "系统运行截图（首页统计、申报管理、待办办理、过程追溯、经费看板等）；",
        "P0 门禁脚本执行结果（exit 0）；",
        "集成验收脚本通过记录（13/13 pass）；",
        "关键界面与数据库表结构说明；",
        "用户操作手册（如有）。",
    ])

    add_heading(doc, "附录 A：系统功能模块总览", 2)
    add_table(doc, ["业务域", "模块数", "代表模块"], [
        ["申报域", "4", "申报计划、申报规则、项目申报、申报预算"],
        ["审批域", "7", "审批管理、工作流待办、状态/变更/终止/验收申请"],
        ["在研域", "10", "里程碑、经费、预算执行、过程填报、成果、材料、看板"],
        ["结题域", "3", "结题申请、结题归档、历史项目补录"],
        ["智能与归集", "6", "申报表解析、MinIO 附件、过程追溯、5 Epic 扩展"],
    ])

    add_heading(doc, "附录 B：后续可拓展项一览", 2)
    add_table(doc, ["拓展方向", "当前基础", "规划目标"], [
        ["云之家协同", "YUNZHIJIA/SMS/Webhook 通道占位；月度提醒 Scheduler", "待办推送、填报提醒、SSO（可选）"],
        ["移动端", "REST API + JWT；22 个 Controller 就绪", "H5 响应式 → 小程序办理端"],
        ["人事联调", "rpm.hr.external.*；RpmHrMasterDataProvider", "负责人自动同步与组织校验"],
        ["财务联调", "预算执行流水、经费看板、Excel 导出", "执行明细推送/凭证回写、月度对账"],
        ["档案/OA", "MinIO 材料、过程追溯导出", "结题包推送电子档案、待办双向同步"],
        ["智能增强", "IApplyFormParser、OCR 配置项", "PDF/OCR 100% 覆盖、AI 辅助解析（可选）"],
    ])

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(str(OUTPUT))
    print(f"Generated: {OUTPUT}")


if __name__ == "__main__":
    build_document()
