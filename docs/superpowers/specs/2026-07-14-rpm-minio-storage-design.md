# RPM 项目附件 MinIO 存储路径设计

- 日期：2026-07-14
- 状态：已实现（分支 feat/rpm-minio-storage）
- 范围：RPM 业务附件上传路径规范化；不含历史迁移、不含加密
- 扩展：租户用户区 + 历史归档独立分区见 [`2026-07-14-rpm-minio-storage-zones-design.md`](./2026-07-14-rpm-minio-storage-zones-design.md)

## 1. 背景与问题

当前通用 OSS 上传（`OssClient.getPath`）对象键为：

```text
[{prefix}/]yyyy/MM/dd/{uuid}{suffix}
```

`sys_oss.original_name` 保留原名，但 MinIO 中无法按项目/类别浏览；上传日与申报业务月无关；草稿与正式项目无独立目录。

## 2. 目标

1. 按**项目申报时间（混合兜底）**归入 `yyyy/MM` 目录，且路径固化不搬家。
2. **每个项目（含草稿）**独立目录：`{projectId}_{安全化项目名}`。
3. 项目内按**固定业务大类**分文件夹：申报表、预算、成果、月度材料、中期报告、里程碑、结题、其他。
4. 对象键末段尽量使用**原文件名**；同名自动加 `(1)(2)…`。
5. 下载/展示继续使用 `original_name`（现有下载已用 Content-Disposition 原名）。
6. 本期覆盖 **RPM 全部业务附件**；系统通用上传（头像等）不变。
7. **历史文件不迁移**（另排任务）；**加密另议**。

## 3. 路径规范

```text
{prefix}/rpm/{yyyy}/{MM}/{projectId}_{safeProjectName}/{categoryFolder}/{storageFileName}
```

示例：

```text
rpm/2026/07/1987654321098765432_智能矿山关键技术/申报表/科研项目申报书.docx
rpm/2026/07/1987654321098765432_智能矿山关键技术/申报表/科研项目申报书(1).docx
```

说明：

- `{prefix}`：沿用 `sys_oss_config.prefix`（可空）。
- 字面量段 `rpm`：与系统其它 OSS 对象隔离。
- `{yyyy}/{MM}`：来自固化的 `ossStorageYm`（见 §4），不是上传当天。
- `{storageFileName}`：安全化后的原名；冲突时插入序号后再写扩展名。

## 4. 年月与项目目录固化

### 4.1 年月解析（混合兜底）

按优先级取第一个非空日期，格式化为 `yyyy/MM`：

1. `RpmProject.formalApplyTime`（正式提交申报）
2. `RpmProject.applyFillDate`（申报表填报日）
3. `RpmProject.createTime`（草稿创建时间）

### 4.2 固化字段（写一次，后续上传只读）

在 `rpm_project`（或等价扩展）增加：

| 字段 | 含义 |
|------|------|
| `oss_storage_ym` | 如 `2026/07` |
| `oss_storage_dir` | 如 `1987654321098765432_智能矿山关键技术` |

规则：

- **首次**走 RPM 业务上传且字段为空时计算并落库。
- 之后所有该项目附件使用固化值；项目改名、申报日变更**不触发搬家**。
- 草稿阶段即可生成（通常落到 createTime 对应年月 + `projectId_项目名`）。

### 4.3 项目名安全化

- 去掉路径非法字符（`\ / : * ? " < > |` 及控制字符）。
- 空白压成单下划线或去除首尾空白。
- 限制长度（建议 ≤ 80 字符），超长截断。
- 安全化后为空则仅用 `projectId`。

## 5. 类别文件夹

### 5.1 枚举 `RpmOssCategory`

| 枚举 | 文件夹名 |
|------|----------|
| APPLY_FORM | 申报表 |
| BUDGET | 预算 |
| ACHIEVEMENT | 成果 |
| MONTHLY | 月度材料 |
| MID_TERM | 中期报告 |
| MILESTONE | 里程碑 |
| CLOSURE | 结题 |
| OTHER | 其他 |

### 5.2 入口默认映射（实现时可配置表）

| 上传场景 | 默认类别 |
|----------|----------|
| 申报草稿附件 `apply_attachment_oss_ids` | 申报表 |
| 项目材料库（多数 APPLY 阶段 docType） | 申报表 |
| 材料库中可识别为预算类的 docType | 预算 |
| 材料库中可识别为中期/月度类的 docType | 中期报告 / 月度材料 |
| 成果 `main_oss_id` / `extra_oss_ids` | 成果 |
| 里程碑 `attachment_oss_ids` | 里程碑 |
| 结题/验收相关附件 | 结题 |
| 无法识别 | 其他 |

上传接口允许显式传 `category`；传 `docTypeId` 时优先走映射表。

## 6. 原名与同名冲突

