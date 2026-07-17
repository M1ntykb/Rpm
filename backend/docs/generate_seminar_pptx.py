# -*- coding: utf-8 -*-
"""生成课题研讨会议汇报 PPTX（2026-07-17）"""

from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.util import Inches, Pt

OUTPUT = Path(__file__).parent / "RPM_Seminar_Briefing_20260717.pptx"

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


def bullets(slide, items, top=1.35, fs=16):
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


def table_slide(prs, title, headers, rows, widths=None, sub=""):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(slide, WHITE)
    bar_title(slide, title, sub)
    t = slide.shapes.add_table(
        len(rows) + 1,
        len(headers),
        Inches(0.35),
        Inches(1.25),
        Inches(12.6),
        Inches(min(0.42 * (len(rows) + 2), 5.6)),
    )
    tbl = t.table
    if widths:
        for i, w in enumerate(widths):
            tbl.columns[i].width = Inches(w)
    for j, h in enumerate(headers):
        c = tbl.cell(0, j)
        c.text = h
        for p in c.text_frame.paragraphs:
            p.font.bold = True
            p.font.size = Pt(11)
            p.font.color.rgb = PRIMARY_DARK
    for i, row in enumerate(rows):
        for j, v in enumerate(row):
            c = tbl.cell(i + 1, j)
            c.text = str(v)
            for p in c.text_frame.paragraphs:
                p.font.size = Pt(10)


