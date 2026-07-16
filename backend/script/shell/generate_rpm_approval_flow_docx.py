# -*- coding: utf-8 -*-
"""Generate rpm_project_approval_flow.docx (立项审批 + 在研执行) using stdlib only."""
from __future__ import annotations

import html
import zipfile
from pathlib import Path

OUT_PRIMARY = Path(__file__).resolve().parents[2] / "docs" / "rpm_project_approval_flow.docx"
OUT_FALLBACK = Path(__file__).resolve().parents[2] / "docs" / "rpm_project_lifecycle_flow.docx"

W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"


def esc(t: str) -> str:
    return html.escape(t, quote=False)


def p(text: str, style: str | None = None) -> str:
    ppr = ""
    if style:
        ppr = f'<w:pPr><w:pStyle w:val="{esc(style)}"/></w:pPr>'
    return f"<w:p>{ppr}<w:r><w:t xml:space=\"preserve\">{esc(text)}</w:t></w:r></w:p>"


def heading(text: str, level: int) -> str:
    return p(text, f"Heading{level}")


def bullet(text: str) -> str:
    return (
        "<w:p><w:pPr><w:pStyle w:val=\"ListParagraph\"/>"
        "<w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"1\"/></w:numPr></w:pPr>"
        f"<w:r><w:t xml:space=\"preserve\">{esc(text)}</w:t></w:r></w:p>"
    )


def page_break() -> str:
    return "<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>"


def table(headers: list[str], rows: list[list[str]]) -> str:
    cols = len(headers)
    grid = "".join(f'<w:gridCol w:w="{4000 if i == 1 else 2400}"/>' for i in range(cols))
    trs = []
    for ri, row in enumerate([headers] + rows):
        cells = []
        for cell in row:
            tcpr = ""
            if ri == 0:
                tcpr = "<w:tcPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"D9E2F3\"/></w:tcPr>"
            cells.append(
                f"<w:tc>{tcpr}<w:p><w:r>"
                f"<w:rPr>{'<w:b/>' if ri == 0 else ''}</w:rPr>"
                f"<w:t xml:space=\"preserve\">{esc(str(cell))}</w:t></w:r></w:p></w:tc>"
            )
        trs.append("<w:tr>" + "".join(cells) + "</w:tr>")
    return (
        f"<w:tbl><w:tblPr><w:tblW w:w=\"5000\" w:type=\"pct\"/>"
        f"<w:tblBorders>"
        f"<w:top w:val=\"single\" w:sz=\"4\"/><w:left w:val=\"single\" w:sz=\"4\"/>"
        f"<w:bottom w:val=\"single\" w:sz=\"4\"/><w:right w:val=\"single\" w:sz=\"4\"/>"
        f"<w:insideH w:val=\"single\" w:sz=\"4\"/><w:insideV w:val=\"single\" w:sz=\"4\"/>"
        f"</w:tblBorders></w:tblPr>"
        f"<w:tblGrid>{grid}</w:tblGrid>{''.join(trs)}</w:tbl>"
    )


