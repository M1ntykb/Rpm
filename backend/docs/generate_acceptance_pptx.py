# -*- coding: utf-8 -*-
"""生成 RPM 科研项目管理系统验收汇报 PPTX"""

from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.util import Inches, Pt

OUTPUT = Path(__file__).parent / "RPM_Acceptance_Report.pptx"

# 配色
PRIMARY = RGBColor(0x1A, 0x56, 0xDB)      # 深蓝
PRIMARY_DARK = RGBColor(0x0F, 0x3A, 0x8C)
ACCENT = RGBColor(0x00, 0x96, 0x88)       # 青绿
TEXT = RGBColor(0x1E, 0x29, 0x3B)
TEXT_MUTED = RGBColor(0x64, 0x74, 0x8B)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
BG_LIGHT = RGBColor(0xF1, 0xF5, 0xF9)
SUCCESS = RGBColor(0x05, 0x96, 0x69)
WARN = RGBColor(0xD9, 0x77, 0x06)


def set_slide_bg(slide, color: RGBColor):
    fill = slide.background.fill
    fill.solid()
    fill.fore_color.rgb = color


def add_title_bar(slide, title: str, subtitle: str = ""):
    """顶部标题栏"""
    bar = slide.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.33), Inches(1.05))
    bar.fill.solid()
    bar.fill.fore_color.rgb = PRIMARY
    bar.line.fill.background()

    tb = slide.shapes.add_textbox(Inches(0.5), Inches(0.18), Inches(12), Inches(0.55))
    p = tb.text_frame.paragraphs[0]
    p.text = title
    p.font.size = Pt(26)
    p.font.bold = True
    p.font.color.rgb = WHITE

    if subtitle:
        sb = slide.shapes.add_textbox(Inches(0.5), Inches(0.72), Inches(12), Inches(0.3))
        sp = sb.text_frame.paragraphs[0]
        sp.text = subtitle
        sp.font.size = Pt(12)
        sp.font.color.rgb = RGBColor(0xBF, 0xDB, 0xFE)


def add_bullets(slide, items, left=0.55, top=1.35, width=12.2, height=5.8, font_size=16, line_spacing=1.25):
    box = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(width), Inches(height))
    tf = box.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = MSO_ANCHOR.TOP

    for i, item in enumerate(items):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        if isinstance(item, tuple):
            text, level = item
            p.level = level
        else:
            text, level = item, 0
        p.text = text
        p.font.size = Pt(font_size - level * 2)
        p.font.color.rgb = TEXT
        p.space_after = Pt(font_size * line_spacing * 0.35)
        if level == 0 and text.startswith("●"):
            p.text = text[1:].strip()
            p.level = 0


def add_table_slide(prs, title, headers, rows, col_widths=None):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, title)

    n_rows = len(rows) + 1
    n_cols = len(headers)
    table_shape = slide.shapes.add_table(n_rows, n_cols, Inches(0.4), Inches(1.25), Inches(12.5), Inches(0.4 * n_rows + 0.3))
    table = table_shape.table

    if col_widths:
        for i, w in enumerate(col_widths):
            table.columns[i].width = Inches(w)

    for j, h in enumerate(headers):
        cell = table.cell(0, j)
        cell.text = h
        cell.fill.solid()
        cell.fill.fore_color.rgb = PRIMARY
        for p in cell.text_frame.paragraphs:
            p.font.bold = True
            p.font.size = Pt(11)
            p.font.color.rgb = WHITE
            p.alignment = PP_ALIGN.CENTER

    for i, row in enumerate(rows):
        for j, val in enumerate(row):
            cell = table.cell(i + 1, j)
            cell.text = str(val)
            if j == 0:
                cell.fill.solid()
                cell.fill.fore_color.rgb = BG_LIGHT
            for p in cell.text_frame.paragraphs:
                p.font.size = Pt(10)
                p.font.color.rgb = TEXT
                if j >= 2:
                    p.alignment = PP_ALIGN.CENTER


