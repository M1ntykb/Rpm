# -*- coding: utf-8 -*-
"""Generate + apply RPM warm-flow v2 topology (two-level: dept leader + rpm_admin)."""
from __future__ import annotations

import argparse
import pathlib
import sys
from datetime import datetime

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

ROOT = pathlib.Path(__file__).resolve().parents[3]
ENV_FILE = ROOT / "RuoYi-Vue-Plus-5.X" / "docker" / "rpm-stack" / ".env"
OUT_SQL = pathlib.Path(__file__).resolve().parent / "rpm_warm_flow_v2_topology_seed.sql"
SCRIPT_SQL = ROOT / "RuoYi-Vue-Plus-5.X" / "script" / "sql" / "rpm_warm_flow_v2_topology_seed.sql"

FORM_PATH = "/workflow/rpmFlow/handle/index"
LEADER_SPEL = "#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}"
ADMIN_PERM = "role:2003"

# flow_code -> (v2_def_id, flow_name, v1_def_id)
FLOWS = [
    ("rpm_project_approval", 2042010000000000001, "科研项目立项审批", 2041010000000000001),
    ("rpm_project_status_request", 2042020000000000001, "科研项目状态变更申请", 2041020000000000001),
    ("rpm_project_change", 2042030000000000001, "科研项目字段变更申请", 2041030000000000001),
    ("rpm_project_acceptance", 2042040000000000001, "科研项目验收评审申请", 2041040000000000001),
    ("rpm_collection_submit", 2042050000000000001, "科研项目归集报批", 2041050000000000001),
    ("rpm_project_terminate", 2042060000000000001, "科研项目终止申请", 2041060000000000001),
]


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


def nid(def_id: int, offset: int) -> int:
    return def_id - 1 + offset  # ...0001 -> ...0010 when offset=10


