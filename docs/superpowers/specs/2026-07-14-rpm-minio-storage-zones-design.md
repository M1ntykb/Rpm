# RPM / 租户用户 / 历史归档 MinIO 存储分区设计

- 日期：2026-07-14
- 状态：已实现（分支 feat/rpm-minio-storage）
- 前置：[`2026-07-14-rpm-minio-storage-design.md`](./2026-07-14-rpm-minio-storage-design.md)（在研 `rpm/` 分区已在分支 `feat/rpm-minio-storage` 落地）
- 范围：新增 `rpm-archive`、`users` 两个存储分区；扩展统一分区路由；不含历史迁移（迁移见另文）；加密见 [`2026-07-14-rpm-minio-sse-encryption-design.md`](./2026-07-14-rpm-minio-sse-encryption-design.md)

## 1. 背景

在研项目附件已规范为：

```text
{prefix}/rpm/{yyyy}/{MM}/{projectId}_{safeProjectName}/{categoryFolder}/{storageFileName}
```

仍缺：

1. **租户用户数据区**（头像等），当前走通用 `yyyy/MM/dd/uuid`，无租户/用户隔离。
2. **历史项目归档区**，当前与在研共用 `rpm/`，无法在 MinIO 中一眼区分归档与在研。

## 2. 目标

1. 统一「存储分区」模型：`rpm` / `rpm-archive` / `users`。
2. 历史归档独立根目录 `rpm-archive/`，年月优先归档确认时间，路径固化。
3. 用户附件按 `users/{tenantId}/{yyyy}/{MM}/{userId}/…`，年月在用户首次上传时固化。
4. 保留原文件名 + 同名序号；下载仍用 `original_name`。
5. 本期只规范**新上传**；不做迁移与加密。

## 3. 路径规范

```text
# 在研（已有）
{prefix}/rpm/{ym}/{projectId}_{safeProjectName}/{categoryFolder}/{storageFileName}

# 历史归档（新）
{prefix}/rpm-archive/{ym}/{projectId}_{safeProjectName}/{categoryFolder}/{storageFileName}

# 租户用户（新）
{prefix}/users/{tenantId}/{ym}/{userId}/{userCategoryFolder}/{storageFileName}
```

示例：

```text
rpm-archive/2025/11/1987…_某历史课题/申报表/立项材料.pdf
users/000000/2026/07/1/头像/avatar.png
users/000000/2026/07/1/头像/avatar(1).png
```

## 4. 分区枚举 `OssStorageZone`

| 枚举 | 根路径段 | 主体 |
|------|----------|------|
| `RPM` | `rpm` | 在研 / 草稿项目 |
| `RPM_ARCHIVE` | `rpm-archive` | 历史归档项目 |
| `USERS` | `users` | 租户下用户 |

## 5. 年月与固化

### 5.1 在研 `RPM`（已有）

- 优先级：`formalApplyTime` → `applyFillDate` → `createTime`
- 字段：`rpm_project.oss_storage_ym` / `oss_storage_dir`

### 5.2 历史归档 `RPM_ARCHIVE`

- 优先级：
  1. `archiveConfirmTime`（归档确认时间）
  2. 否则与在研相同混合兜底
- **独立固化字段**（避免与在研 `oss_storage_*` 冲突导致永远落在 `rpm/`）：

| 字段 | 含义 |
|------|------|
| `oss_archive_ym` | 如 `2025/11` |
| `oss_archive_dir` | 如 `{projectId}_{safeProjectName}` |

- 首次走 `zone=rpm-archive` 上传且字段为空时写入；之后只读。
- 确认归档前已传到 `rpm/` 的旧文件**不搬家**；确认后**新传**进入 `rpm-archive/`。

### 5.3 用户 `USERS`

- 年月：该用户**首次**业务附件上传时的当前年月，写入用户表扩展字段后固化。

| 字段（建议 `sys_user`） | 含义 |
|------------------------|------|
| `oss_storage_ym` | 如 `2026/07` |

- 主体目录：固定 `userId`（字符串），不依赖改名。
- `tenantId`：取登录上下文当前租户，**禁止**客户端伪造。

## 6. 类别文件夹

### 6.1 项目类（`RPM` / `RPM_ARCHIVE`）

沿用已有 `RpmOssCategory`：申报表、预算、成果、月度材料、中期报告、里程碑、结题、其他。

### 6.2 用户类 `UserOssCategory`

| 枚举 | 文件夹名 |
|------|----------|
| AVATAR | 头像 |
| ID_DOC | 证件 |
| OTHER | 其他 |

头像上传默认 `AVATAR`。

## 7. 架构与接口

### 7.1 选型

统一分区路由（方案 A）：扩展 PathBuilder / UploadService，按 `zone` 分支，避免三套重复实现。

