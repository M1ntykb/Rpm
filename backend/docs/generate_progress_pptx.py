# -*- coding: utf-8 -*-
"""生成对标泛微/金蝶结构的进展汇报 PPTX（v2）"""

from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.util import Inches, Pt

OUTPUT = Path(__file__).parent / "RPM_Progress_Report.pptx"
SCREENSHOTS = Path(__file__).parent / "screenshots"

PRIMARY = RGBColor(0x1A, 0x56, 0xDB)
PRIMARY_DARK = RGBColor(0x0F, 0x3A, 0x8C)
ACCENT = RGBColor(0x00, 0x96, 0x88)
TEXT = RGBColor(0x1E, 0x29, 0x3B)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
BG_LIGHT = RGBColor(0xF1, 0xF5, 0xF9)
GRAY = RGBColor(0x94, 0xA3, 0xB8)


def set_bg(slide, color):
    slide.background.fill.solid()
    slide.background.fill.fore_color.rgb = color


def bar_title(slide, title, sub=""):
    bar = slide.shapes.add_shape(1, Inches(0), Inches(0), Inches(13.33), Inches(1.05))
    bar.fill.solid()
    bar.fill.fore_color.rgb = PRIMARY
    bar.line.fill.background()
    tb = slide.shapes.add_textbox(Inches(0.5), Inches(0.2), Inches(12), Inches(0.6))
    tb.text_frame.paragraphs[0].text = title
    tb.text_frame.paragraphs[0].font.size = Pt(26)
    tb.text_frame.paragraphs[0].font.bold = True
    tb.text_frame.paragraphs[0].font.color.rgb = WHITE
    if sub:
        sb = slide.shapes.add_textbox(Inches(0.5), Inches(0.72), Inches(12), Inches(0.3))
        sb.text_frame.paragraphs[0].text = sub
        sb.text_frame.paragraphs[0].font.size = Pt(12)
        sb.text_frame.paragraphs[0].font.color.rgb = RGBColor(0xBF, 0xDB, 0xFE)


def bullets(slide, items, top=1.35, fs=15):
    box = slide.shapes.add_textbox(Inches(0.55), Inches(top), Inches(12.2), Inches(5.8))
    tf = box.text_frame
    tf.word_wrap = True
    for i, t in enumerate(items):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        if isinstance(t, tuple):
            text, lvl = t
            p.level = lvl
        else:
            text, lvl = t, 0
        p.text = text
        p.font.size = Pt(fs - lvl * 2)
        p.font.color.rgb = TEXT


def table_slide(prs, title, headers, rows, widths=None):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(slide, WHITE)
    bar_title(slide, title)
    t = slide.shapes.add_table(len(rows) + 1, len(headers), Inches(0.35), Inches(1.2), Inches(12.6), Inches(0.35 * (len(rows) + 2)))
    tbl = t.table
    if widths:
        for i, w in enumerate(widths):
            tbl.columns[i].width = Inches(w)
    for j, h in enumerate(headers):
        c = tbl.cell(0, j)
        c.text = h
        for p in c.text_frame.paragraphs:
            p.font.bold = True
            p.font.size = Pt(10)
    for i, row in enumerate(rows):
        for j, v in enumerate(row):
            c = tbl.cell(i + 1, j)
            c.text = str(v)
            for p in c.text_frame.paragraphs:
                p.font.size = Pt(9)


def add_screenshot(slide, image_path: Path, caption: str = "", top=1.25):
    """插入实际截图；文件不存在时回退为占位框"""
    if image_path.exists():
        slide.shapes.add_picture(str(image_path), Inches(0.55), Inches(top), width=Inches(12.2))
        if caption:
            tb = slide.shapes.add_textbox(Inches(0.55), Inches(top + 4.85), Inches(12.2), Inches(0.45))
            p = tb.text_frame.paragraphs[0]
            p.text = caption
            p.font.size = Pt(11)
            p.font.color.rgb = TEXT
            p.alignment = PP_ALIGN.CENTER
        return
    screenshot_placeholder(slide, caption or image_path.name, top=top)


def screenshot_placeholder(slide, label, top=2.0):
    rect = slide.shapes.add_shape(1, Inches(1.2), Inches(top), Inches(10.9), Inches(4.2))
    rect.fill.solid()
    rect.fill.fore_color.rgb = BG_LIGHT
    rect.line.color.rgb = GRAY
    rect.line.width = Pt(1)
    tb = slide.shapes.add_textbox(Inches(1.2), Inches(top + 1.7), Inches(10.9), Inches(0.8))
    p = tb.text_frame.paragraphs[0]
    p.text = f"【截图占位】{label}"
    p.font.size = Pt(18)
    p.font.color.rgb = GRAY
    p.alignment = PP_ALIGN.CENTER