def build():
    prs = Presentation()
    prs.slide_width = Inches(13.33)
    prs.slide_height = Inches(7.5)

    # 封面
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, PRIMARY_DARK)
    deco = s.shapes.add_shape(1, 0, Inches(5.9), Inches(13.33), Inches(0.08))
    deco.fill.solid()
    deco.fill.fore_color.rgb = ACCENT
    deco.line.fill.background()
    for y, txt, sz, col, bold in [
        (1.6, "课题研讨会议", 18, RGBColor(0x93, 0xC5, 0xFD), False),
        (2.3, "科研项目管理系统（RPM）", 36, WHITE, True),
        (3.3, "建设进展与近期工作汇报", 26, RGBColor(0xBF, 0xDB, 0xFE), False),
        (4.5, "知进度 · 控经费 · 可审批 · 可追溯", 16, RGBColor(0xCB, 0xE5, 0xFF), False),
        (5.2, "2026年7月17日", 14, RGBColor(0x93, 0xC5, 0xFD), False),
    ]:
        tb = s.shapes.add_textbox(Inches(0.8), Inches(y), Inches(11.5), Inches(0.7))
        p = tb.text_frame.paragraphs[0]
        p.text = txt
        p.font.size = Pt(sz)
        p.font.color.rgb = col
        p.font.bold = bold

    # 目录
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "汇报提纲", "建议总时长约 15～18 分钟")
    bullets(
        s,
        [
            "01  建设背景与目标",
            "02  系统已落地总体情况",
            "03  近期完成工作重点（6 月下旬—7 月）",
            "04  能力边界与待确认事项",
            "05  下一步计划与展望",
            "06  建议研讨议题",
        ],
        fs=20,
        top=1.6,
    )

    # 01 背景目标
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "01  建设背景与目标", "一句话：全生命周期科研业务平台")
    bullets(
        s,
        [
            "痛点：链条分散、进度经费难掌握、审批留痕不足、结题材料易漏",
            "目标：申报→立项→在研→结题归档贯通；角色分工清晰；经费可视；过程可追溯",
            "技术底座：RuoYi-Vue-Plus + Warm-Flow + MySQL 主从 + MinIO",
            "价值主张：知进度 · 控经费 · 防风险 · 提质量",
        ],
        fs=18,
        top=1.5,
    )

    table_slide(
        prs,
        "01  目标达成概览",
        ["目标维度", "说明", "当前状态"],
        [
            ["业务闭环", "申报立项→在研→结题归档", "主链路已打通"],
            ["流程合规", "可审批、可留痕、可回溯", "8 条科研工作流"],
            ["权限分级", "专员 / 负责人 / 管理员", "已落地 + 科技委脚手架"],
            ["经费可视", "预算—执行—看板", "已实现 + 账单/合同"],
            ["可持续验收", "自动化门禁 + 双环境对齐", "具备联调验收能力"],
        ],
        widths=[2.8, 5.5, 4.3],
    )

    # 02 已落地
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "02  已落地：全生命周期主链路")
    bullets(
        s,
        [
            "申报计划/规则 → 预申报审批 → 正式立项 → 在研执行 → 结题审批 → 归档只读",
            "在研五线并行：",
            ("进度：里程碑 / 月度阶段填报 / 自动提醒", 1),
            ("经费：预算版本 · 执行 · 看板 · 账单上传 · 项目合同", 1),
            ("成果：登记 / 归集；材料：分阶段附件（MinIO）", 1),
            ("变更：字段 / 状态 / 终止 / 归集报批", 1),
            "过程时间线聚合多类业务事件；全员可只读查看流程图与进度图",
        ],
        fs=16,
    )

    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "02  已落地：核心能力摘要")
    bullets(
        s,
        [
            "申报智能填报：Word/PDF 识别封面、正文、成员、预算表；OCR 工程底座就绪",
            "工作流统一拓扑：提交 →（可选）组织负责人 → 科研管理员；支持驳回",
            "结题门禁：里程碑、成果、预算不超支、指定验收材料齐全后进入结题流",
            "组织权限：最小权限；多组织隶属；数据范围「部门及以下或本人」",
            "工程底座：Docker 栈、OSS 同源代理、双库/桶同步、角色权限脚本",
        ],
        fs=16,
        top=1.45,
    )

    # 03 近期工作
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "03  近期重点①：工作流业务闭环", "约 2026-06 下旬至 2026-07-17")
    bullets(
        s,
        [
            "预申报、结题完结纳入 Warm-Flow，减少硬编码双轨审批",
            "存量科研流拓扑升版 v2：组织负责人 + 科研管理员；负责人发起可跳过中层",
            "科研流程目录现为 8 条（预申报/立项/状态/字段/验收/归集/终止/结题）",
            "全员可只读查看流程定义图与办理进度图（不授编辑权）",
            "科技创新工作委员会组织与角色脚手架已就绪，节点挂接待确认",
        ],
        fs=16,
    )

    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "03  近期重点②：经费扩展与权限体验")
    bullets(
        s,
        [
            "账单上传：本地解析 XML/PDF/OFD，按预算十大支出大类确认入账",
            "项目合同台账：附件启发式识别填单（甲乙方、金额、日期等）",
            "科研专员定位为一线填报：可申报/过程维护，不可审批与规则维护",
            "修复专员部门树权限误拦；用户主组织+兼职组织进入会话与数据权限",
            "门户混合导航与移动端侧栏/窄屏页持续适配",
        ],
        fs=16,
    )

    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "03  近期重点③：安全、存储与双环境对齐")
    bullets(
        s,
        [
            "OSS 上传主库纠偏；环回 MinIO 场景附件预览回退修复",
            "账单/合同解析与下载预览增加项目归属校验；收紧未发布流程读取面",
            "生产覆盖配置改为环境变量占位（建议同步轮换已暴露密码）",
            "本机→远程库对齐、MinIO 桶双向对账（关键表一致、对象数对齐）",
            "形成可重复执行的对齐脚本与验收路径，支撑后续发版验证",
        ],
        fs=16,
    )

    # 04 边界
    table_slide(
        prs,
        "04  能力边界与待确认事项",
        ["事项", "现状", "建议研讨点"],
        [
            ["科技委入审批链", "角色组织就绪，未挂拓扑", "是否挂可选科技委节点"],
            ["合同识别精度", "通用启发式", "是否提供标准合同样张"],
            ["财务/报销对接", "预算执行登记为主", "是否启动金蝶/EAS 调研"],
            ["专家库/在线打分", "工作流角色审批", "是否纳入下一阶段"],
            ["降级口径统一", "部分流可手工兜底", "是否统一强引擎回滚"],
        ],
        widths=[3.2, 4.2, 5.2],
        sub="便于会议当场拍板",
    )

    # 05 计划
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "05  下一步计划", "短 / 中 / 长期")
    bullets(
        s,
        [
            "短期（1～4 周）",
            ("生产/远程发版重启 + 三角色重登冒烟；全生命周期抽验", 1),
            ("科技委节点、合同模版精调等产品决策落地；版本分批固化", 1),
            ("移动端剩余业务页与已改口径对齐", 1),
            "中期（约一季度）",
            ("消息通道 / 人事主数据；财务拉通调研；专家评审（按需）", 1),
            ("OCR/扫描件场景持续提准与运维手册固化", 1),
            "长期",
            ("领导决策大屏、移动端 H5、成果转化与合规专项按需立项", 1),
        ],
        fs=15,
        top=1.3,
    )

    # 06 议题
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, WHITE)
    bar_title(s, "06  建议研讨议题")
    bullets(
        s,
        [
            "1. 本阶段验收口径：是否以「全生命周期可跑通 + 三类角色权限正确」为准？",
            "2. 科技委审批是否作为下一迭代必做项？",
            "3. 经费侧下一优先：合同识别精调，还是财务系统对接调研？",
            "4. 生产切换窗口、演示账号与样例项目的责任分工？",
        ],
        fs=18,
        top=1.8,
    )

    # 结束
    s = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(s, PRIMARY_DARK)
    deco = s.shapes.add_shape(1, 0, Inches(5.9), Inches(13.33), Inches(0.08))
    deco.fill.solid()
    deco.fill.fore_color.rgb = ACCENT
    deco.line.fill.background()
    for y, txt, sz in [
        (2.2, "汇报完毕，请批评指正", 32),
        (3.3, "主链路可运行 · 近月闭环加固 · 下一阶段聚焦验证与决策", 16),
        (4.3, "详细口头发言稿：rpm_seminar_briefing_20260717.md", 14),
    ]:
        tb = s.shapes.add_textbox(Inches(0.8), Inches(y), Inches(11.5), Inches(0.7))
        p = tb.text_frame.paragraphs[0]
        p.text = txt
        p.font.size = Pt(sz)
        p.font.color.rgb = WHITE
        p.alignment = PP_ALIGN.CENTER
        if y == 2.2:
            p.font.bold = True

    prs.save(OUTPUT)
    print(f"Wrote {OUTPUT}")


if __name__ == "__main__":
    build()
