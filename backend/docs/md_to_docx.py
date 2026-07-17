# -*- coding: utf-8 -*-
"""将 rpm_progress_summary.md 转为 Word 文档"""

import re
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

INPUT_MD = Path(__file__).parent / "rpm_progress_summary.md"
OUTPUT_DOCX = Path(__file__).parent / "RPM_Progress_Summary.docx"
DOCS_DIR = Path(__file__).parent

FONT_BODY = "微软雅黑"
FONT_CODE = "Consolas"
COLOR_PRIMARY = RGBColor(0x1A, 0x56, 0xDB)
COLOR_HEADER_BG = RGBColor(0x1A, 0x56, 0xDB)
COLOR_HEADER_TEXT = RGBColor(0xFF, 0xFF, 0xFF)
COLOR_MUTED = RGBColor(0x64, 0x74, 0x8B)


def set_run_font(run, name=FONT_BODY, size=11, bold=False, color=None, italic=False):
    run.font.name = name
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.italic = italic
    if color:
        run.font.color.rgb = color


def add_formatted_text(paragraph, text, base_size=11):
    """解析 **bold** 与 `code` 内联格式"""
    pattern = re.compile(r"(\*\*[^*]+\*\*|`[^`]+`|\*[^*]+\*)")
    pos = 0
    for m in pattern.finditer(text):
        if m.start() > pos:
            run = paragraph.add_run(text[pos : m.start()])
            set_run_font(run, size=base_size)
        chunk = m.group(0)
        if chunk.startswith("**") and chunk.endswith("**"):
            run = paragraph.add_run(chunk[2:-2])
            set_run_font(run, size=base_size, bold=True)
        elif chunk.startswith("`") and chunk.endswith("`"):
            run = paragraph.add_run(chunk[1:-1])
            set_run_font(run, name=FONT_CODE, size=base_size - 1)
        elif chunk.startswith("*") and chunk.endswith("*"):
            run = paragraph.add_run(chunk[1:-1])
            set_run_font(run, size=base_size, italic=True)
        else:
            run = paragraph.add_run(chunk)
            set_run_font(run, size=base_size)
        pos = m.end()
    if pos < len(text):
        run = paragraph.add_run(text[pos:])
        set_run_font(run, size=base_size)


def parse_table_row(line: str) -> list[str]:
    line = line.strip().strip("|")
    return [c.strip() for c in line.split("|")]


def is_separator_row(cells: list[str]) -> bool:
    return all(re.match(r"^:?-+:?$", c.replace(" ", "")) for c in cells if c)


def add_table(doc: Document, rows: list[list[str]]):
    if len(rows) < 2:
        return
    header = rows[0]
    if is_separator_row(rows[1]):
        body_rows = rows[2:]
    else:
        body_rows = rows[1:]
    if not body_rows:
        return

    ncols = len(header)
    table = doc.add_table(rows=1 + len(body_rows), cols=ncols)
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER

    for j, h in enumerate(header):
        cell = table.rows[0].cells[j]
        cell.text = ""
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        run = p.add_run(h)
        set_run_font(run, size=10, bold=True)

    for i, row in enumerate(body_rows):
        for j in range(ncols):
            val = row[j] if j < len(row) else ""
            cell = table.rows[i + 1].cells[j]
            cell.text = ""
            p = cell.paragraphs[0]
            add_formatted_text(p, val, base_size=10)

    doc.add_paragraph()


def add_image(doc: Document, alt: str, rel_path: str):
    img_path = (DOCS_DIR / rel_path.replace("/", "\\")).resolve()
    if not img_path.exists():
        p = doc.add_paragraph()
        run = p.add_run(f"[图片缺失: {rel_path}]")
        set_run_font(run, size=10, italic=True, color=RGBColor(0xDC, 0x26, 0x26))
        return
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture(str(img_path), width=Cm(15.5))
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(4)
    if alt:
        cap = doc.add_paragraph()
        cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
        cr = cap.add_run(alt)
        set_run_font(cr, size=9, color=COLOR_MUTED, italic=True)
        cap.paragraph_format.space_after = Pt(10)


