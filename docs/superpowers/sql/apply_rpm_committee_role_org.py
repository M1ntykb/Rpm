# -*- coding: utf-8 -*-
"""Apply rpm_committee_role_org_seed.sql to local + remote master DB."""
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
SQL_FILE = REPO / "backend" / "script" / "sql" / "rpm_committee_role_org_seed.sql"
ENV_FILE = REPO / "backend" / "docker" / "rpm-stack" / ".env"
OUT_COPY = HERE / "rpm_committee_role_org_seed.sql"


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
        host=host, port=port, user=user, password=password,
        database=database, charset="utf8mb4", autocommit=False,
    )
    try:
        with conn.cursor() as cur:
            for stmt in split_sql(sql_text):
                cur.execute(stmt)
            conn.commit()
            cur.execute(
                "SELECT role_id, role_name, role_key FROM sys_role "
                "WHERE role_id IN (2004,2005) ORDER BY role_id"
            )
            print("roles:", cur.fetchall())
            cur.execute(
                "SELECT user_id, user_name, dept_id FROM sys_user "
                "WHERE user_id IN (2004,2005) ORDER BY user_id"
            )
            print("users:", cur.fetchall())
            cur.execute(
                "SELECT user_id, dept_id, is_primary, is_leader FROM sys_user_dept "
                "WHERE dept_id = 2077582398139064322 ORDER BY user_id"
            )
            print("user_dept:", cur.fetchall())
            cur.execute(
                "SELECT dept_id, dept_name, leader FROM sys_dept "
                "WHERE dept_id = 2077582398139064322"
            )
            print("dept:", cur.fetchall())
            cur.execute(
                "SELECT role_id, COUNT(*) cnt FROM sys_role_menu "
                "WHERE role_id IN (2004,2005) GROUP BY role_id ORDER BY role_id"
            )
            print("role_menu counts:", cur.fetchall())
    finally:
        conn.close()


def main() -> int:
    sql_text = SQL_FILE.read_text(encoding="utf-8")
    OUT_COPY.write_text(sql_text, encoding="utf-8")
    print(f"copied {OUT_COPY}")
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
    raise SystemExit(main())