def add_progress_cards(slide, cards, top=1.4):
    """cards: [(label, percent, status_color_name), ...]"""
    n = len(cards)
    card_w = 12.0 / n - 0.15
    for i, (label, pct, status) in enumerate(cards):
        left = 0.5 + i * (card_w + 0.15)
        shape = slide.shapes.add_shape(1, Inches(left), Inches(top), Inches(card_w), Inches(1.35))
        shape.fill.solid()
        shape.fill.fore_color.rgb = BG_LIGHT
        shape.line.color.rgb = RGBColor(0xE2, 0xE8, 0xF0)

        tb = slide.shapes.add_textbox(Inches(left + 0.15), Inches(top + 0.12), Inches(card_w - 0.3), Inches(0.5))
        p = tb.text_frame.paragraphs[0]
        p.text = label
        p.font.size = Pt(11)
        p.font.color.rgb = TEXT_MUTED

        pb = slide.shapes.add_textbox(Inches(left + 0.15), Inches(top + 0.55), Inches(card_w - 0.3), Inches(0.55))
        pp = pb.text_frame.paragraphs[0]
        pp.text = pct
        pp.font.size = Pt(22)
        pp.font.bold = True
        color = SUCCESS if status == "done" else (WARN if status == "partial" else PRIMARY)
        pp.font.color.rgb = color