def gen_sql() -> str:
    lines: list[str] = []
    lines.append("-- =============================================================================")
    lines.append("-- RPM 科研六条 Warm-Flow v2 拓扑种子（升版发布，不破坏 v1 在途实例）")
    lines.append("-- 目标拓扑：")
    lines.append("--   start → submit → skip_leader_gw(SERIAL)")
    lines.append("--     ├─ skipDeptLeader=0 → dept_leader → admin_approve → end")
    lines.append("--     └─ skipDeptLeader=1 → admin_approve → end")
    lines.append("--   REJECT: dept_leader/admin_approve → submit")
    lines.append("-- 办理人：")
    lines.append(f"--   dept_leader = {LEADER_SPEL}")
    lines.append(f"--   admin_approve = {ADMIN_PERM}")
    lines.append("-- 变量约定（发起时写入）：undertakingDeptId, skipDeptLeader('0'|'1')")
    lines.append("-- 分管领导：库中无院领导角色，本版不做第三级（终止也两级）")
    lines.append("-- 幂等：v2 definition 已存在则跳过插入；执行末尾统一：旧版取消发布、v2 发布")
    lines.append(f"-- 生成时间：{datetime.now().isoformat(timespec='seconds')}")
    lines.append("-- =============================================================================")
    lines.append("")

    for flow_code, def_id, flow_name, v1_id in FLOWS:
        lines.append(f"-- ----- {flow_code} v2 (old v1 id={v1_id}) -----")
        lines.append(
            f"""INSERT INTO flow_definition (
    id, flow_code, flow_name, model_value, category, `version`, is_publish, form_custom, form_path,
    activity_status, listener_type, listener_path, ext, create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT
    {def_id}, '{flow_code}', '{flow_name}', 'CLASSICS', NULL, '2', 0, 'N', NULL,
    1, NULL, NULL, '{{"autoPass":false}}', NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM flow_definition WHERE id = {def_id});
"""
        )

        nodes = [
            (10, 0, "start", "开始", "NULL", "NULL", "200,200|200,200"),
            (11, 1, "submit", "申请人提交", "''", f"'{FORM_PATH}'", "380,200|380,200"),
            (12, 3, "skip_leader_gw", "是否跳过组织负责人", "NULL", "NULL", "520,200|520,200"),
            (13, 1, "dept_leader", "承担组织负责人审批", f"'{LEADER_SPEL}'", f"'{FORM_PATH}'", "700,120|700,120"),
            (14, 1, "admin_approve", "科研管理员审批", f"'{ADMIN_PERM}'", f"'{FORM_PATH}'", "900,200|900,200"),
            (15, 2, "end", "结束", "NULL", "NULL", "1100,200|1100,200"),
        ]
        for off, ntype, code, name, perm, form, coord in nodes:
            node_id = nid(def_id, off)
            perm_sql = "NULL" if perm == "NULL" else perm
            form_sql = "NULL" if form == "NULL" else form
            lines.append(
                f"""INSERT INTO flow_node (
    id, node_type, definition_id, node_code, node_name, permission_flag, node_ratio, coordinate,
    any_node_skip, listener_type, listener_path, form_custom, form_path, `version`,
    create_time, create_by, update_time, update_by, ext, del_flag, tenant_id
)
SELECT {node_id}, {ntype}, {def_id}, '{code}', '{name}', {perm_sql}, '0', '{coord}',
       NULL, NULL, NULL, 'N', {form_sql}, '2', NOW(), '1', NOW(), '1', '[]', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = {def_id} AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_node WHERE id = {node_id});
"""
            )

        skips = [
            (20, "start", 0, "submit", 1, "PASS", None, "220,200;320,200"),
            (21, "submit", 1, "skip_leader_gw", 3, "PASS", None, "420,200;480,200"),
            (22, "skip_leader_gw", 3, "dept_leader", 1, "PASS", "eq@@skipDeptLeader|0", "540,180;640,120"),
            (23, "skip_leader_gw", 3, "admin_approve", 1, "PASS", "eq@@skipDeptLeader|1", "540,220;840,200"),
            (24, "dept_leader", 1, "admin_approve", 1, "PASS", None, "760,120;860,180"),
            (25, "admin_approve", 1, "end", 2, "PASS", None, "960,200;1060,200"),
            (26, "dept_leader", 1, "submit", 1, "REJECT", None, "700,80;380,80"),
            (27, "admin_approve", 1, "submit", 1, "REJECT", None, "900,240;380,240"),
        ]
        for off, now_c, now_t, next_c, next_t, stype, cond, coord in skips:
            skip_id = nid(def_id, off)
            cond_sql = "NULL" if cond is None else f"'{cond}'"
            lines.append(
                f"""INSERT INTO flow_skip (
    id, definition_id, now_node_code, now_node_type, next_node_code, next_node_type,
    skip_name, skip_type, skip_condition, coordinate,
    create_time, create_by, update_time, update_by, del_flag, tenant_id
)
SELECT {skip_id}, {def_id}, '{now_c}', {now_t}, '{next_c}', {next_t},
       NULL, '{stype}', {cond_sql}, '{coord}',
       NOW(), '1', NOW(), '1', '0', '000000'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM flow_definition WHERE id = {def_id} AND del_flag = '0')
  AND NOT EXISTS (SELECT 1 FROM flow_skip WHERE id = {skip_id});
"""
            )

    lines.append("-- ----- publish switch: unpublish other versions, publish v2 -----")
    for flow_code, def_id, _name, _v1 in FLOWS:
        lines.append(
            f"""UPDATE flow_definition
SET is_publish = 0, update_time = NOW()
WHERE flow_code = '{flow_code}'
  AND tenant_id = '000000'
  AND IFNULL(del_flag, '0') = '0'
  AND id <> {def_id}
  AND is_publish = 1;
"""
        )
        lines.append(
            f"""UPDATE flow_definition
SET is_publish = 1, activity_status = 1, del_flag = '0', update_time = NOW()
WHERE id = {def_id};
"""
        )

    lines.append(
        """
-- 验证：
-- SELECT flow_code, id, version, is_publish, del_flag, flow_name
-- FROM flow_definition WHERE flow_code LIKE 'rpm_%' ORDER BY flow_code, version;
"""
    )
    return "\n".join(lines)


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
            # backup snapshot counts
            cur.execute(
                """
                SELECT flow_code, id, version, is_publish,
                       (SELECT COUNT(*) FROM flow_instance i WHERE i.definition_id=d.id) inst
                FROM flow_definition d
                WHERE flow_code LIKE 'rpm_%' AND IFNULL(del_flag,'0')='0'
                ORDER BY flow_code, version
                """
            )
            print("before:")
            for r in cur.fetchall():
                print(" ", r)
            for stmt in split_sql(sql_text):
                cur.execute(stmt)
            conn.commit()
            cur.execute(
                """
                SELECT flow_code, id, version, is_publish, del_flag, flow_name
                FROM flow_definition
                WHERE flow_code LIKE 'rpm_%' AND IFNULL(del_flag,'0')='0'
                ORDER BY flow_code, CAST(version AS UNSIGNED), id
                """
            )
            print("after:")
            for r in cur.fetchall():
                print(" ", r)
            cur.execute(
                """
                SELECT d.flow_code, n.node_code, n.node_type, n.permission_flag, n.form_path
                FROM flow_definition d
                JOIN flow_node n ON n.definition_id=d.id
                WHERE d.is_publish=1 AND d.flow_code LIKE 'rpm_%' AND IFNULL(d.del_flag,'0')='0'
                ORDER BY d.flow_code, n.id
                """
            )
            print("published nodes:")
            for r in cur.fetchall():
                print(" ", r)
            cur.execute(
                """
                SELECT d.flow_code, s.now_node_code, s.next_node_code, s.skip_type, s.skip_condition
                FROM flow_definition d
                JOIN flow_skip s ON s.definition_id=d.id
                WHERE d.is_publish=1 AND d.flow_code LIKE 'rpm_%' AND IFNULL(d.del_flag,'0')='0'
                ORDER BY d.flow_code, s.id
                """
            )
            print("published skips:")
            for r in cur.fetchall():
                print(" ", r)
    finally:
        conn.close()


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--apply", action="store_true")
    ap.add_argument("--write-only", action="store_true")
    args = ap.parse_args()

    sql_text = gen_sql()
    OUT_SQL.write_text(sql_text, encoding="utf-8")
    SCRIPT_SQL.parent.mkdir(parents=True, exist_ok=True)
    SCRIPT_SQL.write_text(sql_text, encoding="utf-8")
    print(f"wrote {OUT_SQL}")
    print(f"wrote {SCRIPT_SQL}")
    if args.write_only or not args.apply:
        if not args.apply:
            print("hint: pass --apply to execute on local+remote")
        return 0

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
