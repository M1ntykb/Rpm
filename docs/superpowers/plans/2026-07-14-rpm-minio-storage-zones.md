# RPM MinIO 存储分区（归档 + 用户）Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在已有 `rpm/` 在研路径之上，增加 `rpm-archive/` 历史归档分区与 `users/` 租户用户分区（头像），统一按 zone 路由，路径固化、保留原名。

**Architecture:** 扩展 `RpmOssPathBuilder` 支持可配置根段；`/rpm/oss/upload` 增加 `zone` 参数并固化 `oss_archive_*`；系统模块新增用户路径构建与头像按 key 上传。不迁移历史对象。

**Tech Stack:** Java 21 / Spring Boot / MyBatis-Plus / MinIO / Vue3

**Spec:** [`docs/superpowers/specs/2026-07-14-rpm-minio-storage-zones-design.md`](../specs/2026-07-14-rpm-minio-storage-zones-design.md)

**Branch:** 继续 `feat/rpm-minio-storage`（或从此分支拉 `feat/rpm-minio-storage-zones`）

**本期范围：** 归档 zone + 头像用户分区。通用 `POST /system/user/oss/upload`（证件等）列为后续，本计划不实现。

---

## File map

| 文件 | 职责 |
|------|------|
| `docs/superpowers/sql/update_rpm_oss_storage_zones.sql` | `oss_archive_*` + `sys_user.oss_storage_ym` |
| `.../domain/RpmProject.java` | `ossArchiveYm` / `ossArchiveDir` |
| `.../domain/SysUser.java` | `ossStorageYm` |
| `.../enums/OssStorageZone.java`（rpm 模块） | `RPM` / `RPM_ARCHIVE` |
| `.../enums/UserOssCategory.java`（system 模块） | 头像/证件/其他 |
| `.../RpmOssPathBuilder.java` | 根段参数 + `resolveArchiveYm` |
| `.../RpmOssUploadService*` + Controller | `zone` 参数 |
| `.../SysUserOssPathBuilder.java` | `users/{tenantId}/{ym}/{userId}/{cat}/file` |
| `.../SysProfileController.java` | 头像走用户路径 |
| `plus-ui-ts/.../historicalArchive/index.vue` | `zone: 'rpm-archive'` |

---

### Task 1: SQL + 实体字段

**Files:**
- Create: `docs/superpowers/sql/update_rpm_oss_storage_zones.sql`
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/RpmProject.java`
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysUser.java`

- [ ] **Step 1: SQL**

```sql
ALTER TABLE rpm_project
    ADD COLUMN oss_archive_ym  varchar(7)  NULL COMMENT '归档OSS固化年月 yyyy/MM' AFTER oss_storage_dir,
    ADD COLUMN oss_archive_dir varchar(200) NULL COMMENT '归档OSS固化项目目录' AFTER oss_archive_ym;

ALTER TABLE sys_user
    ADD COLUMN oss_storage_ym varchar(7) NULL COMMENT '用户OSS固化年月 yyyy/MM' AFTER avatar;
```

- [ ] **Step 2: 实体字段**

`RpmProject`：

```java
private String ossArchiveYm;
private String ossArchiveDir;
```

`SysUser`（`avatar` 后）：

```java
/** 用户附件 OSS 固化年月，如 2026/07 */
private String ossStorageYm;
```

- [ ] **Step 3: Commit**

```powershell
git add docs/superpowers/sql/update_rpm_oss_storage_zones.sql `
  RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/RpmProject.java `
  RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysUser.java
git commit -m "feat: add archive and user OSS storage freeze columns"
```

---

### Task 2: OssStorageZone + PathBuilder 扩展（TDD）

**Files:**
- Create: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/enums/OssStorageZone.java`
- Modify: `.../service/support/oss/RpmOssPathBuilder.java`
- Modify: `.../test/.../RpmOssPathBuilderTest.java`

- [ ] **Step 1: 追加失败测试（@Tag("dev")）**

```java
@Test
void buildObjectKey_archiveZone_usesRpmArchiveRoot() {
    String key = RpmOssPathBuilder.buildObjectKey(
        "", "2025/11", "1_demo", RpmOssCategory.APPLY_FORM, "a.pdf",
        k -> false, OssStorageZone.RPM_ARCHIVE);
    assertEquals("rpm-archive/2025/11/1_demo/申报表/a.pdf", key);
}

