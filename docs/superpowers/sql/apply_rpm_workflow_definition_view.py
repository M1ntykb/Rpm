# -*- coding: utf-8 -*-
"""Apply rpm_workflow_definition_view_bind.sql to local + remote master DB."""
from __future__ import annotations

import pathlib
import sys

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

HERE = pathlib.Path(__file__).resolve().parent  # .../docs/superpowers/sql
REPO = HERE.parents[2]  # .../RuoYi-Vue-Plus-5.X
SQL_FILE = REPO / "backend" / "script" / "sql" / "rpm_workflow_definition_view_bind.sql"
ENV_FILE = REPO / "backend" / "docker" / "rpm-stack" / ".env"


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


def apply(host, port, user, password, database, label, sql_text: str) -> None:
    print(f"\n===== APPLY {label} {host}:{port}/{database} =====")
    conn = pymysql.connect(
        host=host,
        port=port,
        user=user,
        password=password,
        database=database,
        charset="utf8mb4",
        autocommit=False,
    )
    try:
        with conn.cursor() as cur:
            for stmt in split_sql(sql_text):
                cur.execute(stmt)
                if stmt.lstrip().upper().startswith("SELECT"):
                    rows = cur.fetchall()
                    print(" ", rows)
            conn.commit()
            cur.execute(
                """
                SELECT r.role_key, GROUP_CONCAT(rm.menu_id ORDER BY rm.menu_id)
                FROM sys_role r
                JOIN sys_role_menu rm ON rm.role_id = r.role_id
                WHERE r.role_key LIKE 'rpm%%'
                  AND rm.menu_id IN (11616,11620,11700,11850,11851,1920,1921)
                GROUP BY r.role_key
                ORDER BY r.role_key
                """
            )
            print("role menus:", cur.fetchall())
            cur.execute(
                """
                SELECT COUNT(*) FROM sys_role_menu rm
                JOIN sys_role r ON r.role_id = rm.role_id
                JOIN sys_menu m ON m.menu_id = rm.menu_id
                WHERE r.role_key LIKE 'rpm%%' AND m.perms = 'workflow:definition:edit'
                """
            )
            print("rpm definition:edit count (expect 0):", cur.fetchone()[0])
    finally:
        conn.close()


def main() -> int:
    if not SQL_FILE.exists():
        print("missing", SQL_FILE)
        return 1
    sql_text = SQL_FILE.read_text(encoding="utf-8")
    env = parse_env(ENV_FILE)

    apply("localhost", 3306, "root", "123456", "ry_vue_5.x", "LOCAL", sql_text)
    apply(
        env.get("RPM_MYSQL_HOST", "172.16.17.102"),
        int(env.get("RPM_MYSQL_PORT", "3306")),
        env.get("RPM_MYSQL_USER", "root"),
        env.get("RPM_MYSQL_PASSWORD", ""),
        env.get("RPM_MYSQL_MASTER_DB", "base_hk_project_v2"),
        "REMOTE",
        sql_text,
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