def build_part1_approval() -> str:
    parts: list[str] = []
    parts.append(heading("科研项目组织流程说明（上篇：立项到审批）", 1))
    parts.append(p("文档版本：2026-06-03（含在研阶段补充）"))
    parts.append(p("适用系统：RuoYi-Vue-Plus RPM 科研项目管理模块"))
    parts.append(
        p(
            "上篇：立项准备 → 预申报 → 正式申报 → 立项审批通过。"
            "下篇见同文档第二部分「进入在研后」。"
        )
    )

    parts.append(heading("一、参与组织与职责", 1))
    parts.append(
        table(
            ["角色", "系统角色码", "主要职责"],
            [
                [
                    "科研专员",
                    "rpm_specialist",
                    "新建/编辑草稿；填报申报表、成员、预算、附件；提交预申报与正式申报",
                ],
                [
                    "部门负责人",
                    "rpm_manager",
                    "预申报审批（审批管理页）；流程中心办理立项待办",
                ],
                [
                    "科研管理员",
                    "rpm_admin",
                    "维护申报计划与规则；正式申报审批；流程监控与转派",
                ],
                ["超级管理员", "admin", "全权限；流程已挂接时仍可兜底手工审批"],
            ],
        )
    )
    parts.append(
        p(
            "权限要点：预申报由部门负责人或科研管理员审批；"
            "正式申报手工审批仅科研管理员。"
        )
    )

    parts.append(heading("二、总览流程（组织协作顺序）", 1))
    for item in [
        "科研管理员：发布申报计划、申报规则。",
        "科研专员：新建项目（草稿 apply_status=0）→ 填报 → 可选识别填充 → 提交预申报。",
        "部门负责人：审批管理处理预申报；通过可正式申报，驳回回草稿。",
        "科研专员：提交正式申报（APPROVING，启动 rpm_project_approval）。",
        "办理人：流程中心待办办结，或管理员审批管理手工通过（降级）。",
        "系统：通过后 IN_PROGRESS，生成 project_no。",
    ]:
        parts.append(bullet(item))

    parts.append(heading("三、申报阶段状态机", 1))
    parts.append(
        table(
            ["阶段", "apply_status", "project_status", "触发动作"],
            [
                ["草稿", "0", "PREPARING", "专员保存项目"],
                ["预申报", "1", "—", "submit/pre"],
                ["筹备", "1", "PREPARING", "预申报审批通过"],
                ["立项审批中", "2", "APPROVING", "submit/formal + 起流"],
                ["在研", "2", "IN_PROGRESS", "正式审批通过或流程 finish"],
                ["回草稿", "0", "PREPARING", "预申报驳回"],
                ["回预申报", "1", "PREPARING", "正式驳回或流程终止"],
            ],
        )
    )

    parts.append(heading("四、预申报与正式申报对比", 1))
    parts.append(
        table(
            ["对比项", "预申报", "正式申报"],
            [
                ["提交人", "科研专员", "科研专员"],
                ["审批入口", "仅审批管理", "优先流程中心；降级审批管理"],
                ["工作流", "无 flow_instance_id", "rpm_project_approval"],
                ["手工审批角色", "manager 或 admin", "仅 admin"],
                ["通过", "PREPARING，apply=1", "IN_PROGRESS + project_no"],
                ["驳回", "apply=0", "apply=1，终止流程"],
            ],
        )
    )

    parts.append(heading("五、正式申报审批时序", 2))
    for item in [
        "专员 PUT submit/formal → apply=2，status=APPROVING。",
        "系统 startWorkFlow(flowCode=rpm_project_approval)。",
        "路径 A：待办 completeTask → finish → 在研。",
        "路径 B：起流失败，admin 审批管理手工通过。",
        "已挂流程：非超管走待办；超管可兜底。",
        "驳回/撤销：退回预申报，PREPARING。",
    ]:
        parts.append(bullet(item))

    parts.append(heading("六、菜单与接口对照", 1))
    parts.append(
        table(
            ["顺序", "角色", "前端页面", "关键接口"],
            [
                ["0", "管理员", "申报计划/规则", "/rpm/apply/plan|rule"],
                ["1", "专员", "项目申报", "POST/PUT /rpm/project"],
                ["2", "专员", "申报预算", "/rpm/project/applyBudget"],
                ["3", "专员", "识别填充", "applyForm/parse"],
                ["4", "专员", "提交预申报", "submit/pre"],
                ["5", "负责人", "审批管理", "approval/manage/approve"],
                ["6", "专员", "提交正式申报", "submit/formal"],
                ["7", "办理人", "待办/审批管理", "completeTask / approve"],
                ["8", "—", "—", "IN_PROGRESS"],
            ],
        )
    )

    parts.append(heading("七、其它相关流程", 1))
    parts.append(p("勿与立项流程混用 businessId："))
    parts.append(
        table(
            ["流程编码", "时机", "businessId"],
            [
                ["rpm_project_change", "在研字段变更", "changeId"],
                ["rpm_project_status_request", "状态变更申请", "requestId"],
            ],
        )
    )

    parts.append(heading("八、参考与上线检查（上篇）", 1))
    for item in [
        "docs/rpm_lifecycle_acceptance.md",
        "docs/rpm_role_permission_matrix.md",
        "script/sql/rpm_workflow_rpm_handle_notes.sql",
        "主库发布 flow_definition: rpm_project_approval",
    ]:
        parts.append(bullet(item))
    return "".join(parts)


