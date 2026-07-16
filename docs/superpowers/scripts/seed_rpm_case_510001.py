# -*- coding: utf-8 -*-
"""生成并入库在研案例 510001（附件上传 MinIO + 双库写入）。"""
from __future__ import annotations

import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
FIXTURE = Path(__file__).resolve().parents[1] / "fixtures" / "rpm-case-510001"
SQL_OUT = Path(__file__).resolve().parents[1] / "sql" / "seed_rpm_case_510001.sql"
PROJECT_ID = 510001
YM = "2026/03"
DIR = "510001_li-resource-keytech"
PREFIX = f"rpm/{YM}/{DIR}"

# ASCII object keys only (avoid Windows console garble on docker/mc)
FILES = [
    # local_name, object_key, original_name, suffix, doc_type_id, kind
    ("01-科研项目申报表.docx", f"{PREFIX}/apply/01-apply-form.docx", "01-科研项目申报表.docx", ".docx", 9100100000000000001, "file"),
    ("02-任务书.docx", f"{PREFIX}/apply/02-task-book.docx", "02-任务书.docx", ".docx", 9100100000000000010, "file"),
    ("03-实施方案.docx", f"{PREFIX}/apply/03-impl-plan.docx", "03-实施方案.docx", ".docx", 9100100000000000011, "file"),
    ("04-开题报告.docx", f"{PREFIX}/apply/04-opening-report.docx", "04-开题报告.docx", ".docx", 9100100000000000009, "file"),
    ("05-经费预算表.xlsx", f"{PREFIX}/budget/05-budget.xlsx", "05-经费预算表.xlsx", ".xlsx", 9100100000000000004, "file"),
    ("06-月度阶段进展-2026-06.docx", f"{PREFIX}/monthly/06-period-2026-06.docx", "06-月度阶段进展-2026-06.docx", ".docx", 9100100000000000002, "file"),
    ("07-论文-锂赋存状态研究进展.pdf", f"{PREFIX}/achievement/07-paper.pdf", "07-论文-锂赋存状态研究进展.pdf", ".pdf", None, "achievement"),
]

OSS_BASE = 510001001
FILE_BASE = 510001101


def run(cmd: list[str], check: bool = True) -> subprocess.CompletedProcess:
    print("+", " ".join(cmd[:6]), "...")
    return subprocess.run(cmd, check=check, capture_output=True, text=True, encoding="utf-8", errors="replace")


def upload_minio() -> None:
    env_path = ROOT / "RuoYi-Vue-Plus-5.X" / "docker" / "minio-sse" / ".env"
    user, pwd = "M1nt031019", "M1nt031019"
    if env_path.exists():
        for line in env_path.read_text(encoding="utf-8").splitlines():
            if line.startswith("MINIO_ROOT_USER="):
                user = line.split("=", 1)[1].strip()
            if line.startswith("MINIO_ROOT_PASSWORD="):
                pwd = line.split("=", 1)[1].strip()
    run(["docker", "exec", "rpm-minio-sse", "mc", "alias", "set", "local", "http://127.0.0.1:9000", user, pwd])
    # clean previous garbled prefix
    run(["docker", "exec", "rpm-minio-sse", "mc", "rm", "--recursive", "--force", f"local/cxzx-project-manage/{PREFIX}"], check=False)

    with tempfile.TemporaryDirectory() as td:
        tdp = Path(td)
        for local_name, key, *_ in FILES:
            src = FIXTURE / local_name
            if not src.exists():
                raise FileNotFoundError(src)
            flat = tdp / Path(key).name
            flat.write_bytes(src.read_bytes())
            remote_tmp = f"/tmp/case510001_{flat.name}"
            run(["docker", "cp", str(flat), f"rpm-minio-sse:{remote_tmp}"])
            dest = f"local/cxzx-project-manage/{key}"
            # ensure parent via mc cp (creates path)
            run(["docker", "exec", "rpm-minio-sse", "mc", "cp", remote_tmp, dest])
            print("uploaded", key)