def build():
    prs = Presentation()
    prs.slide_width = Inches(13.33)
    prs.slide_height = Inches(7.5)

    # 封面
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, PRIMARY_DARK)
    deco = s.shapes.add_shape(1, 0, Inches(5.8), Inches(13.33), Inches(0.08))
    deco.fill.solid()
    deco.fill.fore_color.rgb = ACCENT
    deco.line.fill.background()
    for y, txt, sz, col in [
        (1.8, "知进度 · 控成本 · 防风险 · 提质量", 20, RGBColor(0x93, 0xC5, 0xFD)),
        (2.5, "科研项目管理系统", 40, WHITE),
        (3.5, "建设进展汇报", 28, RGBColor(0xBF, 0xDB, 0xFE)),
        (4.6, "参照泛微 / 金蝶行业方案 · 2026年6月", 14, RGBColor(0xCB, 0xE5, 0xFF)),
    ]:
        tb = s.shapes.add_textbox(Inches(0.8), Inches(y), Inches(11.5), Inches(0.8))
        tb.text_frame.paragraphs[0].text = txt
        tb.text_frame.paragraphs[0].font.size = Pt(sz)
        tb.text_frame.paragraphs[0].font.color.rgb = col
        if y == 2.5:
            tb.text_frame.paragraphs[0].font.bold = True

    # 目录
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "目录 CONTENTS")
    bullets(s, [
        "01  建设背景与行业痛点",
        "02  建设目标与价值主张",
        "03  系统总体架构与功能对标",
        "04  项目管理平台（申报·审批·变更·结题）",
        "05  投入与经费管理",
        "06  成果与文档管理",
        "07  全生命周期业务过程",
        "08  建设进展与验收情况",
        "09  系统界面展示（待补充截图）",
        "10  差异分析与后续规划",
    ], fs=18, top=1.5)

    # 01 背景
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "01  建设背景与行业痛点", "参照泛微、金蝶方案归纳")
    bullets(s, [
        "管理层面：科研链条不完整，进度/经费/成果数据分散，历史档案查询难",
        "执行层面：预算与执行脱节，中期检查依赖人工，变更缺少线上审批留痕",
        "协同层面：管理人员与执行人员信息传递不及时，角色权限边界不清",
        "结题合规：材料分散，验收前难以一键核查里程碑/成果/经费/附件",
        "",
        "建设方向：",
        ("知进度 — 里程碑、填报、过程记录", 1),
        ("控成本 — 预算、执行、看板、导出", 1),
        ("防风险 — 审批、变更留痕、结题校验", 1),
        ("提质量 — 成果归集、材料归档、全周期追溯", 1),
    ])

    # 02 目标
    table_slide(prs, "02  建设目标达成情况", ["目标", "说明", "状态"], [
        ["业务闭环", "申报→在研→结题→归档", "已实现"],
        ["流程合规", "审批双路径+留痕", "已实现"],
        ["权限分级", "专员/负责人/管理员", "已实现"],
        ["经费可视", "预算·执行·看板·导出", "已实现"],
        ["过程追溯", "17类事件时间线", "已实现"],
        ["可持续验收", "自动化脚本+手册", "11/11通过"],
    ], [2.2, 5.5, 2.5])

    # 03 功能对标
    table_slide(prs, "03  功能架构对标（泛微/金蝶）", ["功能域", "行业能力", "本系统"], [
        ["门户看板", "岗位门户、决策大屏", "● 部分（首页+指标卡）"],
        ["项目管理", "申报·卡片·库·变更·中检·结题", "● 已实现"],
        ["投入/经费", "预算·调整·执行·报表", "● 核心已实现"],
        ["成果管理", "论文专利·知识产权·转化", "● 部分（登记+归集）"],
        ["人才/专家", "专家库·抽取·在线评审", "○ 未建设"],
        ["文档管理", "过程文件归档", "● 已实现"],
        ["财务集成", "报销·EAS·全成本", "○ 未建设"],
    ], [2.0, 4.5, 3.5])

    # 04 项目管理
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "04  项目管理平台", "对标泛微「项目管理平台」")
    bullets(s, [
        "项目申报：计划/规则、预申报/正式申报、成员与预算表、DOCX智能识别",
        "项目库：在研/归档Tab、指标卡、多维度筛选、快捷跳转",
        "立项审批：工作流待办 + 审批管理双路径，自动生成项目编号",
        "变更管理：字段变更 + 状态变更，快照对比，线上审批可追溯",
        "阶段管理：里程碑 + 月度/阶段填报 + 每月5日/10日自动提醒",
        "结题验收：多重校验（里程碑/成果/经费/材料），验收模块已接入",
        "待完善：专家库与在线评审（行业标配，列入二期）",
    ])

    # 05 经费
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "05  投入与经费管理", "对标泛微「投入管理」/ 金蝶「科研经费」")
    bullets(s, [
        "推荐路径：申报预算 → 科研经费主表/明细 → 预算执行 → 经费看板",
        "预算编制：立项前申报预算表，在研科研经费，万元录入/元存储",
        "预算调整：预算版本流（修订/锁定/追溯）+ 字段变更审批",
        "经费执行：执行流水登记，看板按月归集（含累计），Excel导出",
        "结题校验：执行累计不超过总预算",
        "待完善：财务系统对接、全成本报表、加计扣除专项报表",
    ])

    # 06 成果文档
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "06  成果与文档管理", "对标泛微「成果管理」「文档管理」")
    bullets(s, [
        "成果登记：论文、专利等多类型，结题前至少一条",
        "成果归集：按项目汇总查询与导出",
        "项目材料：分阶段类型（立项/执行/验收），MinIO存储",
        "结题强校验：验收资料清单、科技查新报告各≥1附件",
        "过程记录：17类事件聚合时间线，超管Excel导出",
        "待完善：知识产权提醒、成果转化平台",
    ])

    # 07 生命周期
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "07  全生命周期业务过程", "对标金蝶业务流程图")
    bullets(s, [
        "立项准备 → 草稿 → 预申报 → 正式申报 → 立项审批 → 在研执行 → 结题 → 归档",
        "在研五线并行：进度（里程碑+填报）· 经费 · 成果 · 材料 · 变更",
        "全部阶段均已贯通，支持演示数据端到端走查",
    ], top=1.5)
    flow = s.shapes.add_textbox(Inches(0.8), Inches(3.2), Inches(11.8), Inches(3.5))
    tf = flow.text_frame
    tf.word_wrap = True
    for i, line in enumerate([
        "✓ 申报计划/规则    ✓ 项目申报/预算    ✓ 双路径审批",
        "✓ 里程碑/月度填报  ✓ 经费看板/导出      ✓ 成果/材料",
        "✓ 字段/状态变更    ✓ 结题多重校验       ✓ 过程记录/归档",
    ]):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.text = line
        p.font.size = Pt(16)
        p.font.color.rgb = ACCENT
        p.space_after = Pt(12)

    # 08 验收
    table_slide(prs, "08  建设进展与验收", ["项目", "结果", "日期"], [
        ["集成验收编排", "11/11 通过", "2026-06-10"],
        ["全生命周期手工1-9", "通过", "2026-05起"],
        ["工作流E2E", "通过", "2026-05-22"],
        ["远程库联调", "8/8 通过", "2026-06-11"],
        ["后端单测", "127/127", "2026-05-22"],
        ["科研菜单/流程/项目", "105项/6条/19条", "2026-06"],
    ], [4.5, 3.5, 2.5])

    # 09 系统界面展示（实际截图）
    shots = [
        ("01-home.png", "管理首页 — 8 项统计指标与 9 个快捷入口"),
        ("03-apply-form.png", "项目申报 — 列表查询与申报弹窗（含附件识别填充）"),
        ("08-project-manage.png", "项目组合管理 — 在研/归档指标卡与多条件筛选"),
        ("15-budget-dashboard.png", "经费管理 — 预算版本汇总与执行追踪"),
        ("17-process-trace.png", "过程记录 — 多类事件分布统计与时间线"),
    ]
    for fname, caption in shots:
        s = prs.slides.add_slide(prs.slide_layouts[6])
        set_bg(s, WHITE)
        bar_title(s, "09  系统界面展示", caption.split(" — ")[0])
        add_screenshot(s, SCREENSHOTS / fname, caption)

    # 10 差异规划
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "10  差异分析与后续规划")
    bullets(s, [
        "已对齐行业方案：全生命周期、经费管控、变更留痕、成果文档、过程追溯",
        "主要差异（诚实列示）：",
        ("专家库/在线评审 — 未建设，二期评估", 1),
        ("财务深度集成（报销/EAS）— 未建设，待对接方案", 1),
        ("成果转化/人才库/加计扣除 — 未建设，按需求立项", 1),
        ("岗位差异化门户 — 部分实现，可深化", 1),
        "近期：补充界面截图 · PDF识别 · 生产发布验收",
        "中期：云之家/短信 · 人事对接 · 财务拉通调研",
    ])

    # 总结
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, PRIMARY_DARK)
    tb = s.shapes.add_textbox(Inches(0.8), Inches(2.0), Inches(11.5), Inches(4))
    tf = tb.text_frame
    for i, line in enumerate([
        "总结",
        "",
        "核心生命周期已贯通，对标泛微/金蝶主链路能力基本覆盖",
        "经费·进度·成果·材料·变更五线并行，17类过程可追溯",
        "自动化验收体系完备，远程数据库已对齐",
        "",
        "界面截图已纳入核心 5 页（首页/申报/项目/经费/过程记录）",
        "专家库、财务对接等行业扩展能力列入后续迭代",
    ]):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.text = line
        p.font.size = Pt(22 if i == 0 else 16)
        p.font.bold = i == 0
        p.font.color.rgb = WHITE if i <= 1 else RGBColor(0xE0, 0xF2, 0xFE)

    prs.save(str(OUTPUT))
    print(f"Generated: {OUTPUT}")


if __name__ == "__main__":
    build()
