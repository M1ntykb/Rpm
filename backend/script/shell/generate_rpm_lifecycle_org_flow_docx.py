# -*- coding: utf-8 -*-
"""
生成《科研项目管理系统全生命周期组织流程说明》Word 文档（面向院内汇报，无技术字段）。

输出：docs/rpm_project_lifecycle_org_flow.docx
附图：docs/_lifecycle_flow_assets/*.png（由 Mermaid 在线渲染）

依赖：pip install python-docx requests pillow
"""
from __future__ import annotations

import base64
import sys
import time
from pathlib import Path

import requests
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Cm, Pt

ROOT = Path(__file__).resolve().parents[2]
OUT_DOCX = ROOT / "docs" / "rpm_project_lifecycle_org_flow.docx"
ASSET_DIR = ROOT / "docs" / "_lifecycle_flow_assets"
PNG_EXPORT_DIR = ROOT / "docs" / "rpm_lifecycle_flow_png"

# 直线连接、自上而下布局，避免弯曲线与交叉（mermaid curve=linear）
MERMAID_INIT = (
    "%%{init: {'theme':'neutral','flowchart':{'curve':'linear','padding':12,'nodeSpacing':28,"
    "'rankSpacing':40,'htmlLabels':true}}}%%\n"
)

MERMAID_DIAGRAMS: list[tuple[str, str, str]] = [
    (
        "fig1_lifecycle",
        "图1  科研项目全生命周期总览（横向）",
        MERMAID_INIT
        + r"""flowchart LR
    startNode((开始))
    planNode["科研管理部门<br/>发布申报计划与规则"]
    draftNode["科研人员<br/>填报项目信息"]
    preNode["提交预申报"]
    preOkNode["部门负责人<br/>审核预申报"]
    formalNode["提交正式<br/>立项申报"]
    formalOkNode["科研管理部门<br/>审核正式立项"]
    runNode["在研执行期<br/>经费·进度·过程·成果"]
    closeNode["结题申请与审核"]
    archiveNode["资料归档"]
    doneNode((结案))
    startNode --> planNode --> draftNode --> preNode --> preOkNode
    preOkNode -->|通过| formalNode --> formalOkNode
    formalOkNode -->|通过| runNode --> closeNode --> archiveNode --> doneNode
    preOkNode -.->|退回| draftNode
    formalOkNode -.->|退回| preNode""",
    ),
    (
        "fig2_approval",
        "图2  立项申报审批（上：申报与审核）",
        MERMAID_INIT
        + r"""flowchart TB
    START((开始))
    SUBMIT["科研人员提交申报"]
    ROUTE{申报阶段}
    A1["部门负责人审核"]
    B1["科研管理部门审核"]
    MSG["系统通知相关人员"]
    START --> SUBMIT --> ROUTE
    ROUTE -->|预申报| A1 --> MSG
    ROUTE -->|正式立项| B1 --> MSG""",
    ),
    (
        "fig2b_approval_result",
        "图3  立项申报审批（下：审核结果）",
        MERMAID_INIT
        + r"""flowchart TB
    MSG["系统通知相关人员"]
    ROUTE2{审核结果}
    PASS["立项通过"]
    RUN["在研执行期"]
    enterNode((进入在研))
    BACK1["退回修改继续填报"]
    BACK2["退回预申报补充材料"]
    MSG --> ROUTE2
    ROUTE2 -->|通过| PASS --> RUN --> enterNode
    ROUTE2 -->|预申报未通过| BACK1
    ROUTE2 -->|正式立项未通过| BACK2""",
    ),
    (
        "fig3_inprogress",
        "图4  在研期组织协作",
        MERMAID_INIT
        + r"""flowchart TB
    ENTRY["进入在研"]
    DAILY["日常维护经费进度过程成果"]
    NEED{是否变更}
    CHG["变更审批"]
    CLOSE["结题申请与审核"]
    FILE["资料归档"]
    doneNode((结案))
    ENTRY --> DAILY --> NEED
    NEED -->|是| CHG --> DAILY
    NEED -->|否| CLOSE --> FILE --> doneNode""",
    ),
    (
        "fig4_historical",
        "图5  历史项目补录（可选）",
        MERMAID_INIT
        + r"""flowchart TB
    START((开始))
    S1["补录历史项目信息"]
    S2["核对材料与经费"]
    S3["科研管理部门确认"]
    ARCH["纳入档案库"]
    doneNode((结案))
    START --> S1 --> S2 --> S3 --> ARCH --> doneNode""",
    ),
]