def write_sql() -> Path:
    apply_oss = OSS_BASE
    oss_values = []
    for i, (_ln, key, original, suffix, _d, _k) in enumerate(FILES):
        oss_id = OSS_BASE + i
        url = f"http://127.0.0.1:9000/cxzx-project-manage/{key}"
        oss_values.append(
            f"({oss_id},'000000','{key}','{original}','{suffix}','{url}',103,NOW(),2001,NOW(),2001,'minio')"
        )

    file_values = []
    fi = 0
    for i, (_ln, _key, original, _suf, doc_type, kind) in enumerate(FILES):
        if kind == "file" and doc_type:
            fid = FILE_BASE + fi
            fi += 1
            oss_id = OSS_BASE + i
            file_values.append(
                f"({fid},'000000',{PROJECT_ID},{doc_type},{oss_id},'{original}','权限实测案例附件',103,2001,NOW(),'0')"
            )

    paper_oss = OSS_BASE + 6
    sql = f"""-- seed case 510001
SET NAMES utf8mb4;

USE `ry_vue_5.x`;
DELETE FROM sys_oss WHERE oss_id BETWEEN {OSS_BASE} AND {OSS_BASE + 20};
INSERT INTO sys_oss (oss_id, tenant_id, file_name, original_name, file_suffix, url, create_dept, create_time, create_by, update_time, update_by, service) VALUES
{',\n'.join(oss_values)};

USE rpm_research_project;
DELETE FROM rpm_project_file WHERE project_id={PROJECT_ID};
DELETE FROM rpm_project_budget_item WHERE budget_id=510001201;
DELETE FROM rpm_project_budget WHERE project_id={PROJECT_ID};
DELETE FROM rpm_achievement WHERE project_id={PROJECT_ID};
DELETE FROM rpm_project_period_record WHERE project_id={PROJECT_ID};
DELETE FROM rpm_project_member WHERE project_id={PROJECT_ID};
DELETE FROM rpm_project_apply WHERE project_id={PROJECT_ID};
DELETE FROM rpm_project WHERE project_id={PROJECT_ID};

INSERT INTO rpm_project (
  project_id, tenant_id, project_no, project_name, project_category, subject_attribute,
  apply_status, project_status, leader_user_id, undertaking_dept_id, reporting_unit,
  plan_start_date, plan_end_date, apply_fill_date, actual_start_date,
  research_summary, background_necessity, research_foundation, progress_plan,
  expected_target, technical_route, innovation_points, expected_benefits, keywords,
  total_budget_amount, applied_budget_amount,
  pre_apply_time, formal_apply_time, approve_pass_time,
  applicant_user_id, applicant_name, apply_attachment_oss_ids,
  oss_storage_ym, oss_storage_dir, entry_source, version, del_flag,
  create_dept, create_by, create_time, update_by, update_time
) VALUES (
  {PROJECT_ID}, '000000', 'RP2026CASE01',
  '华北有色锂资源赋存规律与高效利用关键技术研究', 'A', 'VERTICAL',
  '2', 'IN_PROGRESS', 2001, 103, '技术创新中心',
  '2026-01-01', '2026-12-31', '2026-01-15', '2026-02-01',
  '面向华北有色矿区锂资源高效利用，系统研究赋存状态并形成可工程化工艺路径。',
  '锂资源战略意义突出，本区赋存规律认识不足制约利用率与选冶匹配。',
  '团队具备矿物加工、地球化学分析与中试平台基础，已完成前期踏勘。',
  'Q1资料与方案；Q2采样分析；Q3工艺试验；Q4总结与成果凝练。',
  '形成赋存规律认识报告1份、关键工艺参数包1套、学术论文1篇。',
  '野外调查—样品测试—机理分析—工艺验证—成果集成。',
  '多尺度赋存表征与选冶衔接的一体化技术路线。',
  '支撑后续工程示范与成果转化，服务资源高效利用。',
  '锂资源,赋存规律,选冶,关键技术',
  400000.00, 400000.00,
  '2026-01-10 10:00:00', '2026-01-20 11:00:00', '2026-01-28 16:30:00',
  2001, '科研专员测试号', '{apply_oss}',
  '{YM}', '{DIR}', 'SYSTEM', 0, '0',
  103, 2001, '2026-01-08 09:00:00', 2001, NOW()
);

INSERT INTO rpm_project_apply (
  apply_id, tenant_id, project_id, plan_id, apply_batch_no, submit_count,
  latest_submit_time, latest_submit_stage, apply_channel, create_dept, create_by, create_time, del_flag
) VALUES (
  510001601, '000000', {PROJECT_ID}, 300001, 'CASE510001', 2,
  '2026-01-20 11:00:00', '2', 'SYSTEM', 103, 2001, '2026-01-08 09:00:00', '0'
);

INSERT INTO rpm_project_member (
  member_id, tenant_id, project_id, member_name, education, major, member_title,
  project_role, user_id, member_role, join_date, workload_ratio, sort_order,
  create_dept, create_by, create_time, del_flag
) VALUES
(510001501, '000000', {PROJECT_ID}, '科研专员测试号', '硕士', '矿物加工', '工程师', '项目负责人/申报人', 2001, 'DECL', '2026-01-01', 40.00, 1, 103, 2001, NOW(), '0'),
(510001502, '000000', {PROJECT_ID}, '部门负责人测试号', '硕士', '地质工程', '高级工程师', '技术指导', 2002, 'MEMBER', '2026-01-01', 20.00, 2, 103, 2001, NOW(), '0');

INSERT INTO rpm_project_budget (
  budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, version_no,
  budget_name, total_amount, budget_status, create_dept, create_by, create_time, del_flag
) VALUES (
  510001201, '000000', {PROJECT_ID}, 103, 2001, 1,
  '立项经费预算V1', 400000.00, '1', 103, 2001, NOW(), '0'
);

INSERT INTO rpm_project_budget_item (
  item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id,
  subject_code, subject_name, amount, ratio_percent, sort_order, create_dept, create_by, create_time, del_flag
) VALUES
(510001211, '000000', 510001201, 103, 2001, 'D01', '设备费', 80000, 20.00, 1, 103, 2001, NOW(), '0'),
(510001212, '000000', 510001201, 103, 2001, 'D02', '材料费', 60000, 15.00, 2, 103, 2001, NOW(), '0'),
(510001213, '000000', 510001201, 103, 2001, 'D03', '测试化验加工费', 100000, 25.00, 3, 103, 2001, NOW(), '0'),
(510001214, '000000', 510001201, 103, 2001, 'D06', '劳务费', 120000, 30.00, 4, 103, 2001, NOW(), '0'),
(510001215, '000000', 510001201, 103, 2001, 'D07', '其他支出', 40000, 10.00, 5, 103, 2001, NOW(), '0');

INSERT INTO rpm_project_file (file_id, tenant_id, project_id, doc_type_id, oss_id, file_name, remark, create_dept, create_by, create_time, del_flag) VALUES
{',\n'.join(file_values)};

INSERT INTO rpm_achievement (
  achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level,
  publish_org, publish_date, authors, main_oss_id, is_published,
  create_dept, create_by, create_time, del_flag, remark
) VALUES (
  510001301, '000000', {PROJECT_ID}, 'PAPER',
  '华北有色矿区锂赋存状态与分布特征研究进展', 'CASE-PAPER-510001', '中文核心',
  '矿产综合利用', '2026-06-20', '科研专员测试号;部门负责人测试号', {paper_oss}, '0',
  103, 2001, NOW(), '0', '权限实测案例论文附件'
);

INSERT INTO rpm_project_period_record (
  record_id, tenant_id, project_id, record_mode, biz_year_month, report_date,
  progress_summary, equipment_usage, personnel_note, remark,
  create_dept, create_by, create_time, del_flag
) VALUES (
  510001401, '000000', {PROJECT_ID}, 'MONTHLY', '2026-06', '2026-06-28',
  '完成重点矿段补充采样12组与测试8组；推进浮选条件试验准备。',
  'XRF、ICP 运行正常，机时合计46小时。',
  '负责人8人日，专员22人日。',
  '对应附件：月度阶段进展材料',
  103, 2001, NOW(), '0'
);

SELECT project_id, project_no, project_name, project_status, apply_status,
       HEX(LEFT(project_name,3)) AS name_hex
FROM rpm_project WHERE project_id={PROJECT_ID};
SELECT COUNT(*) AS files FROM rpm_project_file WHERE project_id={PROJECT_ID};
SELECT COUNT(*) AS budget_items FROM rpm_project_budget_item WHERE budget_id=510001201;
SELECT achievement_id, achv_title FROM rpm_achievement WHERE project_id={PROJECT_ID};
SELECT record_id, biz_year_month FROM rpm_project_period_record WHERE project_id={PROJECT_ID};
SELECT oss_id, original_name, file_name FROM `ry_vue_5.x`.sys_oss WHERE oss_id BETWEEN {OSS_BASE} AND {OSS_BASE+10};
"""
    SQL_OUT.parent.mkdir(parents=True, exist_ok=True)
    SQL_OUT.write_text(sql, encoding="utf-8")
    return SQL_OUT


def exec_sql(path: Path) -> None:
    # cmd redirection preserves file bytes better than PowerShell pipe
    cmd = f'mysql -uroot -p123456 --default-character-set=utf8mb4 < "{path}"'
    p = subprocess.run(["cmd", "/c", cmd], capture_output=True)
    out = p.stdout.decode("utf-8", errors="replace")
    err = p.stderr.decode("utf-8", errors="replace")
    if out:
        print(out)
    if p.returncode != 0:
        print(err[:2000])
        raise SystemExit(p.returncode)


def main() -> None:
    if not FIXTURE.exists():
        raise SystemExit(f"missing fixtures: {FIXTURE}")
    upload_minio()
    sql_path = write_sql()
    print("sql written", sql_path)
    exec_sql(sql_path)
    print("DONE case 510001")


if __name__ == "__main__":
    main()