@Test
void resolveArchiveYm_prefersConfirmThenHybrid() {
    Date confirm = date(2025, 11, 1);
    Date formal = date(2024, 1, 1);
    assertEquals("2025/11", RpmOssPathBuilder.resolveArchiveYm(confirm, formal, null, null));
    assertEquals("2024/01", RpmOssPathBuilder.resolveArchiveYm(null, formal, null, null));
}
```

- [ ] **Step 2: 跑测确认失败**

```powershell
cd RuoYi-Vue-Plus-5.X
mvn -pl ruoyi-modules/ruoyi-rpm "-Dtest=RpmOssPathBuilderTest" test
```

- [ ] **Step 3: 枚举**

```java
package org.dromara.rpm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum OssStorageZone {
    RPM("rpm"),
    RPM_ARCHIVE("rpm-archive");

    private final String rootSegment;

    public static OssStorageZone fromParam(String raw) {
        if (raw == null || raw.isBlank() || "rpm".equalsIgnoreCase(raw.trim())) {
            return RPM;
        }
        if ("rpm-archive".equalsIgnoreCase(raw.trim())) {
            return RPM_ARCHIVE;
        }
        return null;
    }
}
```

- [ ] **Step 4: PathBuilder**

- 现有 `buildObjectKey(..., keyExists)` 委托到带 `OssStorageZone` 的重载，默认 `RPM`。
- 新重载用 `zone.getRootSegment()` 替换硬编码 `"rpm"`。
- 新增 `resolveArchiveYm(archiveConfirm, formal, fill, create)`：有确认时间用确认时间，否则 `resolveYm(...)`。

- [ ] **Step 5: 测试通过后 Commit**

```powershell
git commit -am "feat(rpm): support rpm-archive zone in OSS path builder"
```

---

### Task 3: Upload Service / Controller 支持 zone

**Files:**
- Modify: `IRpmOssUploadService.java`
- Modify: `RpmOssUploadServiceImpl.java`
- Modify: `RpmOssUploadController.java`
- Modify: `RpmOssUploadErrorMessages.java`

- [ ] **Step 1: 错误码 520944 ZONE_INVALID**

```java
public static final int CODE_ZONE_INVALID = 520944;
public static final String ZONE_INVALID = "存储分区参数无效";
public static ServiceException zoneInvalid() {
    return new ServiceException(ZONE_INVALID, CODE_ZONE_INVALID);
}
```

- [ ] **Step 2: 接口**

```java
SysOssVo upload(MultipartFile file, Long projectId, String category, Long docTypeId, String zone);
```

- [ ] **Step 3: Service**

```java
OssStorageZone storageZone = OssStorageZone.fromParam(zone);
if (storageZone == null) {
    throw RpmOssUploadErrorMessages.zoneInvalid();
}
// RPM_ARCHIVE → 读写 ossArchiveYm/Dir，resolveArchiveYm(archiveConfirmTime, ...)
// RPM → 现有 ossStorageYm/Dir 逻辑
String key = RpmOssPathBuilder.buildObjectKey(
    storage.getPrefix(), ym, dir, cat, file.getOriginalFilename(), storage::exists, storageZone);