def build_document():
    text = INPUT_MD.read_text(encoding="utf-8")
    lines = text.splitlines()
    doc = Document()

    section = doc.sections[0]
    section.top_margin = Cm(2.5)
    section.bottom_margin = Cm(2.5)
    section.left_margin = Cm(2.8)
    section.right_margin = Cm(2.8)

    style = doc.styles["Normal"]
    style.font.name = FONT_BODY
    style._element.rPr.rFonts.set(qn("w:eastAsia"), FONT_BODY)
    style.font.size = Pt(11)

    i = 0
    in_code = False
    code_lines: list[str] = []
    table_lines: list[str] = []

    def flush_table():
        nonlocal table_lines
        if table_lines:
            rows = [parse_table_row(ln) for ln in table_lines]
            add_table(doc, rows)
            table_lines = []

    while i < len(lines):
        line = lines[i]

        if line.strip().startswith("|") and "|" in line.strip()[1:]:
            table_lines.append(line)
            i += 1
            continue
        else:
            flush_table()

        if line.strip().startswith("```"):
            if in_code:
                p = doc.add_paragraph()
                run = p.add_run("\n".join(code_lines))
                set_run_font(run, name=FONT_CODE, size=9)
                p.paragraph_format.left_indent = Cm(0.5)
                p.paragraph_format.space_before = Pt(4)
                p.paragraph_format.space_after = Pt(4)
                code_lines = []
                in_code = False
            else:
                in_code = True
            i += 1
            continue

        if in_code:
            code_lines.append(line)
            i += 1
            continue

        stripped = line.strip()

        img_match = re.match(r"!\[([^\]]*)\]\(([^)]+)\)", stripped)
        if img_match:
            add_image(doc, img_match.group(1), img_match.group(2))
            i += 1
            continue

        if stripped == "---":
            doc.add_paragraph()
            i += 1
            continue

        if stripped.startswith("# ") and not stripped.startswith("## "):
            title = stripped[2:].strip()
            p = doc.add_heading("", level=0)
            run = p.add_run(title)
            set_run_font(run, size=22, bold=True, color=COLOR_PRIMARY)
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            i += 1
            continue

        if stripped.startswith("## "):
            p = doc.add_heading("", level=1)
            run = p.add_run(stripped[3:].strip())
            set_run_font(run, size=16, bold=True, color=COLOR_PRIMARY)
            i += 1
            continue

        if stripped.startswith("### "):
            p = doc.add_heading("", level=2)
            run = p.add_run(stripped[4:].strip())
            set_run_font(run, size=14, bold=True, color=RGBColor(0x0F, 0x3A, 0x8C))
            i += 1
            continue

        if stripped.startswith("#### "):
            p = doc.add_heading("", level=3)
            run = p.add_run(stripped[5:].strip())
            set_run_font(run, size=12, bold=True)
            i += 1
            continue

        if stripped.startswith("> "):
            meta = stripped[2:].strip()
            p = doc.add_paragraph()
            add_formatted_text(p, meta, base_size=10)
            for run in p.runs:
                run.font.color.rgb = COLOR_MUTED
            p.paragraph_format.space_after = Pt(6)
            i += 1
            continue

        num_match = re.match(r"^(\d+)\.\s+(.*)", stripped)
        if num_match:
            p = doc.add_paragraph(style="List Number")
            add_formatted_text(p, num_match.group(2), base_size=11)
            i += 1
            continue

        if stripped.startswith("- "):
            p = doc.add_paragraph(style="List Bullet")
            add_formatted_text(p, stripped[2:], base_size=11)
            i += 1
            continue

        if stripped.startswith("**【截图占位") or stripped.startswith("【截图占位"):
            p = doc.add_paragraph()
            run = p.add_run(stripped.strip("*"))
            set_run_font(run, size=11, italic=True, color=RGBColor(0x94, 0xA3, 0xB8))
            p.paragraph_format.space_before = Pt(8)
            p.paragraph_format.space_after = Pt(4)
            p.paragraph_format.left_indent = Cm(0.5)
            i += 1
            continue

        if stripped.startswith("*预期展示") or stripped.startswith("*预期展示内容"):
            p = doc.add_paragraph()
            run = p.add_run(stripped.strip("*"))
            set_run_font(run, size=10, italic=True, color=COLOR_MUTED)
            p.paragraph_format.left_indent = Cm(0.8)
            i += 1
            continue

        if stripped.startswith("*") and stripped.endswith("*") and not stripped.startswith("**"):
            p = doc.add_paragraph()
            run = p.add_run(stripped.strip("*"))
            set_run_font(run, size=10, italic=True, color=COLOR_MUTED)
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            i += 1
            continue

        if stripped:
            p = doc.add_paragraph()
            add_formatted_text(p, stripped, base_size=11)
            p.paragraph_format.space_after = Pt(4)
        i += 1

    flush_table()

    # 页脚
    footer_p = doc.add_paragraph()
    footer_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = footer_p.add_run("— 科研项目管理系统 · 进展说明材料 —")
    set_run_font(run, size=9, color=COLOR_MUTED)

    doc.save(str(OUTPUT_DOCX))
    print(f"Generated: {OUTPUT_DOCX}")


if __name__ == "__main__":
    build_document()