def build_part2_inprogress() -> str:
    parts: list[str] = []
    parts.append(heading("科研项目组织流程说明（下篇：进入在研后）", 1))
    parts.append(
        p(
            "触发条件：立项审批通过，project_status=IN_PROGRESS（在研），"
            "apply_status=2（正式申报），系统生成 project_no。"
            "此后项目进入执行期，直至结题完结或经状态变更进入关闭/归档。"
        )
    )

    parts.append(heading("九、在研阶段总览（业务模块并行）", 1))
    parts.append(p("推荐操作顺序（经费，避免迷路）："))
    for item in [
        "① 申报经费预算（applyBudget）：正式申报后一般为只读，用于核对立项填报。",
        "② 科研经费主表/明细（/rpm/project/budget、budget/item）：在研维护执行预算结构。",
        "③ 预算执行流水（budgetExecution）：登记实际支出，结题时累计不得超过项目总预算。",
        "④ 经费管理看板（budgetManage）：只读分析、导出。",
        "并行维护：里程碑、过程填报（月度/阶段）、成果登记、项目材料。",
        "需要时发起：字段变更申请、项目状态变更申请。",
        "收尾：满足结题门禁后 submit/complete → COMPLETED。",
    ]:
        parts.append(bullet(item))

    parts.append(heading("十、在研阶段组织协作流程（文字流程图）", 1))
    for item in [
        "【入口】项目 IN_PROGRESS，科研专员为日常填报主体（负责人/创建人权限与数据范围一致）。",
        "【经费链】专员维护预算明细与执行流水 → 负责人/管理员可看板分析 → 结题前系统校验执行额 ≤ 总预算。",
        "【计划与交付】专员维护里程碑（新增/更新须 IN_PROGRESS）→ 完成全部里程碑且含 FINAL_CLOSURE 类型已完成。",
        "【过程与产出】专员填报月度/阶段过程记录、登记成果、上传项目材料（含结题必传类型）。",
        "【变更】若预算/负责人/期限等需调整 → 提交字段变更（rpm_project_change）→ 管理员审批/流程办结后回写项目。",
        "【状态】若暂停/恢复/待验收等 → 提交状态变更（rpm_project_status_request）→ 管理员审批/流程办结后改 project_status。",
        "【结题】专员或负责人/管理员 → PUT submit/complete → COMPLETED；之后业务写入禁止，模块多转为只读查询。",
        "【追溯】过程追溯、结题归档信息、经费导出等在 COMPLETED/CLOSED/ARCHIVED 下只读。",
    ]:
        parts.append(bullet(item))

    parts.append(heading("十一、项目生命周期状态（在研相关）", 1))
    parts.append(
        table(
            ["状态码", "含义", "典型可写业务", "说明"],
            [
                ["IN_PROGRESS", "在研", "里程碑增删改、经费主表写、预算执行写", "结题申请唯一入口状态"],
                ["SUSPENDED", "暂停", "过程/成果/材料等（非 COMPLETED）", "经状态变更审批进入"],
                ["PENDING_ACCEPTANCE", "待验收", "同上", "经状态变更审批进入"],
                ["CHANGING", "变更审批中", "只读为主", "字典态；状态变更规则允许迁出"],
                ["COMPLETED", "已完结", "禁止写入", "submitComplete 直接写入"],
                ["CLOSED", "已关闭", "禁止写入", "多经状态变更审批"],
                ["ARCHIVED", "已归档", "禁止写入", "多经状态变更审批"],
            ],
        )
    )
    parts.append(p("禁止作为状态变更目标：PREPARING（筹备）、APPROVING（立项审批中）。"))

    parts.append(heading("十二、状态变更申请流程（rpm_project_status_request）", 1))
    parts.append(
        table(
            ["步骤", "角色", "动作", "系统行为"],
            [
                ["1", "专员/负责人/创建人/管理员", "POST statusRequest 提交", "校验非草稿、非终态；校验 from→to 白名单"],
                ["2", "系统", "可选起流", "flowCode=rpm_project_status_request，businessId=requestId"],
                ["3", "科研管理员", "待办办理或手工 approve", "校验 from 与当前 project_status 一致"],
                ["4", "通过", "—", "applyApprovedProjectStatusChange + 写 status_log"],
                ["5", "驳回", "—", "request_status=REJECTED，项目状态不变"],
            ],
        )
    )
    parts.append(p("允许的状态迁移（节选，完整见 RpmProjectStatusRequestTransitionRules）："))
    for item in [
        "在研 ↔ 暂停（IN_PROGRESS ↔ SUSPENDED）",
        "在研 ↔ 待验收（IN_PROGRESS ↔ PENDING_ACCEPTANCE）",
        "筹备/立项审批中/变更中 → 在研|暂停|待验收（审批通过后切入执行或验收）",
    ]:
        parts.append(bullet(item))

    parts.append(heading("十三、字段变更申请流程（rpm_project_change）", 1))
    parts.append(
        table(
            ["步骤", "角色", "动作", "系统行为"],
            [
                ["1", "负责人/创建人/管理员等", "POST changeRequest 提交", "生成 before/after 快照；change_status=APPROVING"],
                ["2", "系统", "可选起流", "flowCode=rpm_project_change，businessId=changeId"],
                ["3", "科研管理员", "待办或手工 approve", "仅 admin；有 flow_instance_id 时非超管走待办"],
                ["4", "通过", "—", "按快照回写项目字段（预算/负责人/期限等）"],
                ["5", "约束", "—", "同一项目同时仅允许一条 APPROVING 变更"],
            ],
        )
    )

    parts.append(heading("十四、在研业务模块与状态/权限约束", 1))
    parts.append(
        table(
            ["模块", "前端路径（示例）", "关键接口", "写入状态要求", "主要角色"],
            [
                ["申报预算", "project/budget", "applyBudget/*", "正式申报后只读", "专员查询"],
                ["科研经费", "funding/budget", "project/budget/*", "仅 IN_PROGRESS 可写主表/明细", "专员"],
                ["预算执行", "budgetExecution", "budgetExecution/*", "非 COMPLETED/CLOSED/ARCHIVED", "专员"],
                ["经费看板", "budgetManage", "budgetManage/*", "在研或已完结可读", "管理员/负责人"],
                ["里程碑", "milestone", "milestone/*", "增删改仅 IN_PROGRESS", "专员"],
                ["过程填报", "periodRecord", "periodRecord/*", "非终态可写；验收文档写 IN_PROGRESS 或 COMPLETED 前", "专员"],
                ["成果登记", "achievement", "achievement/*", "非 COMPLETED 可写", "专员"],
                ["项目材料", "projectFile", "project/file/*", "非 CLOSED/ARCHIVED", "专员"],
                ["字段变更", "changeRequest", "changeRequest/*", "非草稿、非终态", "专员提交/admin 审"],
                ["状态变更", "statusRequest", "statusRequest/*", "非草稿、非终态", "专员提交/admin 审"],
                ["结题申请", "项目详情/按钮", "submit/complete/{id}", "仅 IN_PROGRESS", "专员/负责人/管理员"],
                ["过程追溯", "项目详情", "processTrace/list", "多状态只读", "全员查询"],
            ],
        )
    )

    parts.append(heading("十五、结题申请流程与门禁（submitComplete）", 1))
    parts.append(p("仅当 project_status=IN_PROGRESS 时可发起；通过后变为 COMPLETED，写入 actual_end_date。"))
    parts.append(p("结题前置条件（全部满足，否则业务异常）："))
    for item in [
        "里程碑：至少 1 条，且全部 milestone_status=已完成(2)。",
        "结题类里程碑：至少 1 条 milestone_type=FINAL_CLOSURE 且已完成。",
        "成果：至少登记 1 条成果。",
        "经费：预算执行累计金额 ≤ 项目 total_budget_amount。",
        "材料：项目材料中验收资料清单(ACCEPT_MATERIAL_LIST)、科技查新报告(TECH_NOVELTY_SEARCH) 各 ≥1 附件。",
        "操作者：超管、科研管理员、部门负责人，或项目负责人/项目创建人。",
    ]:
        parts.append(bullet(item))
    parts.append(
        table(
            ["步骤", "角色", "动作", "结果"],
            [
                ["1", "专员等", "核对里程碑/成果/材料/经费", "—"],
                ["2", "有权限者", "PUT /rpm/project/submit/complete/{id}", "project_status=COMPLETED"],
                ["3", "全员", "GET closure/{id}、processTrace", "只读查阅归档与留痕"],
            ],
        )
    )

    parts.append(heading("十六、在研阶段菜单与接口速查", 1))
    parts.append(
        table(
            ["业务", "权限标识（示例）", "HTTP 前缀"],
            [
                ["里程碑", "rpm:milestone:*", "/rpm/project/milestone"],
                ["过程填报", "rpm:periodRecord:*", "/rpm/project/periodRecord"],
                ["成果", "rpm:achievement:*", "/rpm/project/achievement"],
                ["项目材料", "rpm:projectFile:*", "/rpm/project/file"],
                ["科研经费", "rpm:budget:*、rpm:budgetItem:*", "/rpm/project/budget"],
                ["预算执行", "rpm:budgetExec:*", "/rpm/project/budgetExecution"],
                ["经费看板", "rpm:budgetManage:query", "/rpm/project/budgetManage"],
                ["字段变更", "rpm:changeReq:*", "/rpm/project/changeRequest"],
                ["状态变更", "rpm:statusReq:*", "/rpm/project/statusRequest"],
                ["结题", "rpm:project:submitClosure", "/rpm/project/submit/complete"],
            ],
        )
    )

    parts.append(heading("十七、在研相关流程与主库发布检查", 1))
    for item in [
        "flow_definition 须发布：rpm_project_status_request、rpm_project_change（与立项 rpm_project_approval 并列）。",
        "办理页：/workflow/rpmFlow/handle/index（flowCode 以 rpm_ 开头自动跳转）。",
        "验收脚本：rpm_lifecycle_readonly_smoke.ps1、rpm_inprogress_module_smoke.ps1。",
        "全文验收：docs/rpm_lifecycle_acceptance.md §3 超级管理员手工步骤。",
    ]:
        parts.append(bullet(item))
    parts.append(p("— 文档结束 —"))
    return "".join(parts)