def build():
    prs = Presentation()
    prs.slide_width = Inches(13.33)
    prs.slide_height = Inches(7.5)

    # ===== 封面 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, PRIMARY_DARK)
    # 装饰条
    deco = slide.shapes.add_shape(1, Inches(0), Inches(5.8), Inches(13.33), Inches(0.08))
    deco.fill.solid()
    deco.fill.fore_color.rgb = ACCENT
    deco.line.fill.background()

    t1 = slide.shapes.add_textbox(Inches(0.8), Inches(2.0), Inches(11.5), Inches(1.2))
    p = t1.text_frame.paragraphs[0]
    p.text = "科研项目管理系统"
    p.font.size = Pt(44)
    p.font.bold = True
    p.font.color.rgb = WHITE

    t2 = slide.shapes.add_textbox(Inches(0.8), Inches(3.2), Inches(11.5), Inches(0.6))
    p2 = t2.text_frame.paragraphs[0]
    p2.text = "项目验收汇报"
    p2.font.size = Pt(28)
    p2.font.color.rgb = RGBColor(0x93, 0xC5, 0xFD)

    t3 = slide.shapes.add_textbox(Inches(0.8), Inches(4.2), Inches(11.5), Inches(1.0))
    for i, line in enumerate([
        "基于 RuoYi-Vue-Plus 5.x  ·  Vue3 + Spring Boot 3",
        "汇报日期：2026 年 6 月",
    ]):
        para = t3.text_frame.paragraphs[0] if i == 0 else t3.text_frame.add_paragraph()
        para.text = line
        para.font.size = Pt(14)
        para.font.color.rgb = RGBColor(0xCB, 0xE5, 0xFF)
        para.space_after = Pt(6)

    # ===== 目录 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "汇报目录")
    add_bullets(slide, [
        "01  项目概述与技术架构",
        "02  建设成果总览",
        "03  模块实现程度矩阵",
        "04  核心功能详解（申报 · 在研 · 经费 · 审批 · 收尾）",
        "05  权限体系与质量保障",
        "06  部署验收状态",
        "07  未来拓展方向",
        "08  总结与建议",
    ], font_size=20, top=1.5)

    # ===== 项目概述 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "01  项目概述", "Project Overview")
    add_bullets(slide, [
        "● 建设目标",
        ("覆盖科研项目全生命周期：立项申报 → 在研执行 → 经费管控 → 成果归集 → 结题归档", 1),
        ("实现申报计划、审批流程、过程留痕、权限分级的数字化管理", 1),
        "● 技术底座",
        ("后端：Spring Boot 3.4 + MyBatis-Plus + Sa-Token + Warm-Flow 工作流", 1),
        ("前端：Vue 3 + TypeScript + Element Plus（plus-ui-ts）", 1),
        ("数据：MySQL 主从双库（主库系统/菜单，从库 rpm_research_project 业务表 24+ 张）", 1),
        "● 业务规模（截至 2026-06）",
        ("RPM 菜单 105 项 · 工作流定义 6 条 · 演示/生产项目 19 条", 1),
        ("三类科研角色：科研专员 / 部门负责人 / 科研管理员", 1),
    ])

    # ===== 技术架构 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "01  技术架构", "Technical Architecture")
    add_bullets(slide, [
        "● 分层架构",
        ("表现层：plus-ui-ts 动态路由 + 权限指令 + 品牌化首页", 1),
        ("业务层：ruoyi-modules/ruoyi-rpm（25+ Controller，统一在研/结题校验）", 1),
        ("流程层：ruoyi-workflow + 科研统一办理页 /workflow/rpmFlow/handle", 1),
        ("数据层：dynamic-datasource 主从切换 + 幂等 SQL 补丁体系", 1),
        "● 关键设计",
        ("项目状态机：PREPARING → APPROVING → IN_PROGRESS → COMPLETED/CLOSED/ARCHIVED", 1),
        ("过程留痕：17 类 traceType 聚合时间线 + Excel 导出", 1),
        ("自动化验收：P0 门禁 + 集成验收脚本 8/8 通过", 1),
    ])

    # ===== 建设成果总览 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "02  建设成果总览", "Key Achievements")
    add_progress_cards(slide, [
        ("申报立项链路", "100%", "done"),
        ("在研执行模块", "95%", "done"),
        ("经费管理看板", "95%", "done"),
        ("审批工作流", "95%", "done"),
        ("结题与归档", "90%", "done"),
        ("自动化验收", "100%", "done"),
    ])
    add_bullets(slide, [
        "● 已实现从「申报计划维护」到「结题归档」的完整业务闭环",
        "● 前端 31+ 业务页面，后端 25+ REST 接口模块",
        "● 远程主从库全量同步完成，本机代理 + 远程库联调验收 8/8 通过",
        "● 系统品牌化：标题「科研项目管理系统」，首页统计与快捷入口真实数据驱动",
    ], top=3.0, font_size=15)

    # ===== 模块实现矩阵 =====
    add_table_slide(
        prs,
        "03  模块实现程度矩阵",
        ["业务模块", "核心能力", "完成度", "说明"],
        [
            ["申报计划/规则", "CRUD、发布/截止/停用", "100%", "计划时间窗与规则表达式校验"],
            ["项目申报", "草稿/预申报/正式申报、成员与预算", "100%", "申报表单解析、编号自动生成"],
            ["立项审批", "Warm-Flow + 审批管理双路径", "95%", "统一办理页、权限已加固"],
            ["里程碑管理", "节点 CRUD、结题强校验", "100%", "FINAL_CLOSURE 类型校验"],
            ["月度/阶段填报", "MONTHLY/PHASE + 自动提醒", "100%", "5日/10日 SSE 站内信提醒"],
            ["预算与执行", "主表/明细/执行流水", "100%", "结题时执行额 ≤ 总预算校验"],
            ["经费管理看板", "Dashboard、按月归集、Excel 导出", "95%", "近 12 个月执行汇总"],
            ["成果登记/归集", "多类型成果 + 汇总导出", "100%", "结题前至少一条成果"],
            ["项目材料", "8 类材料类型、分阶段上传", "100%", "结题强校验验收清单与查新"],
            ["字段/状态变更", "申请单 + 工作流审批", "95%", "快照对比、流程回写"],
            ["过程记录", "17 类 traceType 时间线", "100%", "只读聚合 + 超管导出"],
            ["历史项目归档", "补录草稿、资料补全", "90%", "HISTORICAL 入口与确认归档"],
            ["项目验收/终止", "验收评审、终止恢复", "90%", "工作流 handler 已接入"],
        ],
        col_widths=[2.2, 3.5, 1.0, 5.8],
    )

    # ===== 申报与立项 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "04  核心功能 · 申报与立项", "Application & Approval")
    add_bullets(slide, [
        "● 申报计划与规则在线维护（/rpm/apply/plan、/rpm/apply/rule）",
        "● 项目全生命周期状态：草稿 → 预申报 → 正式申报 → 审批中 → 在研",
        "● 提交校验：计划状态、时间窗、预算上限、规则表达式",
        "● 项目组主要成员持久化（rpm_project_member，DECL 角色）",
        "● 审批通过自动生成项目编号：RP + 年份 + 类别 + 5 位流水",
        "● 正式申报触发 Warm-Flow 流程 rpm_project_approval，办结回写项目状态",
        "● 审批管理页支持手工审批通道，与待办双路径并存（formalApprovalChannel）",
    ], font_size=15)

    # ===== 在研管理 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "04  核心功能 · 在研执行管理", "In-Progress Management")
    add_bullets(slide, [
        "● 里程碑：/rpm/project/milestone，结题需全部完成 + FINAL_CLOSURE 节点",
        "● 月度/阶段填报：/rpm/project/periodRecord，同一项目同一自然月唯一月度记录",
        "● 成果登记：/rpm/project/achievement（PAPER/PATENT 等类型）",
        "● 项目材料：/rpm/project/file，按立项/执行/验收阶段分组，OSS 存储",
        "● 字段变更申请：预算/负责人/期限/任务等字段级变更 + 审批闭环",
        "● 状态变更申请：挂起/恢复/关闭等，遵循 RpmProjectStatusRequestTransitionRules",
        "● 统一在研校验：ensureInProgress / ensureNotCompleted 守卫写操作",
    ], font_size=15)

    # ===== 经费管理 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "04  核心功能 · 经费管理", "Budget & Finance")
    add_bullets(slide, [
        "● 推荐操作路径（已文档化）：",
        ("立项前：申报经费预算 /rpm/project/applyBudget", 1),
        ("在研：科研经费主表/明细 /rpm/project/budget、/budget/item", 1),
        ("在研：预算执行流水 /rpm/project/budgetExecution", 1),
        ("分析：经费管理看板 /rpm/project/budgetManage（Dashboard + 导出）", 1),
        "● 经费看板：预算总额、执行累计、近 12 个月按月归集（含累计列）",
        "● 支持「导出按月归集」Excel，参数 recentExecMonths 可调（1~36 月）",
        "● 成果归集：/rpm/project/achievementCollection 汇总查询与导出",
        "● 已结题/归档项目：经费数据只读，在研项目可维护",
    ], font_size=15)

    # ===== 审批与工作流 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "04  核心功能 · 审批与工作流", "Workflow Integration")
    add_bullets(slide, [
        "● 已发布科研流程 6 条：立项审批、状态变更、字段变更、验收等",
        "● 统一办理页：/workflow/rpmFlow/handle/index（flowCode 以 rpm_ 开头自动路由）",
        "● 三类角色权限矩阵：rpm_specialist / rpm_manager / rpm_admin",
        "● 工作流权限加固：workflow:task:list/approve/monitor/start",
        "● 阶段二 E2E 脚本：状态变更、字段变更工作流 HTTP 验收已通过",
        "● 过程留痕 17 类：STATUS_LOG、APPROVAL、WORKFLOW_TASK、MILESTONE 等",
    ], font_size=15)

    # ===== 收尾与归档 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "04  核心功能 · 结题与归档", "Closure & Archive")
    add_bullets(slide, [
        "● 结题申请 PUT /rpm/project/submit/complete/{id}，多重前置校验：",
        ("里程碑全部完成（含 FINAL_CLOSURE）", 1),
        ("至少一条成果登记", 1),
        ("预算执行累计 ≤ 总预算", 1),
        ("验收资料清单（ACCEPT_MATERIAL_LIST）与科技查新（TECH_NOVELTY_SEARCH）各 ≥1 附件", 1),
        "● 结题归档信息只读展示：/rpm/project/closure/{id}",
        "● 历史项目归档：补录草稿、资料补全、确认归档（HISTORICAL → ARCHIVED）",
        "● 项目终止与恢复：terminate 模块 + 工作流 handler",
        "● 项目管理页：在研/归档 Tab、指标卡、Stitch 风格 UI 美化",
    ], font_size=14)

    # ===== 权限体系 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "05  权限体系与角色设计", "RBAC & Roles")
    add_bullets(slide, [
        "● 演示账号（密码 123456）：rpm_specialist / rpm_manager / rpm_admin",
        "● 科研专员（2001）：申报编辑、在研数据维护、待办列表",
        "● 部门负责人（2002）：审批办理、rpm:approval:* 权限",
        "● 科研管理员（2003）：全业务管理 + 审批兜底",
        "● 权限一致性脚本：rpm_permission_consistency_check.sql（段 1~5 OK）",
        "● 菜单 105 项 RPM 权限已绑定角色，支持按机构数据范围过滤",
    ], font_size=15)

    # ===== 质量保障 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "05  自动化验收与质量保障", "Quality Assurance")
    add_bullets(slide, [
        "● P0 一键门禁：rpm_p0_guard.ps1（HTTP + 主库 gate_* + 从库健康）",
        "● 集成验收：rpm_integration_acceptance.ps1（8/8 通过）",
        "● 在研三模块冒烟：里程碑 / 预算执行 / 成果登记（四角色 HTTP 200）",
        "● 阶段二 E2E：预申报/正式申报/结题 submit + 工作流驳回/撤销/通过",
        "● CI：.github/workflows/rpm-p0-guard.yml（PR DryRun + 可选完整门禁）",
        "● 文档：rpm_lifecycle_acceptance.md 全生命周期验收手册",
    ], font_size=15)

    # ===== 部署状态 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "06  部署与环境验收状态", "Deployment Status")
    add_bullets(slide, [
        "● 本机开发环境：前后端可正常启动，验证码与接口可用",
        "● 远程 MySQL（172.16.17.102）：主从库 59+29 表全量同步完成",
        "● 远程数据对齐：sys_user 15、rpm 菜单 105、flow_definition 6、rpm_project 19",
        "● 联调验收：本机 ruoyi-admin 代理 + 远程库 → integration 8/8 通过",
        "● 待运维配合：确认生产网关/前端真实入口，发布或重启集成 RPM 的服务",
        "● 远程修复方案：application-prod-remote-override.yml + jar 重启即可",
    ], font_size=15)

    # ===== 未来拓展 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, WHITE)
    add_title_bar(slide, "07  未来可拓展方向", "Future Roadmap")
    add_bullets(slide, [
        "● 外部集成（概要设计预留）",
        ("云之家消息推送、短信通知、移动端 H5/小程序", 1),
        "● 智能化增强",
        ("OCR：扫描 PDF 稳定识别申报成员（当前优先 docx 解析）", 1),
        ("申报表单 ApplyFormCorePanel 完整组件化重构", 1),
        "● 业务深化",
        ("负责人与人事主数据对接", 1),
        ("工时报表与月度填报数据打通", 1),
        ("历史归档编辑页「成果」Tab 补全", 1),
        ("经费入口「推荐路径」引导文案（P1 体验项）", 1),
        "● 运维与架构",
        ("多租户 Warm-Flow 按租户发布专项验证", 1),
        ("微服务架构（mine-gateway/mine-main）与 RPM 模块深度集成", 1),
    ], font_size=14)

    # ===== 总结 =====
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_slide_bg(slide, PRIMARY_DARK)
    t1 = slide.shapes.add_textbox(Inches(0.8), Inches(1.5), Inches(11.5), Inches(0.8))
    p = t1.text_frame.paragraphs[0]
    p.text = "08  总结与验收建议"
    p.font.size = Pt(32)
    p.font.bold = True
    p.font.color.rgb = WHITE

    summary_box = slide.shapes.add_textbox(Inches(0.8), Inches(2.5), Inches(11.5), Inches(4.0))
    tf = summary_box.text_frame
    lines = [
        "✓ 科研项目管理系统已具备全生命周期核心业务能力，模块完成度 90%~100%",
        "✓ 申报、审批、在研、经费、成果、结题、归档链路均已实现并联调通过",
        "✓ 自动化验收体系完备，P0 门禁与集成脚本可作为持续回归基线",
        "✓ 数据库与权限补丁体系完善，支持幂等部署与多环境迁移",
        "",
        "建议验收重点：按 rpm_lifecycle_acceptance.md 执行超级管理员手工步骤 1~9",
        "剩余工作主要为生产环境服务发布与网关入口确认，非业务功能缺失",
    ]
    for i, line in enumerate(lines):
        para = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        para.text = line
        para.font.size = Pt(16 if line else 10)
        para.font.color.rgb = RGBColor(0xE0, 0xF2, 0xFE)
        para.space_after = Pt(10)

    thanks = slide.shapes.add_textbox(Inches(0.8), Inches(6.3), Inches(11.5), Inches(0.5))
    tp = thanks.text_frame.paragraphs[0]
    tp.text = "感谢审阅  ·  科研项目管理系统"
    tp.font.size = Pt(18)
    tp.font.color.rgb = ACCENT

    prs.save(str(OUTPUT))
    print(f"Generated: {OUTPUT}")


if __name__ == "__main__":
    build()
