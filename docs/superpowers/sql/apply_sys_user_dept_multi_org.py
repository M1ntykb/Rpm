# -*- coding: utf-8 -*-
"""Apply sys_user_dept_multi_org.sql and run parity checks."""
from __future__ import annotations

import argparse
import pathlib
import sys

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

ROOT = pathlib.Path(__file__).resolve().parents[3]
SQL_FILE = ROOT / "docs" / "superpowers" / "sql" / "sys_user_dept_multi_org.sql"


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


def run(host: str, port: int, user: str, password: str, database: str, label: str) -> None:
    print(f"=== {label} {host}:{port}/{database} ===")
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
            for stmt in split_sql(SQL_FILE.read_text(encoding="utf-8")):
                cur.execute(stmt)
            conn.commit()

            checks = [
                (
                    "user_dept_total",
                    "SELECT COUNT(*) FROM sys_user_dept",
                ),
                (
                    "user_with_dept",
                    "SELECT COUNT(*) FROM sys_user WHERE dept_id IS NOT NULL AND IFNULL(del_flag,'0')='0'",
                ),
                (
                    "missing_primary_row",
                    """
                    SELECT COUNT(*) FROM sys_user u
                    WHERE u.dept_id IS NOT NULL AND IFNULL(u.del_flag,'0')='0'
                      AND NOT EXISTS (
                        SELECT 1 FROM sys_user_dept ud
                        WHERE ud.user_id=u.user_id AND ud.is_primary='Y'
                      )
                    """,
                ),
                (
                    "primary_dept_mismatch",
                    """
                    SELECT COUNT(*) FROM sys_user u
                    INNER JOIN sys_user_dept ud ON ud.user_id=u.user_id AND ud.is_primary='Y'
                    WHERE u.dept_id IS NOT NULL AND IFNULL(u.del_flag,'0')='0'
                      AND ud.dept_id <> u.dept_id
                    """,
                ),
                (
                    "multi_primary",
                    """
                    SELECT COUNT(*) FROM (
                      SELECT user_id FROM sys_user_dept
                      WHERE is_primary='Y'
                      GROUP BY user_id HAVING COUNT(*)>1
                    ) t
                    """,
                ),
            ]
            for name, sql in checks:
                cur.execute(sql)
                print(f"{name}={cur.fetchone()[0]}")
            cur.execute("SHOW CREATE TABLE sys_user_dept")
            create_sql = cur.fetchone()[1]
            print("create_ok=", "sys_user_dept" in create_sql and "is_primary" in create_sql)
    finally:
        conn.close()
    print(f"=== {label} DONE ===")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", required=True)
    parser.add_argument("--port", type=int, default=3306)
    parser.add_argument("--user", default="root")
    parser.add_argument("--password", default="")
    parser.add_argument("--database", required=True)
    parser.add_argument("--label", default="db")
    args = parser.parse_args()
    run(args.host, args.port, args.user, args.password, args.database, args.label)


if __name__ == "__main__":
    main()