return ossService.upload(file, key);
```

确认 `RpmProject.getArchiveConfirmTime()` 存在。

- [ ] **Step 4: Controller 增加**

```java
@RequestParam(value = "zone", required = false) String zone
```

- [ ] **Step 5: 编译**

```powershell
mvn -pl ruoyi-modules/ruoyi-rpm -am compile -DskipTests
```

- [ ] **Step 6: Commit**

```powershell
git commit -am "feat(rpm): accept zone=rpm-archive on project OSS upload"
```

---

### Task 4: 前端历史归档传 zone

**Files:**
- Modify: `plus-ui-ts/src/views/rpm/project/historicalArchive/index.vue`

- [ ] **Step 1:** `rpmOssData` 增加 `zone: 'rpm-archive'`（保留 projectId、category）。

在研 `project/index.vue` 不传 zone。

- [ ] **Step 2: Commit**

```powershell
git add plus-ui-ts/src/views/rpm/project/historicalArchive/index.vue
git commit -m "feat(ui): send rpm-archive zone for historical archive uploads"
```

---

### Task 5: SysUserOssPathBuilder（TDD，system）

**Files:**
- Create: `.../system/.../enums/UserOssCategory.java`
- Create: `.../system/.../service/support/oss/SysUserOssPathBuilder.java`
- Test: `.../system/src/test/java/.../SysUserOssPathBuilderTest.java`（`@Tag("dev")` 如需要）

- [ ] **Step 1: 失败测试**

```java
@Test
void buildUserKey_basic() {
    String key = SysUserOssPathBuilder.buildObjectKey(
        "", "000000", "2026/07", 1L, UserOssCategory.AVATAR, "photo.png", k -> false);
    assertEquals("users/000000/2026/07/1/头像/photo.png", key);
}
```

- [ ] **Step 2: 实现**（**禁止**依赖 ruoyi-rpm；sanitize/冲突逻辑可小范围复制）

路径：`users/{tenantId}/{ym}/{userId}/{folder}/{safeFile}`

- [ ] **Step 3: 测试通过 + Commit**

```powershell
mvn -pl ruoyi-modules/ruoyi-system "-Dtest=SysUserOssPathBuilderTest" test
git commit -am "feat(system): add user OSS path builder for tenant user zone"
```

---

### Task 6: 头像上传改走 users 分区

**Files:**
- Modify: `SysProfileController.java`（及必要时 `ISysUserService` 薄更新方法）

- [ ] **Step 1: 替换 `ossService.upload(avatarfile)`**

```java
Long userId = LoginHelper.getUserId();
String tenantId = LoginHelper.getTenantId(); // 以仓库实际 API 为准
SysUser user = /* 现有查询 */;
String ym = user.getOssStorageYm();
if (StringUtils.isBlank(ym)) {
    ym = SysUserOssPathBuilder.resolveYm(new Date());
    // 仅更新 oss_storage_ym
}
OssClient storage = OssFactory.instance();
String key = SysUserOssPathBuilder.buildObjectKey(
    storage.getPrefix(), tenantId, ym, userId,
    UserOssCategory.AVATAR, avatarfile.getOriginalFilename(), storage::exists);
SysOssVo oss = ossService.upload(avatarfile, key);
// updateUserAvatar 不变
```

- [ ] **Step 2: 编译**

```powershell
mvn -pl ruoyi-modules/ruoyi-system,ruoyi-admin -am compile -DskipTests
```

- [ ] **Step 3: Commit**

```powershell
git commit -am "feat(system): store avatars under users tenant MinIO zone"
```

---

### Task 7: SQL 执行 + 手测 + 文档

- [ ] **Step 1:** 在含 `rpm_project` 的库执行 archive 列；在含 `sys_user` 的库执行 user 列。

- [ ] **Step 2: 手测**

1. 历史归档上传 → `rpm-archive/...`；`oss_archive_*` 有值  
2. 在研仍 `rpm/`  
3. 头像 → `users/{tenantId}/{ym}/{userId}/头像/...`；二次同一 ym  
4. 未改入口仍 UUID  

- [ ] **Step 3:** zones 设计文档状态改为「已实现」

- [ ] **Step 4: Commit**

```powershell
git commit -am "docs: mark MinIO storage zones design as implemented"
```

---

## Spec coverage

| Spec 项 | Task |
|---------|------|
| `rpm-archive/` | 2–4 |
| 归档年月 + 独立固化 | 1–3 |
| `users/...` | 5–6 |
| 用户首次固化 ym | 1, 6 |
| zone 参数 | 3–4 |
| 头像 | 6 |
| 不做迁移/通用用户上传 | 排除 |
| 在研不变 | 默认 zone |

## Notes

- `buildObjectKey` 加 zone 时旧单测必须仍默认 `RPM`。
- `rpm_project` 与 `sys_user` 可能分库，SQL 分开执行。
- 通用用户附件接口本期不做。
