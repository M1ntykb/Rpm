# -*- coding: utf-8 -*-
"""Apply / verify RPM workflow Phase-C hotfix on local + remote master DBs.

Credentials:
  - local: application-dev.yml defaults (ry_vue_5.x)
  - remote: RuoYi-Vue-Plus-5.X/docker/rpm-stack/.env (not printed)
"""
from __future__ import annotations

import argparse
import pathlib
import re
import sys
from datetime import datetime

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

ROOT = pathlib.Path(__file__).resolve().parents[3]
SQL_FILE = pathlib.Path(__file__).resolve().parent / "rpm_workflow_phase_c_hotfix.sql"
ENV_FILE = ROOT / "RuoYi-Vue-Plus-5.X" / "docker" / "rpm-stack" / ".env"
BACKUP_DIR = pathlib.Path(__file__).resolve().parent / "_phase_c_backups"

CODES = (
    "rpm_project_acceptance",
    "rpm_project_terminate",
    "rpm_collection_submit",
)
FORM_PATH = "/workflow/rpmFlow/handle/index"
COLLECTION_ID = 2041050000000000001


def parse_env(path: pathlib.Path) -> dict[str, str]:
    out: dict[str, str] = {}
    if not path.exists():
        return out
    for line in path.read_text(encoding="utf-8").splitlines():
        s = line.strip()
        if not s or s.startswith("#") or "=" not in s:
            continue
        k, v = s.split("=", 1)
        out[k.strip()] = v.strip()
    return out


def split_sql(text: str) -> list[str]:
    parts: list[str] = []
    buf: list[str] = []
    for line in text.splitlines():
        s = line.strip()
        if not s or s.startswith("--"):
            continue
        buf.append(line)
        if s.endswith(";"):
            parts.append("\n".join(buf))
            buf = []
    if buf:
        parts.append("\n".join(buf))
    return parts


def connect(host: str, port: int, user: str, password: str, database: str):
    return pymysql.connect(
        host=host,
        port=port,
        user=user,
        password=password,
        database=database,
        charset="utf8mb4",
        autocommit=False,
    )


def backup(conn, label: str) -> pathlib.Path:
    BACKUP_DIR.mkdir(parents=True, exist_ok=True)
    ts = datetime.now().strftime("%Y%m%d_%H%M%S")
    path = BACKUP_DIR / f"phase_c_{label}_{ts}.sql"
    lines = [
        f"-- Phase C backup {label} {ts}",
        f"-- database snapshot for rollback reference",
        "",
    ]
    with conn.cursor() as cur:
        cur.execute(
            """
            SELECT id, flow_code, flow_name, version, is_publish, del_flag, HEX(flow_name)
            FROM flow_definition
            WHERE flow_code IN %s OR id=%s
            ORDER BY flow_code, id
            """,
            (CODES, COLLECTION_ID),
        )
        lines.append("-- flow_definition")
        for r in cur.fetchall():
            lines.append(f"-- DEF {r}")
            lines.append(
                "UPDATE flow_definition SET flow_name=%s, del_flag=%s, is_publish=%s, version=%s "
                "WHERE id=%s; -- restore hint"
                % (
                    repr(r[2]),
                    repr(r[5]),
                    repr(r[4]),
                    repr(r[3]),
                    r[0],
                )
            )

        cur.execute(
            """
            SELECT n.id, d.flow_code, n.node_code, n.node_type, n.node_name,
                   n.form_path, n.permission_flag, n.del_flag
            FROM flow_node n
            JOIN flow_definition d ON d.id = n.definition_id
            WHERE d.flow_code IN %s OR d.id=%s
            ORDER BY d.flow_code, n.id
            """,
            (CODES, COLLECTION_ID),
        )
        lines.append("\n-- flow_node")
        for r in cur.fetchall():
            lines.append(f"-- NODE {r}")
            lines.append(
                "UPDATE flow_node SET form_path=%s, node_name=%s, del_flag=%s WHERE id=%s; -- restore hint"
                % (repr(r[5]), repr(r[4]), repr(r[7]), r[0])
            )

        cur.execute(
            """
            SELECT s.id, d.flow_code, s.now_node_code, s.next_node_code, s.skip_type, s.del_flag
            FROM flow_skip s
            JOIN flow_definition d ON d.id = s.definition_id
            WHERE d.flow_code IN %s OR d.id=%s
            ORDER BY d.flow_code, s.id
            """,
            (CODES, COLLECTION_ID),
        )
        lines.append("\n-- flow_skip")
        for r in cur.fetchall():
            lines.append(f"-- SKIP {r}")
            lines.append(
                "UPDATE flow_skip SET del_flag=%s WHERE id=%s; -- restore hint" % (repr(r[5]), r[0])
            )

    path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return path