### 7.2 项目上传（扩展现有）

```http
POST /rpm/oss/upload
file, projectId, category?, docTypeId?, zone?=rpm|rpm-archive
```

- 默认 `zone=rpm`（在研页不改行为）。
- 历史归档页传 `zone=rpm-archive`。
- 权限：保持现有 OR 权限（含 `projectArchive:*`）。

### 7.3 用户上传（新建/改造）

- **头像**：改造 `POST /system/user/profile/avatar`，内部按 `USERS` + `AVATAR` 生成 key 再落 `sys_oss`，并更新 `sys_user.avatar`。
- **可选通用用户附件**：`POST /system/user/oss/upload`（`category` 可选，默认 OTHER）——若本期只做头像，可列为二期。

### 7.4 主要改动单元

| 单元 | 职责 |
|------|------|
| `OssStorageZone` | 分区枚举 |
| `RpmOssPathBuilder`（扩展）或 `OssPathBuilder` | 按 zone 拼根段；归档/用户年月解析 |
| `UserOssCategory` | 用户子目录 |
| `RpmOssUploadService` | 支持 `zone`；归档固化 `oss_archive_*` |
| `SysProfileController` / 用户 OSS 服务 | 头像走 `users` 分区 |
| `sys_user.oss_storage_ym` SQL | 用户年月固化 |
| `rpm_project.oss_archive_ym/dir` SQL | 归档路径固化 |
| 前端 `historicalArchive` | `data.zone = 'rpm-archive'` |

### 7.5 明确不做

- 历史文件批量迁移进新分区
- 加密
- 申报计划无 `projectId` 场景（继续系统通用路径）
- 因改名/改日期/确认归档而自动搬家已有对象

## 8. 错误处理

| 情况 | 行为 |
|------|------|
| `zone` 非法 | 400 |
| 归档上传缺 projectId / 项目不存在 | 400 / 业务错误码 |
| 用户上传无登录上下文 | 401/403 |
| 客户端传入的 tenantId 与当前租户不一致 | 忽略客户端值，强制用上下文 |
| 同名冲突 | `(1)(2)…`，与现有一致 |

## 9. 验证计划

1. 历史归档上传 → `file_name` 以 `rpm-archive/` 开头；`oss_archive_ym/dir` 已写。
2. 头像上传 → `users/{tenantId}/{ym}/{userId}/头像/…`；二次上传同一 `ym`。
3. 在研上传仍为 `rpm/`，不受影响。
4. 未改入口（如申报计划）仍为 UUID 路径。

## 10. 后续工作

1. 历史对象迁移工具（按项目/用户批量搬迁）。
2. 用户证件等非头像附件入口。
3. 加密存储 → 已另开 [`2026-07-14-rpm-minio-sse-encryption-design.md`](./2026-07-14-rpm-minio-sse-encryption-design.md)（SSE-S3）。

## 11. 决策记录

| 决策点 | 结论 |
|--------|------|
| 归档与在研隔离 | 独立根目录 `rpm-archive/` |
| 用户目录 | `users/{tenantId}/{yyyy}/{MM}/{userId}/…` |
| 归档年月 | `archiveConfirmTime` → 在研混合兜底；独立固化字段 |
| 用户年月 | 首次上传固化 |
| 实现方式 | 统一分区路由（扩展现有上传） |
| 迁移 | 本期不做 |

## 12. 与前序设计关系

- 不替换 [`2026-07-14-rpm-minio-storage-design.md`](./2026-07-14-rpm-minio-storage-design.md)，本文件为其**分区扩展**。
- 实现建议在同一功能分支 `feat/rpm-minio-storage` 上继续迭代，或新开 `feat/rpm-minio-storage-zones`。

## 13. 落地说明

- **SQL 脚本**：[`docs/superpowers/sql/update_rpm_oss_storage_zones.sql`](../sql/update_rpm_oss_storage_zones.sql)（`rpm_project` 增加 `oss_archive_ym` / `oss_archive_dir`；`sys_user` 增加 `oss_storage_ym`）。
- **分区参数**：项目上传 `POST /rpm/oss/upload` 支持 `zone=rpm|rpm-archive`（默认 `rpm`）；历史归档页传 `rpm-archive`。
- **头像路径**：`users/{tenantId}/{yyyy}/{MM}/{userId}/头像/{storageFileName}`，经 `POST /system/user/profile/avatar` 落库。
- **已知限制**：通用用户附件 API（`POST /system/user/oss/upload`）尚未实现，仅头像走 `users` 分区。
- **加密**：SSE 见 [`2026-07-14-rpm-minio-sse-encryption-design.md`](./2026-07-14-rpm-minio-sse-encryption-design.md)。