def render_mermaid_png(
    mermaid_source: str, out_path: Path, retries: int = 3, width: int = 1400
) -> bool:
    """通过 mermaid.ink 将 Mermaid 源码渲染为 PNG。"""
    encoded = base64.urlsafe_b64encode(mermaid_source.encode("utf-8")).decode().rstrip("=")
    url = f"https://mermaid.ink/img/{encoded}?type=png&bgColor=white&width={width}"
    out_path.parent.mkdir(parents=True, exist_ok=True)
    last_err: Exception | None = None
    for attempt in range(retries):
        try:
            resp = requests.get(url, timeout=90)
            if resp.status_code == 200 and resp.content[:8] != b"<!DOCTYPE":
                out_path.write_bytes(resp.content)
                return True
            last_err = RuntimeError(f"HTTP {resp.status_code}, len={len(resp.content)}")
        except Exception as ex:
            last_err = ex
        time.sleep(1.5 * (attempt + 1))
    print(f"  [warn] 渲染失败: {out_path.name} -> {last_err}", file=sys.stderr)
    return False


def try_playwright_fallback(mermaid_source: str, out_path: Path) -> bool:
    """本地 Playwright 兜底（需仓库 node_modules/playwright）。"""
    repo_root = ROOT.parent
    pw_cli = repo_root / "node_modules" / "playwright" / "cli.js"
    if not pw_cli.is_file():
        return False
    html_path = out_path.with_suffix(".html")
    html = f"""<!DOCTYPE html><html><head>
<meta charset="utf-8"/>
<script src="https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.min.js"></script>
<style>body{{margin:20px;background:#fff;font-family:Microsoft YaHei,sans-serif}}</style>
</head><body><div class="mermaid">{mermaid_source}</div>
<script>mermaid.initialize({{startOnLoad:true,theme:'default'}});</script></body></html>"""
    html_path.write_text(html, encoding="utf-8")
    import subprocess

    script = repo_root / "script" / "shell" / "_render_mermaid_playwright.mjs"
    script.write_text(
        r"""import { chromium } from 'playwright';
import { pathToFileURL } from 'url';
const [html, png] = process.argv.slice(2);
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1400, height: 900 } });
await page.goto(pathToFileURL(html).href, { waitUntil: 'networkidle' });
await page.waitForSelector('.mermaid svg', { timeout: 60000 });
const el = await page.$('.mermaid');
await el.screenshot({ path: png, type: 'png' });
await browser.close();
""",
        encoding="utf-8",
    )
    try:
        subprocess.run(
            ["node", str(script), str(html_path.resolve()), str(out_path.resolve())],
            cwd=str(repo_root),
            check=True,
            timeout=120,
            capture_output=True,
        )
        return out_path.is_file() and out_path.stat().st_size > 500
    except Exception as ex:
        print(f"  [warn] Playwright 兜底失败: {ex}", file=sys.stderr)
        return False


def add_center_title(doc: Document, text: str, size_pt: int = 22) -> None:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run(text)
    run.bold = True
    run.font.size = Pt(size_pt)
    run.font.name = "微软雅黑"


