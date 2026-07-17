# 远程库对齐本机回滚说明（2026-07-16）

## 背景

按「本机为准 → 同步到远程」完成对齐：

- 本机 master：`ry_vue_5.x` @127.0.0.1（源）
- 远程 master：`base_hk_project_v2` @172.16.17.102（目标）
- 本机/远程 slave：`rpm_research_project`

对齐时间：2026-07-16 19:11（备份时间戳 `20260716_1911`）

## 备份路径（回滚用）

目录：`docs/superpowers/sql/_db_backups/`

| 文件 | 说明 |
|------|------|
| `remote_base_hk_project_v2_before_align_20260716_1911_full.sql` | 远程主库整库备份（约 4.6MB） |
| `remote_base_hk_project_v2_before_align_20260716_1911_diff_tables.sql` | 远程主库 DIFF 相关 sys_* 表备份 |
| `remote_rpm_project_before_align_20260716_1911.sql` | 远程 slave `rpm_project` 备份 |

辅助脚本（非必须）：`docs/superpowers/sql/_align_local_to_remote.py`

## 已同步表与行数

### 主库 `base_hk_project_v2`

| 表 | 远程同步前 | 本机/同步后 |
|----|-----------|------------|
| sys_user | 15 | 7 |
| sys_dept | 20 | 42 |
| sys_user_role | 13 | 5 |
| sys_user_dept | 13 | 6 |
| sys_user_post | 1 | 1 |
| sys_role | 6 | 6 |
| sys_role_menu | 331 | 331 |
| sys_role_dept | 0 | 0 |
| sys_menu | 243 | 241 |
| sys_oss | 38 | 40 |
| sys_oss_config | 5 | 5 |
| sys_post | 4 | 4 |

未整库清空；未改动无关业务表。`flow_*` 计数本就一致，未覆盖。

### Slave `rpm_research_project.rpm_project`

复验时两边均为 19 行，但有 9 行内容 DIFF（主要是 `project_no` / `update_time`），已以本机为准全表覆盖。

| 表 | 同步前远程 | 同步后（本机一致） |
|----|-----------|-------------------|
| rpm_project | 19 | 19（full_md5 一致） |

## 复验结果

已执行 `.tmp-docker-jar/compare_local_remote_dbs.py`：

- 主库关键 `sys_*` + `flow_definition` 计数均为 `[OK]`
- 角色 `data_scope`（2001/2002/2003）一致
- `sys_user` 样本一致（含本机独有 `wodex1nhaoleng`）
- slave `rpm_project`：`project_id` 集合一致，关键字段 mismatches = 0

## 对远程原有测试账号的影响

以下远程独有账号已随 `sys_user` / 关联表覆盖被删除（符合「远程对齐本机」）：

- `rpm_specialist_t` / `rpm_manager_t` / `rpm_admin_t`（含 `990001–990003` 与 `2000101–2000103`）
- `rpm_specialist_u1` / `rpm_manager_u1` / `rpm_admin_u1`（`2000111–2000113`）

本机独有账号现已出现在远程：

- `wodex1nhaoleng`（user_id=`2077312974760923138`）

远程现有用户：`admin`, `test`, `test1`, `rpm_specialist`, `rpm_manager`, `rpm_admin`, `wodex1nhaoleng`。

### OSS 风险说明

已按要求同步 `sys_oss` / `sys_oss_config` 元数据。若对象仅存在于远程 MinIO、本机无对应文件，远程头像/附件可能出现 404；需另行做 MinIO 对象对齐或改回远程 oss 元数据备份。

## 回滚方法

密码见 `backend/docker/rpm-stack/.env` 的 `RPM_MYSQL_PASSWORD`（勿改写该文件）。在可访问 `172.16.17.102` 的机器上执行。

### 方案 A：仅回滚本次对齐的主库系统表（推荐先试）

```powershell
$pwd = "<RPM_MYSQL_PASSWORD>"
$dump = "f:\Code\RuoYi-Vue-Plus-5.X\docs\superpowers\sql\_db_backups\remote_base_hk_project_v2_before_align_20260716_1911_diff_tables.sql"
& "F:\Code\mysql\bin\mysql.exe" -h 172.16.17.102 -u root "-p$pwd" base_hk_project_v2 -e "SET FOREIGN_KEY_CHECKS=0;"
Get-Content $dump -Raw -Encoding UTF8 | & "F:\Code\mysql\bin\mysql.exe" -h 172.16.17.102 -u root "-p$pwd" base_hk_project_v2
& "F:\Code\mysql\bin\mysql.exe" -h 172.16.17.102 -u root "-p$pwd" base_hk_project_v2 -e "SET FOREIGN_KEY_CHECKS=1;"
```

### 方案 B：整库恢复远程主库

```powershell
$pwd = "<RPM_MYSQL_PASSWORD>"
$full = "f:\Code\RuoYi-Vue-Plus-5.X\docs\superpowers\sql\_db_backups\remote_base_hk_project_v2_before_align_20260716_1911_full.sql"
Get-Content $full -Raw -Encoding UTF8 | & "F:\Code\mysql\bin\mysql.exe" -h 172.16.17.102 -u root "-p$pwd" base_hk_project_v2
```

### 方案 C：回滚 slave `rpm_project`

```powershell
$pwd = "<RPM_MYSQL_PASSWORD>"
$slave = "f:\Code\RuoYi-Vue-Plus-5.X\docs\superpowers\sql\_db_backups\remote_rpm_project_before_align_20260716_1911.sql"
& "F:\Code\mysql\bin\mysql.exe" -h 172.16.17.102 -u root "-p$pwd" rpm_research_project -e "SET FOREIGN_KEY_CHECKS=0; DELETE FROM rpm_project;"
Get-Content $slave -Raw -Encoding UTF8 | & "F:\Code\mysql\bin\mysql.exe" -h 172.16.17.102 -u root "-p$pwd" rpm_research_project
& "F:\Code\mysql\bin\mysql.exe" -h 172.16.17.102 -u root "-p$pwd" rpm_research_project -e "SET FOREIGN_KEY_CHECKS=1;"
```

回滚后建议再跑：

```powershell
python "f:\Code\RuoYi-Vue-Plus-5.X\.tmp-docker-jar\compare_local_remote_dbs.py"
```

（预期会再次出现 DIFF，说明已回到对齐前状态。）

## 未做事项

- 未 commit / push
- 未修改 `backend/docker/rpm-stack/.env`
- 未同步 MinIO 对象文件
