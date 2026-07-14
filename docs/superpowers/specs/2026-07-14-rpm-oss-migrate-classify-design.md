# 现有附件分类迁移与材料类型映射设计

- 日期：2026-07-14
- 状态：已实现（分支 feat/rpm-minio-storage）
- 前置：
  - [`2026-07-14-rpm-minio-storage-design.md`](./2026-07-14-rpm-minio-storage-design.md)
  - [`2026-07-14-rpm-minio-storage-zones-design.md`](./2026-07-14-rpm-minio-storage-zones-design.md)
- 范围：① 完善 `rpm_project_doc_type` → OSS 类别映射；② 将已有 RPM 业务附件 + 用户头像物理迁移到分区路径（copy 成功后删旧）；不含孤儿文件、不含加密

## 1. 背景

新上传已按分区路径落地，但历史对象仍多为 `yyyy/MM/dd/uuid`；材料类型与「申报表/预算/成果/…」的对应关系仅靠代码启发式，不便维护。

## 2. 目标

1. 在 `rpm_project_doc_type` 增加显式 `oss_category` 并灌数；解析时优先读表。
2. 迁移 **A2** 范围：能关联到项目的 RPM 附件 + `sys_user.avatar`。
3. 迁移策略 **B**：MinIO copy → 校验 → 更新 `sys_oss` → **删除旧 key**。
4. 支持 **dry-run**（默认 true）与幂等重跑。
5. 不做孤儿 `sys_oss`、不做加密、不做「确认归档后自动把旧 rpm 文件迁到 archive」。

## 3. 材料类型映射表

### 3.1 表结构

```sql
ALTER TABLE rpm_project_doc_type
  ADD COLUMN oss_category varchar(32) NULL COMMENT 'OSS大类 APPLY_FORM/BUDGET/...' AFTER biz_phase;
```

### 3.2 灌数（当前远端类型）

| type_code | oss_category |
|-----------|--------------|
| APPLY_REPORT, OPENING_REPORT, TASK_BOOK, IMPLEMENTATION_PLAN, RESOLUTION_MINUTES | APPLY_FORM |
| FUNDING_ATTACH | BUDGET |
| ACCEPT_REPORT, ACCEPT_MATERIAL_LIST, TECH_NOVELTY_SEARCH | CLOSURE |
| EXEC_RECORD | OTHER |
| OTHER | OTHER |

### 3.3 解析顺序

`RpmOssCategoryResolver.resolve`：

1. 显式 `category` 参数  
2. `docType.oss_category`（非空且合法枚举）  
3. 现有启发式（typeCode / 名称 / bizPhase）  
4. `OTHER`

## 4. 迁移扫描来源

| 来源 | zone 判定 | 类别 |
|------|-----------|------|
| `rpm_project_file` | 见 §5 | `docType.oss_category`（或 resolver） |
| `rpm_project.apply_attachment_oss_ids` | 见 §5 | APPLY_FORM |
| 里程碑 `attachment_oss_ids` | 见 §5 | MILESTONE |
| 成果 / 结题等可解析 ossId 字段 | 见 §5 | ACHIEVEMENT / CLOSURE |
| `sys_user.avatar` | `users` | AVATAR |

**跳过：** `file_name` 已以 `rpm/`、`rpm-archive/`、`users/` 开头（含配置 prefix 后的同结构）。

同一 `ossId` 被多处引用时只迁移一次（按 ossId 去重）。

## 5. Zone 判定（项目附件）

对所属项目：

- 若 `entrySource = HISTORICAL` **或** 已存在归档确认（`archiveConfirmTime` 非空）→ `RPM_ARCHIVE`，使用/固化 `oss_archive_ym` / `oss_archive_dir`
- 否则 → `RPM`，使用/固化 `oss_storage_ym` / `oss_storage_dir`

路径生成复用现有 PathBuilder（与新区上传一致）。

## 6. 单对象迁移流程

1. 计算目标 key；若已在目标分区 → **SKIP**  
2. MinIO **copy** 旧 key → 新 key（需 `OssClient` 增加 copy 能力）  
3. **head** 校验新对象存在；若可得 size 则与旧对象比对  
4. 更新 `sys_oss.file_name`、`url`；**不改** `original_name`  
5. **delete** 旧 key  
6. 记录日志：ossId、旧路径、新路径、zone、category、结果  

**失败：** 单条 ERROR，不删旧，继续下一条；整批返回成功/跳过/失败计数。

**幂等：** 可重复执行；已迁移多为 SKIP。

## 7. 入口与权限

- API 建议：`POST /rpm/oss/migrate?dryRun=true|false`  
  - 默认 `dryRun=true`（只报告、不改 MinIO/库）  
  - `dryRun=false` 时执行 copy→改库→删旧  
- 权限：仅超级管理员（或显式 `rpm:oss:migrate`）  
- 可选：输出报告到日志 / 返回 JSON 明细列表（条数过大时仅汇总 + 失败明细）

## 8. 主要实现单元

| 单元 | 职责 |
|------|------|
| SQL 迁移脚本 | `oss_category` + UPDATE 灌数 |
| `RpmProjectDocType` 实体 | 字段 |
| `RpmOssCategoryResolver` | 优先读表 |
| `OssClient.copy` | 对象拷贝 |
| `RpmOssMigrateService` | 扫描、迁移、日志 |
| Controller | dryRun 入口 |
| 头像迁移 | users 分区 + `oss_storage_ym` |

## 9. 验证计划

1. dry-run：条数与来源合理，库与 MinIO 无变化  
2. 正式执行：业务附件进入 `rpm/` 或 `rpm-archive/` 对应类别；头像进入 `users/…/头像/`；旧 key 删除  
3. 下载/预览正常，展示名为原名  
4. 新传材料库按 `oss_category` 入目录  
5. 再执行一次多为 SKIP  

## 10. 决策记录

| 决策点 | 结论 |
|--------|------|
| 范围 | RPM 业务附件 + 头像（A2） |
| 旧对象 | copy 成功后删除（B） |
| 映射 | 表字段 `oss_category` + 灌数 |
| EXEC_RECORD | OTHER |
| 入口 | dry-run 默认 true 的管理 API |
| 孤儿文件 | 不做 |

## 11. 与前序设计关系

本设计是分区设计的**存量治理**补充；新上传规则不变。已在分支 `feat/rpm-minio-storage` 实现。

## 12. 落地说明

- **API**：`POST /rpm/oss/migrate?dryRun=true|false`
- **权限**：仅超级管理员可调用
- **注意**：请勿自动执行 `dryRun=false`；正式迁移须由管理员在确认 dry-run 报告后手动触发
- **Docker 与 MinIO**：`sys_oss_config.endpoint=127.0.0.1:9000` 在容器内不可达。临时改为 `host.docker.internal:9000`（compose 已配 `extra_hosts`）后重启 admin，再执行正式迁移；迁移完成后建议改回 `127.0.0.1:9000`，以免影响同库其他本机进程
- **2026-07-14 正式迁移结果**（本机 MinIO）：SUCCESS 13 / SKIP 再跑为 13 / FAIL 3（孤儿 ossId `999991~999993`，`sys_oss` 无记录）
