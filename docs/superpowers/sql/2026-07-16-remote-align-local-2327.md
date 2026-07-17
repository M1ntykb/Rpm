# 远程对齐本机（2026-07-16 23:27）

## 操作摘要

以本机为源同步远程：

- 主库：`ry_vue_5.x` → `base_hk_project_v2@172.16.17.102`
- 从库：`rpm_research_project`（双端同名）

备份：

- `docs/superpowers/sql/_db_backups/remote_master_before_align_20260716_2327_diff_tables.sql`
- `docs/superpowers/sql/_db_backups/remote_slave_before_align_20260716_2327_diff_tables.sql`

脚本：`docs/superpowers/sql/_align_local_to_remote_full.py`

## 主要变更

| 项 | 说明 |
|----|------|
| 主库菜单/权限 | 补齐发票/合同菜单 1960–1975 及角色绑定；`sys_menu` 256、`sys_role_menu` 481 |
| 从库新表 | 创建 `rpm_invoice_record` / `rpm_project_contract`（及预算执行发票列） |
| 从库业务表 | 以本机覆盖差异表（预算/成员/文件/变更等） |
| OSS 元数据 | `sys_oss` 41 行一致；远程 endpoint 改为 `host.docker.internal:9994`（与已同步对象一致） |
| MinIO 对象 | 本机缺失占位 1 个；其余 40 个已镜像到远程 `:9994` |

## 复验

`compare_local_remote_dbs.py` + `_tmp_compare_deep.py`：主从关键计数 DIFF=0，`rpm_project` md5 一致。

## 注意

1. 远程后端需重启或刷新 OSS 配置缓存后新 endpoint 才生效。
2. 覆盖从库时删除了远程多出的预算等行（符合「本机为准」）。
3. `application-prod-remote-override.yml` 已改为环境变量占位，部署时需注入 `RPM_DB_PASSWORD` / `RPM_REDIS_PASSWORD`。
