# -*- coding: utf-8 -*-
from pathlib import Path
from docx import Document
from openpyxl import Workbook

OUT = Path(__file__).resolve().parents[1] / "fixtures" / "rpm-case-510001"
OUT.mkdir(parents=True, exist_ok=True)

TITLE = "华北有色锂资源赋存规律与高效利用关键技术研究"
UNIT = "技术创新中心"
LEADER = "科研专员测试号"
PERIOD = "2026-01-01 至 2026-12-31"

FILES = {
    "01-科研项目申报表.docx": (
        "科研项目申报表",
        [
            "一、立项背景与必要性：围绕华北有色矿区锂资源勘查与高效利用需求，开展赋存规律与工艺关键技术研究。",
            "二、研究基础：团队已具备矿物加工、地球化学分析与中试平台基础条件。",
            "三、研究内容与进度计划：2026Q1 资料收集与方案细化；Q2 样品采集与分析；Q3 工艺试验；Q4 总结与成果凝练。",
            "四、预期目标：形成赋存规律认识报告1份、关键工艺参数包1套、学术论文1篇。",
            "五、技术路线：野外调查—样品测试—机理分析—工艺验证—成果集成。",
            "六、创新点：多尺度赋存表征与选冶衔接的一体化技术路线。",
            "七、预期效益：支撑后续工程示范与成果转化。",
            "八、研究摘要：本项目面向锂资源高效利用，系统研究赋存状态并形成可工程化工艺路径。",
        ],
    ),
    "02-任务书.docx": (
        "科研项目任务书",
        [
            "任务一：查明典型矿段锂赋存状态与分布规律。",
            "任务二：优选选冶关键工艺参数并完成中试验证。",
            "任务三：形成技术报告、论文及知识产权成果。",
            "考核指标：研究报告1份、论文≥1篇、工艺试验记录齐全。",
        ],
    ),
    "03-实施方案.docx": (
        "实施方案",
        [
            "实施组织：项目负责人统筹，专员负责采样与填报，部门负责人审核节点。",
            "进度控制：按月填报进展，按季度开展节点检查。",
            "质量控制：样品平行样与空白样控制，数据双人复核。",
            "风险对策：采样受阻时启用备选矿段；设备故障启用协作单位平台。",
        ],
    ),
    "04-开题报告.docx": (
        "开题报告",
        [
            "选题依据：锂资源战略意义突出，赋存规律认识不足制约利用率提升。",
            "国内外现状：已有选冶工艺成熟度较高，但针对本区矿石类型的匹配研究不足。",
            "研究内容、方法与可行性分析见申报表与任务书。",
            "开题结论：研究目标明确、技术路线可行，同意按计划实施。",
        ],
    ),
    "06-月度阶段进展-2026-06.docx": (
        "2026年6月阶段进展材料",
        [
            "本月完成重点矿段补充采样12组，完成主量/微量元素测试8组。",
            "设备使用：XRF、ICP 运行正常，机时合计46小时。",
            "人员投入：负责人8人日，专员22人日。",
            "下月计划：开展浮选条件试验并形成阶段性工艺记录。",
        ],
    ),
}


def write_docx(name: str, heading: str, paragraphs: list[str]) -> None:
    d = Document()
    d.add_heading(heading, 0)
    d.add_paragraph(f"项目名称：{TITLE}")
    d.add_paragraph(f"承担单位：{UNIT}")
    d.add_paragraph(f"项目负责人：{LEADER}")
    d.add_paragraph(f"计划周期：{PERIOD}")
    d.add_paragraph("")
    for p in paragraphs:
        d.add_paragraph(p)
    d.save(OUT / name)


def write_budget() -> None:
    wb = Workbook()
    ws = wb.active
    ws.title = "经费预算"
    ws.append(["科目编码", "科目名称", "金额(元)", "占比%", "备注"])
    for row in [
        ("D01", "设备费", 80000, 20, "分析测试与小型设备"),
        ("D02", "材料费", 60000, 15, "试剂与耗材"),
        ("D03", "测试化验加工费", 100000, 25, "外协分析"),
        ("D06", "劳务费", 120000, 30, "研究人员劳务"),
        ("D07", "其他支出", 40000, 10, "差旅与会议"),
    ]:
        ws.append(list(row))
    ws.append([])
    ws.append(["合计", "", 400000, 100, ""])
    wb.save(OUT / "05-经费预算表.xlsx")


def write_pdf() -> None:
    stream = b"BT /F1 12 Tf 72 720 Td (Paper: Li occurrence research progress) Tj T* (Project case 510001) Tj ET"
    objects = [
        b"1 0 obj<< /Type /Catalog /Pages 2 0 R >>endobj\n",
        b"2 0 obj<< /Type /Pages /Kids [3 0 R] /Count 1 >>endobj\n",
        b"3 0 obj<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>endobj\n",
        f"4 0 obj<< /Length {len(stream)} >>stream\n".encode() + stream + b"\nendstream\nendobj\n",
        b"5 0 obj<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>endobj\n",
    ]
    pdf = bytearray(b"%PDF-1.4\n")
    offsets = [0]
    for obj in objects:
        offsets.append(len(pdf))
        pdf.extend(obj)
    xref_pos = len(pdf)
    pdf.extend(f"xref\n0 {len(objects) + 1}\n".encode())
    pdf.extend(b"0000000000 65535 f \n")
    for off in offsets[1:]:
        pdf.extend(f"{off:010d} 00000 n \n".encode())
    pdf.extend(f"trailer<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref_pos}\n%%EOF\n".encode())
    (OUT / "07-论文-锂赋存状态研究进展.pdf").write_bytes(pdf)


def main() -> None:
    for old in OUT.iterdir():
        old.unlink()
    for name, (heading, paras) in FILES.items():
        write_docx(name, heading, paras)
    write_budget()
    write_pdf()
    for p in sorted(OUT.iterdir()):
        print(f"{p.name}\t{p.stat().st_size}")


if __name__ == "__main__":
    main()