def build_body() -> str:
    return build_part1_approval() + page_break() + build_part2_inprogress()


CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
  <Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>
</Types>"""

RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

DOC_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/>
</Relationships>"""

STYLES = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="{W_NS}">
  <w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/>
    <w:pPr><w:outlineLvl w:val="0"/></w:pPr><w:rPr><w:b/><w:sz w:val="32"/></w:rPr></w:style>
  <w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/>
    <w:pPr><w:outlineLvl w:val="1"/></w:pPr><w:rPr><w:b/><w:sz w:val="28"/></w:rPr></w:style>
  <w:style w:type="paragraph" w:styleId="ListParagraph"><w:name w:val="List Paragraph"/></w:style>
</w:styles>"""

NUMBERING = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:numbering xmlns:w="{W_NS}">
  <w:abstractNum w:abstractNumId="0">
    <w:lvl w:ilvl="0"><w:start w:val="1"/><w:numFmt w:val="bullet"/>
      <w:lvlText w:val="\u2022"/><w:lvlJc w:val="left"/></w:lvl>
  </w:abstractNum>
  <w:num w:numId="1"><w:abstractNumId w:val="0"/></w:num>
</w:numbering>"""


def main() -> None:
    body = build_body()
    document = f"""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="{W_NS}">
  <w:body>{body}<w:sectPr><w:pgSz w:w="11906" w:h="16838"/>
  <w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/></w:sectPr></w:body>
</w:document>"""

    out = OUT_PRIMARY
    for candidate in (OUT_PRIMARY, OUT_FALLBACK):
        out.parent.mkdir(parents=True, exist_ok=True)
        try:
            if candidate.exists():
                candidate.unlink()
            out = candidate
            break
        except OSError:
            continue
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("[Content_Types].xml", CONTENT_TYPES)
        zf.writestr("_rels/.rels", RELS)
        zf.writestr("word/_rels/document.xml.rels", DOC_RELS)
        zf.writestr("word/styles.xml", STYLES)
        zf.writestr("word/numbering.xml", NUMBERING)
        zf.writestr("word/document.xml", document.encode("utf-8"))
    print(f"Generated: {out}")
    if out != OUT_PRIMARY:
        print(f"Note: close {OUT_PRIMARY.name} in Word, then re-run to overwrite primary file.")


if __name__ == "__main__":
    main()
