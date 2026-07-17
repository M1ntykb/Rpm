# -*- coding: utf-8 -*-
"""Apply closure_request slave DDL + CLOSING dict on local/remote."""
from __future__ import annotations

import pathlib
import sys

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

HERE = pathlib.Path(__file__).resolve().parent
REPO = HERE.parents[3]
ENV_FILE = REPO / "backend" / "docker" / "rpm-stack" / ".env"
SLAVE_SQL = REPO / "backend" / "script" / "sql" / "rpm_project_closure_request_slave.sql"
DICT_SQL = REPO / "backend" / "script" / "sql" / "rpm_dict_closing_project_status.sql"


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
        print("OK")
    finally:
        conn.close()


def main() -> int:
    env = parse_env(ENV_FILE)
    slave_sql = SLAVE_SQL.read_text(encoding="utf-8")
    dict_sql = DICT_SQL.read_text(encoding="utf-8")

    # local
    apply("localhost", 3306, "root", "123456", "rpm_research_project", "LOCAL_SLAVE", slave_sql)
    apply("localhost", 3306, "root", "123456", "ry_vue_5.x", "LOCAL_MASTER_DICT", dict_sql)

    # remote
    apply(
        env.get("RPM_MYSQL_HOST", "172.16.17.102"),
        int(env.get("RPM_MYSQL_PORT", "3306")),
        env.get("RPM_MYSQL_USER", "root"),
        env.get("RPM_MYSQL_PASSWORD", ""),
        env.get("RPM_MYSQL_SLAVE_DB", "rpm_research_project"),
        "REMOTE_SLAVE",
        slave_sql,
    )
    apply(
        env.get("RPM_MYSQL_HOST", "172.16.17.102"),
        int(env.get("RPM_MYSQL_PORT", "3306")),
        env.get("RPM_MYSQL_USER", "root"),
        env.get("RPM_MYSQL_PASSWORD", ""),
        env.get("RPM_MYSQL_MASTER_DB", "base_hk_project_v2"),
        "REMOTE_MASTER_DICT",
        dict_sql,
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
