# -*- coding: utf-8 -*-
"""Read-only dual-DB parity verify for sys_user_dept (local + remote)."""
from __future__ import annotations

import sys
from pathlib import Path

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

ROOT = Path(__file__).resolve().parents[3]
ENV_PATH = ROOT / "RuoYi-Vue-Plus-5.X" / "docker" / "rpm-stack" / ".env"


def load_env(path: Path) -> dict[str, str]:
    data: dict[str, str] = {}
    if not path.exists():
        return data
    for line in path.read_text(encoding="utf-8").splitlines():
        s = line.strip()
        if not s or s.startswith("#") or "=" not in s:
            continue
        key, value = s.split("=", 1)
        data[key.strip()] = value.strip().strip('"').strip("'")
    return data


CHECKS: list[tuple[str, str]] = [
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
    ("user_dept_total", "SELECT COUNT(*) FROM sys_user_dept"),
    (
        "user_with_dept",
        """
        SELECT COUNT(*) FROM sys_user
        WHERE dept_id IS NOT NULL AND IFNULL(del_flag,'0')='0'
        """,
    ),
    ("secondary_rows", "SELECT COUNT(*) FROM sys_user_dept WHERE is_primary='N'"),
    ("leader_rows", "SELECT COUNT(*) FROM sys_user_dept WHERE is_leader='Y'"),
]


def schema_snapshot(conn) -> tuple[list[tuple], list[tuple]]:
    with conn.cursor() as cur:
        cur.execute(
            """
            SELECT COLUMN_NAME, DATA_TYPE, IS_NULLABLE, COLUMN_KEY
            FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user_dept'
            ORDER BY ORDINAL_POSITION
            """
        )
        columns = cur.fetchall()
        cur.execute(
            """
            SELECT INDEX_NAME, NON_UNIQUE,
                   GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX)
            FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user_dept'
            GROUP BY INDEX_NAME, NON_UNIQUE
            ORDER BY INDEX_NAME
            """
        )
        indexes = cur.fetchall()
    return columns, indexes


def verify(label: str, cfg: dict) -> dict | None:
    print(f"=== VERIFY {label} {cfg['host']}:{cfg['port']}/{cfg['database']} ===")
    try:
        conn = pymysql.connect(charset="utf8mb4", connect_timeout=15, **cfg)
    except Exception as exc:  # noqa: BLE001
        print(f"CONNECT_FAIL: {type(exc).__name__}: {exc}")
        return None
    row: dict = {}
    try:
        with conn.cursor() as cur:
            for name, sql in CHECKS:
                cur.execute(sql)
                val = cur.fetchone()[0]
                row[name] = val
                print(f"{name}={val}")
            cur.execute("SHOW CREATE TABLE sys_user_dept")
            create_sql = cur.fetchone()[1]
            cols = [
                "user_id",
                "dept_id",
                "is_primary",
                "is_leader",
                "order_num",
                "tenant_id",
                "create_by",
                "create_time",
            ]
            missing_cols = [c for c in cols if c not in create_sql]
            row["create_has_all_cols"] = len(missing_cols) == 0
            row["create_has_pk"] = "PRIMARY KEY" in create_sql
            print("create_has_all_cols=", row["create_has_all_cols"])
            print("create_has_pk=", row["create_has_pk"])
            # SHOW CREATE may differ by MySQL version display; keep for humans
            print("--- CREATE TABLE (display may differ by MySQL version) ---")
            print(create_sql)
        columns, indexes = schema_snapshot(conn)
        row["sem_columns"] = columns
        row["sem_indexes"] = indexes
        print("sem_columns=", columns)
        print("sem_indexes=", indexes)
    finally:
        conn.close()
    print(f"=== {label} DONE ===")
    return row


def main() -> int:
    env = load_env(ENV_PATH)
    targets = [
        (
            "local",
            {
                "host": "127.0.0.1",
                "port": 3306,
                "user": "root",
                "password": "123456",
                "database": "ry_vue_5.x",
            },
        ),
        (
            "remote",
            {
                "host": env.get("RPM_MYSQL_HOST", "172.16.17.102"),
                "port": int(env.get("RPM_MYSQL_PORT", "3306")),
                "user": env.get("RPM_MYSQL_USER", "root"),
                "password": env.get("RPM_MYSQL_PASSWORD", ""),
                "database": env.get("RPM_MYSQL_MASTER_DB", "base_hk_project_v2"),
            },
        ),
    ]
    results: dict[str, dict | None] = {}
    for label, cfg in targets:
        results[label] = verify(label, cfg)

    print("=== STRUCTURE COMPARE ===")
    local = results.get("local")
    remote = results.get("remote")
    if local and remote:
        # Prefer information_schema semantic equality over SHOW CREATE text
        # (MySQL 5.7 vs 8.0 may print bigint(20)/COLLATE differently).
        same = (
            local["sem_columns"] == remote["sem_columns"]
            and local["sem_indexes"] == remote["sem_indexes"]
        )
        print("create_table_semantic_identical=", same)
        parity_ok = (
            local["missing_primary_row"] == 0
            and local["primary_dept_mismatch"] == 0
            and local["multi_primary"] == 0
            and remote["missing_primary_row"] == 0
            and remote["primary_dept_mismatch"] == 0
            and remote["multi_primary"] == 0
            and local["create_has_all_cols"]
            and remote["create_has_all_cols"]
        )
        print("PASS_parity_errors=", parity_ok)
        return 0 if parity_ok and same else 2
    print("compare_skipped_due_to_connect_fail")
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
