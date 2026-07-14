# 现有附件分类迁移与 doc_type 映射 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 `rpm_project_doc_type` 增加 `oss_category` 并灌数；提供 dry-run/正式迁移，将 RPM 业务附件与用户头像 copy 到分区路径后删除旧对象。

**Architecture:** 表驱动类别优先于启发式；`OssClient.copy` 做对象拷贝；`RpmOssMigrateService` 扫描去重后按 PathBuilder 生成目标 key，更新主库 `sys_oss` 并删旧 key。跨库：业务扫描在 slave，OSS/用户在 master。

**Tech Stack:** Java 21 / Spring Boot / MyBatis-Plus / MinIO S3 SDK / Vue 可选（本期可仅 API）

**Spec:** [`docs/superpowers/specs/2026-07-14-rpm-oss-migrate-classify-design.md`](../specs/2026-07-14-rpm-oss-migrate-classify-design.md)

**Branch:** `feat/rpm-minio-storage`

---

## File map

| 文件 | 职责 |
|------|------|
| `docs/superpowers/sql/update_rpm_doc_type_oss_category.sql` | 加列 + UPDATE 灌数 |
| `RpmProjectDocType.java` (+ Vo 可选) | `ossCategory` |
| `RpmOssCategoryResolver.java` | 优先读表字段 |
| `OssClient.java` | `copy(srcKey, destKey)` |
| `RpmOssMigrateService` + impl | 扫描、迁移、汇总 |
| `RpmOssMigrateController` | `POST /rpm/oss/migrate` |
| VO：`RpmOssMigrateReportVo` | success/skip/fail + 明细 |
| 单测：resolver / path already-in-zone | |

---

### Task 1: SQL + 实体 `oss_category`

**Files:**
- Create: `docs/superpowers/sql/update_rpm_doc_type_oss_category.sql`
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/.../RpmProjectDocType.java`
- Optional: `RpmProjectDocTypeVo.java` 若前端要展示

- [ ] **Step 1: SQL**

```sql
ALTER TABLE rpm_project_doc_type
  ADD COLUMN oss_category varchar(32) NULL COMMENT 'OSS大类 APPLY_FORM/BUDGET/...' AFTER biz_phase;

UPDATE rpm_project_doc_type SET oss_category = 'APPLY_FORM'
 WHERE type_code IN ('APPLY_REPORT','OPENING_REPORT','TASK_BOOK','IMPLEMENTATION_PLAN','RESOLUTION_MINUTES');

UPDATE rpm_project_doc_type SET oss_category = 'BUDGET' WHERE type_code = 'FUNDING_ATTACH';

UPDATE rpm_project_doc_type SET oss_category = 'CLOSURE'
 WHERE type_code IN ('ACCEPT_REPORT','ACCEPT_MATERIAL_LIST','TECH_NOVELTY_SEARCH');

UPDATE rpm_project_doc_type SET oss_category = 'OTHER'
 WHERE type_code IN ('EXEC_RECORD','OTHER') OR oss_category IS NULL;
```

在含 `rpm_project_doc_type` 的库执行（通常 `rpm_research_project`）。

- [ ] **Step 2: 实体**

```java
/** OSS 大类：APPLY_FORM/BUDGET/ACHIEVEMENT/MONTHLY/MID_TERM/MILESTONE/CLOSURE/OTHER */
private String ossCategory;
```

- [ ] **Step 3: Commit**

```powershell
git commit -am "feat(rpm): add oss_category on project doc type"
```

（docs SQL 一并 add）

---

### Task 2: Resolver 优先读 `oss_category`（TDD）

**Files:**
- Modify: `RpmOssCategoryResolver.java`
- Modify: `RpmOssCategoryResolverTest.java`

- [ ] **Step 1: 失败测试**

```java
@Test
void fromDocType_prefersOssCategoryColumn() {
    RpmProjectDocType t = new RpmProjectDocType();
    t.setOssCategory("BUDGET");
    t.setTypeCode("EXEC_RECORD"); // 启发式会是 OTHER
    t.setBizPhase("EXECUTE");
    assertEquals(RpmOssCategory.BUDGET, RpmOssCategoryResolver.fromDocType(t));
}

@Test
void fromDocType_invalidOssCategory_fallsBack() {
    RpmProjectDocType t = new RpmProjectDocType();
    t.setOssCategory("NOT_A_REAL");
    t.setTypeCode("FUNDING_ATTACH");
    t.setTypeName("经费拨付附件");
    assertEquals(RpmOssCategory.BUDGET, RpmOssCategoryResolver.fromDocType(t));
}
```

- [ ] **Step 2: 实现** — 在 `fromDocType` 开头：

```java
if (StringUtils.isNotBlank(docType.getOssCategory())) {
    RpmOssCategory mapped = RpmOssCategory.fromCode(docType.getOssCategory());
    if (mapped != null) {
        return mapped;
    }
}
// 原启发式...
```

- [ ] **Step 3: 测试通过 + Commit**

```powershell
mvn -pl ruoyi-modules/ruoyi-rpm "-Dtest=RpmOssCategoryResolverTest" test -DskipTests=false
git commit -am "feat(rpm): prefer doc type oss_category in resolver"
```

---

### Task 3: OssClient.copy

**Files:**
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-common/ruoyi-common-oss/.../OssClient.java`

- [ ] **Step 1: 实现 copy**

```java
/**
 * 桶内对象拷贝（用于路径迁移）。
 */
public void copy(String sourceKey, String destKey) {
    try {
        String bucket = properties.getBucketName();
        client.copyObject(b -> b
            .sourceBucket(bucket)
            .sourceKey(sourceKey)
            .destinationBucket(bucket)
            .destinationKey(destKey)
        ).join();
    } catch (Exception e) {
        throw new OssException("复制对象失败:[" + e.getMessage() + "]");
    }
}
```

