# 权限实测在研案例 RP2026CASE01

- **项目 ID**：`510001`
- **项目编号**：`RP2026CASE01`
- **状态**：`IN_PROGRESS` / `apply_status=2`
- **负责人 / 申报人**：`rpm_specialist`（user_id=2001）
- **承担部门**：技术创新中心（dept_id=103）

## 附件清单（已上传本机 MinIO）

| 材料 | 类型 | OSS |
|------|------|-----|
| 科研项目申报表.docx | APPLY_REPORT | 510001001 |
| 任务书.docx | TASK_BOOK | 510001002 |
| 实施方案.docx | IMPLEMENTATION_PLAN | 510001003 |
| 开题报告.docx | OPENING_REPORT | 510001004 |
| 经费预算表.xlsx | FUNDING_ATTACH + 预算明细 | 510001005 |
| 月度阶段进展-2026-06.docx | EXEC_RECORD + 月度填报 | 510001006 |
| 论文 PDF | 成果 PAPER | 510001007 |

对象前缀：`rpm/2026/03/510001_li-resource-keytech/`

## 重建

```powershell
python docs/superpowers/scripts/gen_rpm_case_510001_files.py
python docs/superpowers/scripts/seed_rpm_case_510001.py
# 若脚本末尾打印失败，可单独执行：
cmd /c "mysql -uroot -p123456 --default-character-set=utf8mb4 < docs\superpowers\sql\seed_rpm_case_510001.sql"
```