1. `original_name`：用户上传原始文件名（含扩展名），不做改写（仅做长度/空校验）。
2. `storageFileName`：对 basename 做安全化；扩展名小写或保持原样（与现有 suffix 习惯一致即可）。
3. 若目标 key 已存在（MinIO head 或同前缀列举），则生成 `name(1).ext`、`name(2).ext`… 直至可用。
4. 下载：继续使用现有 `SysOssServiceImpl.download` / preview 对 `original_name` 的 Content-Disposition 行为。

## 7. 架构与接口

### 7.1 选型

**新增 RPM 专用上传接口**（不污染 `/resource/oss/upload` 的默认语义）。

### 7.2 请求

```http
POST /rpm/oss/upload
Content-Type: multipart/form-data

file: <binary>
projectId: <Long>          # 必填
category: <RpmOssCategory> # 可选
docTypeId: <Long>          # 可选，与 category 二选一或用于映射
```

权限：与项目写权限一致（无权限则 403，不落文件）。

### 7.3 处理链路

```text
RpmOssUploadController
  → 校验项目权限
  → 解析 category（显式 / docType 映射 / 默认 OTHER）
  → 确保 oss_storage_ym / oss_storage_dir 已固化
  → RpmOssPathBuilder.buildKey(...)
  → OssClient 按完整 key 上传
  → 写入 sys_oss（file_name=完整 key，original_name=原名）
  → 返回与现有 SysOssUploadVo 兼容的结构（ossId、url、fileName=展示用原名）
```

业务侧（材料库、草稿字段、成果等）**仍只绑定 ossId**，不改关联模型。

### 7.4 主要单元

| 单元 | 职责 |
|------|------|
| `RpmOssCategory` | 类别枚举与文件夹名 |
| `RpmOssPathBuilder` | 路径拼装、安全化、序号（可单测） |
| `RpmOssUploadService` | 编排权限、固化、上传、落库 |
| `RpmOssUploadController` | HTTP 入口 |
| `OssClient` 薄扩展 | 若缺「指定完整 key 上传」则补充通用方法（无 RPM 语义） |
| 前端 FileUpload | RPM 相关页面 `action` 改为 `/rpm/oss/upload`，附带 `projectId`/`category` |

### 7.5 明确不做（本期）

- 历史 UUID 路径批量迁移
- 文件加密/水印
- 非 RPM 的系统 OSS 路径改造
- 因改名/改日期自动搬家

## 8. 错误处理

| 情况 | 行为 |
|------|------|
| 缺 projectId / 项目不存在 | 400 |
| 无项目写权限 | 403 |
| category 非法 | 400 |
| 文件为空 | 400（沿用现有校验） |
| 文件名全非法 | storage 名回退 `unnamed{ext}` |
| MinIO/落库失败 | 失败响应；不写半截业务绑定 |

## 9. 验证计划

1. **单测** `RpmOssPathBuilder`：年月兜底顺序、安全化、序号、类别文件夹。
2. **接口**：草稿项目上传 → key 含 createTime 年月 + `projectId_名` + 类别 + 原名。
3. **同名**：连续两次同名文件 → 出现 `(1)`；下载文件名仍为用户原名。
4. **多入口**：材料库、申报草稿、里程碑等均打到 `/rpm/oss/upload`。
5. **回归**：头像等 `/resource/oss/upload` 仍为旧 UUID 路径。

## 10. 后续工作（非本期）

1. 历史对象迁移工具（按项目批量 copy + 更新 `sys_oss.file_name/url`）。
2. 加密存储方案（密钥、下载解密、预览兼容）。
3. 可选：材料类型 → 类别映射的后台可配置化。

## 11. 决策记录

| 决策点 | 结论 |
|--------|------|
| 年月口径 | 混合：formalApplyTime → applyFillDate → createTime，固化 |
| 项目目录 | `{projectId}_{safeProjectName}` |
| 类别 | 固定业务大类中文文件夹 |
| 同名 | 自动加序号 |
| 历史文件 | 本期不迁，另排 |
| 覆盖入口 | RPM 全部业务附件 |
| 实现方式 | 新增 `/rpm/oss/upload` |

## 落地说明

**运维 SQL（提交版路径）**

```text
docs/superpowers/sql/update_rpm_project_oss_storage.sql
```

部署前在 **master 库**执行上述 ALTER（`rpm_project` 增加 `oss_storage_ym`、`oss_storage_dir`）。

**上传接口**

```http
POST /rpm/oss/upload
Content-Type: multipart/form-data

file, projectId（必填）, category（可选）, docTypeId（可选）
```

**对象键路径**

```text
{prefix}/rpm/{yyyy}/{MM}/{projectId}_{safeProjectName}/{categoryFolder}/{storageFileName}
```

**已知限制**

- `rpm/apply/plan` 等入口仍走系统 `/resource/oss/upload`（未接线 RPM 上传）；项目主表单、材料库、里程碑、历史档案等已接 `/rpm/oss/upload`。
- 首次上传固化 `oss_storage_ym` / `oss_storage_dir` 时使用乐观锁（`version`），并发冲突**无重试**。
- 须在部署应用前于 master 执行 ALTER；从库随复制同步。