按仓库 AWS SDK 版本调整 API（`CopyObjectRequest` builder）。若异步 client 无 `copyObject`，查现有 SDK 用法。

可选：`headContentLength(String key)` 返回 Long，供校验。

- [ ] **Step 2: 编译 common-oss**

```powershell
mvn -pl ruoyi-common/ruoyi-common-oss -am compile -DskipTests
```

- [ ] **Step 3: Commit**

```powershell
git commit -am "feat(oss): add in-bucket object copy for migration"
```

---

### Task 4: MigrateService 核心

**Files:**
- Create: `.../domain/vo/RpmOssMigrateItemVo.java`（ossId, oldKey, newKey, status, message）
- Create: `.../domain/vo/RpmOssMigrateReportVo.java`（success, skip, fail, items）
- Create: `.../service/IRpmOssMigrateService.java`
- Create: `.../service/impl/RpmOssMigrateServiceImpl.java`

**数据源注意：**

- 扫描 `rpm_*`：`@DS("slave")`
- 读改 `sys_oss` / 头像用户：需切换到主库（`DynamicDataSourceContextHolder` 或注入带 `@DS("master")` 的助手 / 直接 `ISysOssService` + `SysUserMapper` 默认主库）

- [ ] **Step 1: 收集候选（按 ossId 去重）**

内部记录：`MigrateTarget { Long ossId; Long projectId; /*nullable*/ Long userId; OssStorageZone zone; RpmOssCategory or UserOssCategory; }`

扫描：

1. 全部 `rpm_project_file`（join 项目与 docType）  
2. 所有项目的 `applyAttachmentOssIds` 拆分  
3. 所有里程碑 `attachmentOssIds`  
4. `rpm_project_closure.report_oss_id`、验收/状态变更等 `attachment_oss_ids`（能查到的都扫）  
5. 主库 `sys_user` 中 `avatar` 非空  

Zone：项目侧按设计 §5；用户侧 USERS。

- [ ] **Step 2: `migrate(boolean dryRun)`**

对每个去重 ossId（保留首次归属上下文）：

```text
load SysOss by id
if file_name already under rpm|rpm-archive|users (after stripping config prefix) → SKIP
ensure project freeze fields / user ym
build newKey via PathBuilder
if dryRun → record WOULD_MIGRATE, continue
OssClient.copy(oldKey, newKey)
verify exists(newKey)
update sys_oss file_name + url (url = bucketUrl + "/" + newKey，参考 matchingUrl / OssClient.getUrl)
delete(oldKey)  // 用现有 delete，注意 delete 参数是 path/url — 读现有 delete 实现传对 key
record SUCCESS
```

失败 catch → FAIL，不删旧。

- [ ] **Step 3: 单测（可选）** — 对「已在分区前缀判定」抽静态方法单测。

- [ ] **Step 4: Commit**

```powershell
git commit -am "feat(rpm): add OSS migrate service with dry-run"
```

---

### Task 5: Controller

**Files:**
- Create: `RpmOssMigrateController.java` under `/rpm/oss`

```java
@SaCheckRole("superadmin") // 或 @SaCheckPermission("rpm:oss:migrate") — 以项目超管惯例为准
@PostMapping("/migrate")
public R<RpmOssMigrateReportVo> migrate(
    @RequestParam(defaultValue = "true") boolean dryRun) {
    return R.ok(migrateService.migrate(dryRun));
}
```

查仓库超管注解：`@SaCheckRole(value = "superadmin", ...)` 或 `LoginHelper.isSuperAdmin()` 内检。

- [ ] **Compile + Commit**

```powershell
mvn -pl ruoyi-modules/ruoyi-rpm -am compile -DskipTests
git commit -am "feat(rpm): expose POST /rpm/oss/migrate API"
```

---

### Task 6: 执行 SQL + dry-run 验证 + 文档

- [ ] **Step 1:** 在 `rpm_research_project`（本机+远端）执行 `update_rpm_doc_type_oss_category.sql`

- [ ] **Step 2:** 启动应用后：

```http
POST /rpm/oss/migrate?dryRun=true
```

确认报告条数合理、无写库。

- [ ] **Step 3（需用户确认后再做）：**

```http
POST /rpm/oss/migrate?dryRun=false
```

再 dry-run 一次应为大量 SKIP。

- [ ] **Step 4:** 设计文档状态改为已实现；注明正式迁移需人工触发。

- [ ] **Step 5: Commit docs**

```powershell
git commit -am "docs: mark OSS migrate-classify design implemented"
```

---

## Spec coverage

| Spec | Task |
|------|------|
| oss_category 列 + 灌数 | 1 |
| resolver 优先读表 | 2 |
| copy + 删旧 | 3, 4 |
| 扫描 A2 来源 | 4 |
| zone 判定 | 4 |
| dry-run API | 5, 6 |
| 头像 | 4 |
| 孤儿不做 | 排除 |

## Notes

- `sys_oss.delete` 现有实现可能吃 URL：迁移删旧时传与现网一致的参数（读 `OssClient.delete` / `SysOssServiceImpl.deleteWithValidByIds`）。
- 正式 `dryRun=false` 有破坏性，计划默认 API dry-run=true；Task 6 Step 3 须用户明确同意后再执行。
- 跨 DS 事务无法原子：以「先 copy 再改库再删」顺序降低丢数据风险；改库失败则留下双份副本（可重跑）。