def apply_sql(conn) -> int:
    sql = SQL_FILE.read_text(encoding="utf-8")
    n = 0
    with conn.cursor() as cur:
        for stmt in split_sql(sql):
            cur.execute(stmt)
            n += cur.rowcount if cur.rowcount and cur.rowcount > 0 else 0
    conn.commit()
    return n


def verify(conn, label: str) -> bool:
    ok = True
    with conn.cursor() as cur:
        cur.execute(
            """
            SELECT id, flow_code, flow_name, version, is_publish, del_flag
            FROM flow_definition
            WHERE flow_code IN %s
            ORDER BY flow_code, id
            """,
            (CODES,),
        )
        print(f"[{label}] definitions:")
        for r in cur.fetchall():
            print(" ", r)
            if r[1] == "rpm_collection_submit" and str(r[5]) != "0":
                print("  FAIL: collection still soft-deleted")
                ok = False
            if r[1] == "rpm_collection_submit" and ("?" in (r[2] or "") or r[2] == "rpm_collection_submit"):
                print("  WARN: collection name still bad:", r[2])
            if r[1] == "rpm_project_terminate" and r[2] == "rpm_project_terminate":
                print("  WARN: terminate name still code")
                ok = False

        cur.execute(
            """
            SELECT d.flow_code, n.node_code, n.form_path, n.del_flag
            FROM flow_node n
            JOIN flow_definition d ON d.id = n.definition_id
            WHERE d.flow_code IN %s
              AND n.node_type = 1
              AND IFNULL(d.del_flag,'0')='0'
              AND IFNULL(n.del_flag,'0')='0'
            ORDER BY d.flow_code, n.node_code
            """,
            (CODES,),
        )
        print(f"[{label}] user-task form_path:")
        rows = cur.fetchall()
        if not rows:
            print("  FAIL: no user tasks")
            ok = False
        for r in rows:
            print(" ", r)
            if r[2] != FORM_PATH:
                print("  FAIL: missing form_path")
                ok = False

        cur.execute(
            """
            SELECT COUNT(*) FROM flow_node
            WHERE definition_id=%s AND IFNULL(del_flag,'0')='1'
            """,
            (COLLECTION_ID,),
        )
        soft_nodes = cur.fetchone()[0]
        cur.execute(
            """
            SELECT COUNT(*) FROM flow_skip
            WHERE definition_id=%s AND IFNULL(del_flag,'0')='1'
            """,
            (COLLECTION_ID,),
        )
        soft_skips = cur.fetchone()[0]
        print(f"[{label}] collection soft-deleted nodes/skips = {soft_nodes}/{soft_skips}")
        if soft_nodes or soft_skips:
            ok = False
    return ok


def run_one(label: str, host: str, port: int, user: str, password: str, database: str, apply: bool) -> bool:
    print(f"\n===== {label} {host}:{port}/{database} =====")
    conn = connect(host, port, user, password, database)
    try:
        b = backup(conn, label)
        print(f"backup -> {b}")
        if apply:
            affected = apply_sql(conn)
            print(f"apply rowcount_sum~={affected}")
        return verify(conn, label)
    finally:
        conn.close()


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--apply", action="store_true", help="apply hotfix (default: verify only)")
    ap.add_argument("--local-only", action="store_true")
    ap.add_argument("--remote-only", action="store_true")
    args = ap.parse_args()

    env = parse_env(ENV_FILE)
    targets = []
    if not args.remote_only:
        targets.append(
            ("LOCAL", "localhost", 3306, "root", "123456", "ry_vue_5.x")
        )
    if not args.local_only:
        targets.append(
            (
                "REMOTE",
                env.get("RPM_MYSQL_HOST", "172.16.17.102"),
                int(env.get("RPM_MYSQL_PORT", "3306")),
                env.get("RPM_MYSQL_USER", "root"),
                env.get("RPM_MYSQL_PASSWORD", ""),
                env.get("RPM_MYSQL_MASTER_DB", "base_hk_project_v2"),
            )
        )

    all_ok = True
    for t in targets:
        all_ok = run_one(*t, apply=args.apply) and all_ok
    print("\nRESULT:", "PASS" if all_ok else "FAIL")
    return 0 if all_ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