def add_body(doc: Document) -> None:
    doc.add_paragraph()
    meta = doc.add_paragraph()
    meta.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = meta.add_run("文档版本：2026-06-04（流程图直线版）　|　适用：院内汇报　|　不含系统技术字段")
    r.font.size = Pt(10.5)
    r.font.name = "微软雅黑"

    doc.add_page_break()
    doc.add_heading("一、文档说明", level=1)
    for t in [
        "本文档依据科研项目管理系统（RPM）现行业务规则整理，采用与单位 OA 审批图相近的组织表达方式，便于向非信息技术岗位的同事说明全流程。",
        "文中岗位名称可按本院实际建制替换（如将「科研管理部门」改为「科技处」「科研处」等）。",
        "图示为组织协作顺序，不代表每一环节都必须线下签字；系统会自动留存审批记录并在关键节点通知相关人员。",
    ]:
        p = doc.add_paragraph(t, style="List Bullet")

    doc.add_heading("二、参与角色与职责", level=1)
    table = doc.add_table(rows=1, cols=2)
    table.style = "Table Grid"
    hdr = table.rows[0].cells
    hdr[0].text = "角色"
    hdr[1].text = "主要职责"
    rows = [
        ("科研人员", "填报项目信息；提交预申报与正式立项；在研期维护经费、进度、过程与成果；提出结题申请。"),
        ("部门负责人", "审核本部门科研人员的预申报。"),
        ("科研管理部门", "发布申报计划与规则；审核正式立项；审核变更与结题；确认历史项目归档。"),
        ("系统", "向相关人员发送通知；保存审批与操作记录；结题通过后归档项目资料。"),
    ]
    for role, duty in rows:
        row = table.add_row().cells
        row[0].text = role
        row[1].text = duty

    doc.add_heading("三、全生命周期怎么讲（30 秒口述稿）", level=1)
    doc.add_paragraph(
        "科研管理部门先发布申报计划 → 科研人员填表并完成预申报 → 部门负责人审核 "
        "→ 再提交正式立项 → 科研管理部门审核通过 → 进入在研执行 → 如有计划变化先申请变更审批 "
        "→ 满足结题条件后申请结题 → 管理部门确认 → 资料归档结案。"
    )

    doc.add_heading("四、流程图（直线版，便于投影汇报）", level=1)
    doc.add_paragraph(
        "立项审批拆为上下两张图，审核结果三条分支自上而下展开，避免回折弯线。"
    )

    for fig_id, caption, mermaid_src in MERMAID_DIAGRAMS:
        doc.add_heading(caption, level=2)
        png_path = ASSET_DIR / f"{fig_id}.png"
        ok = render_mermaid_png(mermaid_src, png_path)
        if not ok:
            ok = try_playwright_fallback(mermaid_src, png_path)
        if ok:
            doc.add_picture(str(png_path), width=Cm(16))
            cap = doc.add_paragraph(f"（附图文件：docs/_lifecycle_flow_assets/{fig_id}.png）")
            cap.runs[0].font.size = Pt(9)
            cap.runs[0].italic = True
        else:
            doc.add_paragraph(
                "【附图暂未自动生成，请将下方 Mermaid 源码复制到 https://mermaid.live 导出 PNG 后插入本段】",
                style="Intense Quote",
            )
            pre = doc.add_paragraph(mermaid_src)
            pre.runs[0].font.name = "Consolas"
            pre.runs[0].font.size = Pt(8)
        doc.add_paragraph()

    doc.add_page_break()
    doc.add_heading("五、与 OA 审批图的对应关系（汇报时可对照说明）", level=1)
    oa = doc.add_table(rows=1, cols=2)
    oa.style = "Table Grid"
    oa.rows[0].cells[0].text = "OA 图常见环节"
    oa.rows[0].cells[1].text = "科研项目管理中的说法"
    mapping = [
        ("按发起人身份分流", "按「预申报 / 正式立项」分两路审批"),
        ("多级领导审批", "部门负责人（预申报）+ 科研管理部门（正式立项）"),
        ("消息节点", "系统通知申报人、负责人及相关人员"),
        ("条件分支（如国内/出国）", "预申报线 / 正式立项线"),
        ("审批通过", "立项通过，进入在研执行"),
        ("自动归档", "结题（或历史补录确认）后项目资料归档"),
    ]
    for a, b in mapping:
        r = oa.add_row().cells
        r[0].text = a
        r[1].text = b

    doc.add_heading("六、立项与在研要点（文字摘要）", level=1)
    doc.add_heading("6.1 立项阶段", level=2)
    for t in [
        "预申报：由部门负责人审核；未通过则退回修改，科研人员继续填报。",
        "正式立项：由科研管理部门审核；未通过一般退回预申报阶段补充材料。",
        "立项通过后，项目进入在研执行期，系统生成项目编号（院内可对外通报）。",
    ]:
        doc.add_paragraph(t, style="List Bullet")

    doc.add_heading("6.2 在研阶段", level=2)
    for t in [
        "科研人员并行维护：经费、进度里程碑、阶段过程记录、成果与项目材料。",
        "若负责人、经费、期限等需调整：须先提交变更说明，经科研管理部门审核后再执行。",
        "若项目需暂停或进入待验收等状态：同样走变更审批，避免擅自改状态。",
    ]:
        doc.add_paragraph(t, style="List Bullet")

    doc.add_heading("6.3 结题与归档", level=2)
    for t in [
        "结题前须满足：里程碑完成（含结题类节点）、成果登记、必备材料齐全、经费使用不超总预算等（由系统在申请时核查）。",
        "科研管理部门确认结题后，项目资料归入档案库，后续以查询、统计为主。",
        "历史存量项目可通过「历史补录」通道补登信息后确认归档（见图4）。",
    ]:
        doc.add_paragraph(t, style="List Bullet")

    doc.add_heading("七、汇报使用建议", level=1)
    for t in [
        "主汇报建议使用「图1 全生命周期」+「图2、图3 立项审批（上下）」；在研与历史补录见图4、图5。",
        "对外汇报请将「科研管理部门」替换为本院实际科室名称，必要时在图旁加院徽与制度文号。",
        "若需可编辑流程图，可将 docs/_lifecycle_flow_assets 目录下 PNG 导入 ProcessOn / Visio 描摹。",
        "技术实施细节、接口与权限矩阵见 docs/rpm_lifecycle_acceptance.md（技术人员查阅，不必放入本次汇报稿）。",
    ]:
        doc.add_paragraph(t, style="List Bullet")

    doc.add_paragraph()
    end = doc.add_paragraph("— 文档结束 —")
    end.alignment = WD_ALIGN_PARAGRAPH.CENTER


