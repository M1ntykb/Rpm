# -*- coding: utf-8 -*-
"""将存量 project_no 修正为华勘院口径 HKYGS{年}-{类}[Z]{流水}。"""
from __future__ import annotations

import re
import sys
from collections import defaultdict

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

OFFICIAL_NAME_MAP = [
    ("%刚果（金）矿山数字孪生系统构建研究%", "HKYGS2026-C1"),
    ("%光伏桩基H型钢立柱施工工艺改进与创新%", "HKYGS2026-C2"),
    ("%露天矿山开采边坡三维地质建模与稳定性分析应用%", "HKYGS2026-C3"),
    ("%高陡复杂地形条件下崩落法采矿诱发滑坡机理研究%", "HKYGS2026-C4"),
    ("%基于多模型耦合与深度学习的露天矿边坡智能预警方法研究%", "HKYGS2026-C5"),
    ("%复杂水文地质条件下超前探水与注浆治理技术研究%", "HKYGS2026-C6"),
    ("科研项目管理系统", "HKYGS2026-CZ1"),  # exact
    ("%矿山多参数智能监测设备一体化升级与标准化研究%", "HKYGS2026-CZ2"),
    ("%全国矿山水工环自动化监测预警平台关键技术研%", "HKYGS2026-CZ3"),
]

HKYGS_RE = re.compile(r"^HKYGS\d{4}-[ABCOX]Z?\d+$")
YEAR_RE = re.compile(r"^(?:RP|HKYGS)(\d{4})")


def normalize_cat(cat: str | None) -> str:
    c = (cat or "X").strip().upper()
    return c if c in {"A", "B", "C", "O"} else "X"


def extract_year(row) -> int:
    no = row["project_no"] or ""
    m = YEAR_RE.match(no)
    if m:
        return int(m.group(1))
    for key in ("approve_pass_time", "formal_apply_time", "create_time"):
        dt = row.get(key)
        if dt is not None:
            return int(dt.year)
    return 2026


def main() -> None:
    conn = pymysql.connect(
        host="127.0.0.1",
        port=3306,
        user="root",
        password="123456",
        database="rpm_research_project",
        charset="utf8mb4",
        cursorclass=pymysql.cursors.DictCursor,
        autocommit=False,
    )
    try:
        with conn.cursor() as cur:
            cur.execute(
                """
                SELECT project_id, project_no, project_name, project_category,
                       apply_status, project_status, approve_pass_time,
                       formal_apply_time, create_time
                FROM rpm_project
                WHERE del_flag = '0'
                ORDER BY project_id
                """
            )
            rows = list(cur.fetchall())
            print("=== BEFORE ===")
            for r in rows:
                print(
                    f"{r['project_id']}\t{r['project_no']}\t{r['project_category']}\t{r['project_name']}"
                )

            assigned: dict[int, str] = {}
            used: set[str] = set()

            # 1) official name mappings
            for pattern, new_no in OFFICIAL_NAME_MAP:
                for r in rows:
                    pid = r["project_id"]
                    if pid in assigned:
                        continue
                    name = r["project_name"] or ""
                    if pattern.startswith("%") and pattern.endswith("%"):
                        key = pattern.strip("%")
                        ok = key in name
                    else:
                        ok = name == pattern
                    if ok:
                        if new_no in used:
                            print(f"[WARN] skip duplicate official {new_no} for {pid}")
                            continue
                        assigned[pid] = new_no
                        used.add(new_no)
                        print(f"[MAP] {pid} -> {new_no} ({name})")

            # retain already-official numbers
            for r in rows:
                pid = r["project_id"]
                no = (r["project_no"] or "").strip()
                if pid in assigned:
                    continue
                if no and HKYGS_RE.match(no):
                    assigned[pid] = no
                    used.add(no)

            # 2) resequence non-official numbered projects
            todo = [
                r
                for r in rows
                if r["project_id"] not in assigned
                and r["project_no"]
                and str(r["project_no"]).strip()
            ]
            groups: dict[tuple[int, str], list] = defaultdict(list)
            for r in todo:
                groups[(extract_year(r), normalize_cat(r["project_category"]))].append(r)

            # seed sequences from already used official numbers;
            # 2026 年 C 类预留通知附件号段 C1-C6 / CZ1-CZ3，避免演示数据占号
            seq_max: dict[tuple[int, str, bool], int] = defaultdict(int)
            seq_max[(2026, "C", False)] = 6
            seq_max[(2026, "C", True)] = 3
            for no in used:
                m = re.match(r"^HKYGS(\d{4})-([ABCOX])(Z?)(\d+)$", no)
                if not m:
                    continue
                yr, cat, z, seq = int(m.group(1)), m.group(2), m.group(3), int(m.group(4))
                seq_max[(yr, cat, bool(z))] = max(seq_max[(yr, cat, bool(z))], seq)

            for (yr, cat), items in sorted(groups.items()):
                items.sort(key=lambda x: x["project_id"])
                for r in items:
                    key = (yr, cat, False)
                    seq_max[key] += 1
                    candidate = f"HKYGS{yr}-{cat}{seq_max[key]}"
                    while candidate in used:
                        seq_max[key] += 1
                        candidate = f"HKYGS{yr}-{cat}{seq_max[key]}"
                    assigned[r["project_id"]] = candidate
                    used.add(candidate)
                    print(
                        f"[RESEQ] {r['project_id']} {r['project_no']} -> {candidate}"
                    )

            # apply updates
            updates = 0
            for r in rows:
                pid = r["project_id"]
                if pid not in assigned:
                    continue
                new_no = assigned[pid]
                old_no = r["project_no"]
                if old_no == new_no:
                    continue
                cur.execute(
                    "UPDATE rpm_project SET project_no=%s, update_time=NOW() WHERE project_id=%s AND del_flag='0'",
                    (new_no, pid),
                )
                updates += cur.rowcount

            conn.commit()
            print(f"\n=== UPDATED ROWS: {updates} ===")

            cur.execute(
                """
                SELECT project_id, project_no, project_name, project_category,
                       apply_status, project_status
                FROM rpm_project
                WHERE del_flag = '0'
                ORDER BY project_no IS NULL, project_no, project_id
                """
            )
            print("=== AFTER ===")
            for r in cur.fetchall():
                print(
                    f"{r['project_id']}\t{r['project_no']}\t{r['project_category']}\t{r['project_name']}"
                )
    finally:
        conn.close()


if __name__ == "__main__":
    main()