PNG_FRIENDLY_NAMES: dict[str, str] = {
    "fig1_lifecycle": "01-lifecycle-overview-lr.png",
    "fig2_approval": "02-approval-submit-review.png",
    "fig2b_approval_result": "03-approval-result.png",
    "fig3_inprogress": "04-inprogress-collaboration.png",
    "fig4_historical": "05-historical-archive.png",
}

PNG_DISPLAY_NAMES: dict[str, str] = {
    "fig1_lifecycle": "图1-全生命周期总览-横向",
    "fig2_approval": "图2-立项审批-申报与审核",
    "fig2b_approval_result": "图3-立项审批-审核结果",
    "fig3_inprogress": "图4-在研期组织协作",
    "fig4_historical": "图5-历史项目补录",
}


def export_all_png(out_dir: Path | None = None) -> int:
    """仅导出 PNG（不生成 Word）。"""
    target = out_dir or PNG_EXPORT_DIR
    target.mkdir(parents=True, exist_ok=True)
    failed: list[str] = []
    for fig_id, caption, mermaid_src in MERMAID_DIAGRAMS:
        fname = PNG_FRIENDLY_NAMES.get(fig_id, f"{fig_id}.png")
        out_path = target / fname
        width = 2600 if fig_id == "fig1_lifecycle" else 1400
        ok = render_mermaid_png(mermaid_src, out_path, width=width)
        if ok:
            print(f"OK  {out_path} ({out_path.stat().st_size // 1024} KB)")
        else:
            failed.append(fname)
            print(f"FAIL {fname}", file=sys.stderr)
    # 同步一份到 _lifecycle_flow_assets（供 docx 脚本复用）
    asset_dir = ASSET_DIR
    asset_dir.mkdir(parents=True, exist_ok=True)
    for fig_id, _, mermaid_src in MERMAID_DIAGRAMS:
        src = target / PNG_FRIENDLY_NAMES.get(fig_id, f"{fig_id}.png")
        if src.is_file():
            (asset_dir / f"{fig_id}.png").write_bytes(src.read_bytes())
    readme = target / "README.txt"
    lines = [
        "科研项目管理系统全生命周期组织流程图（PNG）",
        "生成: python script/shell/generate_rpm_lifecycle_org_flow_docx.py --png-only",
        "图1 为横向排版（LR），便于插入 Word/PPT。",
        "",
        "文件对照：",
    ]
    for fig_id, fname in PNG_FRIENDLY_NAMES.items():
        lines.append(f"  {fname}  ->  {PNG_DISPLAY_NAMES.get(fig_id, fig_id)}")
    readme.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"\n导出目录: {target.resolve()}")
    if failed:
        print(f"失败: {failed}", file=sys.stderr)
        return 1
    return 0


def main() -> int:
    ASSET_DIR.mkdir(parents=True, exist_ok=True)
    doc = Document()
    add_center_title(doc, "科研项目管理系统")
    add_center_title(doc, "全生命周期组织流程说明", size_pt=18)
    add_center_title(doc, "（院内汇报版）", size_pt=14)
    add_body(doc)

    OUT_DOCX.parent.mkdir(parents=True, exist_ok=True)
    if OUT_DOCX.exists():
        try:
            OUT_DOCX.unlink()
        except OSError:
            fallback = OUT_DOCX.with_name("rpm_project_lifecycle_org_flow_new.docx")
            doc.save(fallback)
            print(f"Primary locked; saved: {fallback}")
            print(f"Assets: {ASSET_DIR}")
            return 0

    doc.save(OUT_DOCX)
    print(f"Generated: {OUT_DOCX}")
    print(f"Assets:    {ASSET_DIR}")
    missing = [f for f, _, _ in MERMAID_DIAGRAMS if not (ASSET_DIR / f"{f}.png").is_file()]
    if missing:
        print(f"Missing PNG (insert manually): {missing}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="生成 RPM 组织流程 Word 和/或 PNG")
    parser.add_argument(
        "--png-only",
        action="store_true",
        help="仅导出 PNG 到 docs/rpm_lifecycle_flow_png",
    )
    parser.add_argument(
        "--out-dir",
        type=str,
        default="",
        help="PNG 输出目录（默认 docs/rpm_lifecycle_flow_png）",
    )
    args = parser.parse_args()
    if args.png_only:
        out = Path(args.out_dir) if args.out_dir else None
        raise SystemExit(export_all_png(out))
    raise SystemExit(main())
