# RPM MinIO 项目附件存储路径 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 RPM 业务附件提供按「固化申报年月 / 项目独立目录 / 业务大类 / 原文件名」组织的 MinIO 对象键，并通过专用上传接口落地，不改动系统通用 OSS 默认路径。

**Architecture:** 在 `ruoyi-common-oss` 增加对象存在探测；在 `ruoyi-system` 增加 `upload(file, objectKey)`；在 `ruoyi-rpm` 实现类别枚举、PathBuilder、固化字段与 `/rpm/oss/upload`；前端 `FileUpload` 支持自定义上传地址与表单字段。

**Tech Stack:** Java 21 / Spring Boot / MyBatis-Plus / MinIO(S3 SDK) / Vue3 + Element Plus

**Spec:** [`docs/superpowers/specs/2026-07-14-rpm-minio-storage-design.md`](../specs/2026-07-14-rpm-minio-storage-design.md)

---

## File map

| 文件 | 职责 |
|------|------|
| `RuoYi-Vue-Plus-5.X/ruoyi-common/ruoyi-common-oss/.../OssClient.java` | `exists(key)`、`getPrefix()`；复用已有按 key 上传 |
| `.../ruoyi-system/.../ISysOssService.java` + `SysOssServiceImpl.java` | `upload(file, objectKey)` |
| `RuoYi-Vue-Plus-5.X/script/sql/update/update_rpm_project_oss_storage.sql` | `oss_storage_ym` / `oss_storage_dir` |
| `.../ruoyi-rpm/.../domain/RpmProject.java` | 固化字段 |
| `.../enums/RpmOssCategory.java` | 类别枚举 |
| `.../service/support/oss/RpmOssPathBuilder.java` | 纯路径拼装 |
| `.../service/support/oss/RpmOssCategoryResolver.java` | category / docType 映射 |
| `.../service/support/RpmOssUploadErrorMessages.java` | 错误码 |
| `.../service/IRpmOssUploadService.java` + `impl` | 上传编排 |
| `.../controller/RpmOssUploadController.java` | `POST /rpm/oss/upload` |
| `.../test/.../RpmOssPathBuilderTest.java` | PathBuilder 单测 |
| `plus-ui-ts/src/components/FileUpload/index.vue` | `uploadUrl` / `data` |
| `plus-ui-ts/src/views/rpm/project/*.vue` 等 | 接线 |

**边角约定：** 新建项目尚无 `projectId` 时仍走 `/resource/oss/upload`；有 `projectId` 后走 `/rpm/oss/upload`。

---

### Task 1: OssClient 对象存在探测 + getPrefix

**Files:**
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-common/ruoyi-common-oss/src/main/java/org/dromara/common/oss/core/OssClient.java`

- [ ] **Step 1: 增加 `getPrefix()` 与 `exists(String key)`**

在 `delete` 方法附近新增：

```java
public String getPrefix() {
    return properties.getPrefix();
}

/**
 * 判断对象是否已存在（用于同名避让）。
 */
public boolean exists(String key) {
    try {
        client.headObject(b -> b.bucket(properties.getBucketName()).key(key)).join();
        return true;
    } catch (Exception e) {
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof software.amazon.awssdk.services.s3.model.NoSuchKeyException) {
                return false;
            }
            if (cause instanceof software.amazon.awssdk.services.s3.model.S3Exception s3e
                && s3e.statusCode() == 404) {
                return false;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
```

按仓库实际 AWS SDK 版本调整异常类型；目标：404 → false，存在 → true。

- [ ] **Step 2: 编译**

```powershell
cd RuoYi-Vue-Plus-5.X
mvn -pl ruoyi-common/ruoyi-common-oss -am compile -DskipTests
```

Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```powershell
git add RuoYi-Vue-Plus-5.X/ruoyi-common/ruoyi-common-oss/src/main/java/org/dromara/common/oss/core/OssClient.java
git commit -m "feat(oss): add object exists check and getPrefix"
```

---

### Task 2: SysOss 按指定 key 上传

**Files:**
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysOssService.java`
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java`

- [ ] **Step 1: 接口增加方法**

```java
/**
 * 上传到指定对象键并写入 sys_oss。
 */
SysOssVo upload(MultipartFile file, String objectKey);
```

- [ ] **Step 2: 实现**

```java
@Override
public SysOssVo upload(MultipartFile file, String objectKey) {
    if (ObjectUtil.isNull(file) || file.isEmpty()) {
        throw new ServiceException("上传文件不能为空");
    }
    if (StringUtils.isBlank(objectKey)) {
        throw new ServiceException("对象存储路径不能为空");
    }
    String originalfileName = file.getOriginalFilename();
    String suffix = StringUtils.substring(originalfileName, originalfileName.lastIndexOf("."), originalfileName.length());
    OssClient storage = OssFactory.instance();
    UploadResult uploadResult;
    try {
        uploadResult = storage.upload(file.getInputStream(), objectKey, file.getSize(), file.getContentType());
    } catch (IOException e) {
        throw new ServiceException(e.getMessage());
    }
    SysOssExt ext1 = new SysOssExt();
    ext1.setFileSize(file.getSize());
    ext1.setContentType(file.getContentType());
    return buildResultEntity(originalfileName, suffix, storage.getConfigKey(), uploadResult, ext1);
}
```

- [ ] **Step 3: 编译**

```powershell
mvn -pl ruoyi-modules/ruoyi-system -am compile -DskipTests
```

Expected: `BUILD SUCCESS`

- [ ] **Step 4: Commit**

```powershell
git add RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysOssService.java `
  RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java
git commit -m "feat(system): support OSS upload with explicit object key"
```

---

### Task 3: 数据库固化字段 + 实体

**Files:**
- Create: `RuoYi-Vue-Plus-5.X/script/sql/update/update_rpm_project_oss_storage.sql`
- Modify: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/RpmProject.java`

- [ ] **Step 1: SQL**

```sql
ALTER TABLE rpm_project
    ADD COLUMN oss_storage_ym  varchar(7)  NULL COMMENT 'OSS固化年月 yyyy/MM' AFTER apply_attachment_oss_ids,
    ADD COLUMN oss_storage_dir varchar(200) NULL COMMENT 'OSS固化项目目录 projectId_name' AFTER oss_storage_ym;
```

在 master（`base_hk_project_v2` / 本机 `ry_vue_5.x`）执行。

- [ ] **Step 2: 实体字段**

```java
/** OSS 固化年月，如 2026/07；首次业务上传写入后不变 */
private String ossStorageYm;

/** OSS 固化项目目录，如 1987…_项目名；首次业务上传写入后不变 */
private String ossStorageDir;
```

放在 `applyAttachmentOssIds` 之后。

- [ ] **Step 3: Commit**

```powershell
git add RuoYi-Vue-Plus-5.X/script/sql/update/update_rpm_project_oss_storage.sql `
  RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/RpmProject.java
git commit -m "feat(rpm): add oss storage path freeze columns on project"
```

若 `script/` 被 gitignore，至少提交实体；SQL 仍保留并在环境执行。

---

### Task 4: RpmOssCategory + PathBuilder（TDD）

**Files:**
- Create: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/enums/RpmOssCategory.java`
- Create: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/oss/RpmOssPathBuilder.java`
- Test: `RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/test/java/org/dromara/rpm/service/support/oss/RpmOssPathBuilderTest.java`

- [ ] **Step 1: 写失败单测**

```java
package org.dromara.rpm.service.support.oss;

import org.dromara.rpm.enums.RpmOssCategory;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class RpmOssPathBuilderTest {

    @Test
    void resolveYm_prefersFormalThenFillThenCreate() {
        Date formal = date(2026, 8, 1);
        Date fill = date(2026, 6, 1);
        Date create = date(2026, 5, 1);
        assertEquals("2026/08", RpmOssPathBuilder.resolveYm(formal, fill, create));
        assertEquals("2026/06", RpmOssPathBuilder.resolveYm(null, fill, create));
        assertEquals("2026/05", RpmOssPathBuilder.resolveYm(null, null, create));
    }

    @Test
    void buildProjectDir_sanitizes() {
        assertEquals("123_智能矿山_关键_技术",
            RpmOssPathBuilder.buildProjectDir(123L, "智能矿山/关键:技术"));
    }

    @Test
    void buildProjectDir_emptyName_usesIdOnly() {
        assertEquals("123", RpmOssPathBuilder.buildProjectDir(123L, "???"));
    }

    @Test
    void allocateFileName_addsSuffixOnConflict() {
        Predicate<String> exists = Set.of(
            "rpm/2026/07/1_demo/申报表/申报书.docx",
            "rpm/2026/07/1_demo/申报表/申报书(1).docx"
        )::contains;
        String key = RpmOssPathBuilder.buildObjectKey(
            "", "2026/07", "1_demo", RpmOssCategory.APPLY_FORM, "申报书.docx", exists);
        assertEquals("rpm/2026/07/1_demo/申报表/申报书(2).docx", key);
    }

    @Test
    void buildObjectKey_withPrefix() {
        String key = RpmOssPathBuilder.buildObjectKey(
            "prod", "2026/07", "1_demo", RpmOssCategory.BUDGET, "a.xlsx", k -> false);
        assertEquals("prod/rpm/2026/07/1_demo/预算/a.xlsx", key);
    }

    private static Date date(int y, int m, int d) {
        return Date.from(LocalDate.of(y, m, d).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
```

- [ ] **Step 2: 跑测确认失败**

```powershell
mvn -pl ruoyi-modules/ruoyi-rpm -Dtest=RpmOssPathBuilderTest test
```

Expected: 失败（类不存在）

- [ ] **Step 3: 实现 `RpmOssCategory`**

```java
package org.dromara.rpm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RpmOssCategory {
    APPLY_FORM("申报表"),
    BUDGET("预算"),
    ACHIEVEMENT("成果"),
    MONTHLY("月度材料"),
    MID_TERM("中期报告"),
    MILESTONE("里程碑"),
    CLOSURE("结题"),
    OTHER("其他");

    private final String folderName;

    public static RpmOssCategory fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        for (RpmOssCategory c : values()) {
            if (c.name().equalsIgnoreCase(code.trim())) {
                return c;
            }
        }
        return null;
    }
}
```

- [ ] **Step 4: 实现 `RpmOssPathBuilder`**

```java
package org.dromara.rpm.service.support.oss;

import org.dromara.rpm.enums.RpmOssCategory;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.function.Predicate;

public final class RpmOssPathBuilder {

    private static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyy/MM");
    private static final int NAME_MAX = 80;
    private static final String SEGMENT_RPM = "rpm";

    private RpmOssPathBuilder() {}

    public static String resolveYm(Date formalApplyTime, Date applyFillDate, Date createTime) {
        Date d = formalApplyTime != null ? formalApplyTime
            : (applyFillDate != null ? applyFillDate : createTime);
        if (d == null) {
            d = new Date();
        }
        LocalDate ld = d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return YM.format(ld);
    }

    public static String sanitizeProjectName(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim()
            .replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}?]", "_")
            .replaceAll("\\s+", "_")
            .replaceAll("_+", "_");
        // 单独处理问号：上面已含 ?
        s = s.replace("?", "_").replaceAll("_+", "_");
        if (s.startsWith("_")) {
            s = s.substring(1);
        }
        if (s.endsWith("_")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.length() > NAME_MAX) {
            s = s.substring(0, NAME_MAX);
        }
        if (s.replace("_", "").isEmpty()) {
            return "";
        }
        return s;
    }

    public static String buildProjectDir(Long projectId, String projectName) {
        String safe = sanitizeProjectName(projectName);
        if (safe.isEmpty()) {
            return String.valueOf(projectId);
        }
        return projectId + "_" + safe;
    }

    public static String sanitizeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "unnamed";
        }
        String name = originalName.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
            return "unnamed";
        }
        return name;
    }

    public static String allocateFileName(String safeOriginal, Predicate<String> keyExists, String dirPrefix) {
        String base;
        String ext = "";
        int dot = safeOriginal.lastIndexOf('.');
        if (dot > 0) {
            base = safeOriginal.substring(0, dot);
            ext = safeOriginal.substring(dot);
        } else {
            base = safeOriginal;
        }
        String candidate = safeOriginal;
        int i = 1;
        while (keyExists.test(dirPrefix + "/" + candidate)) {
            candidate = base + "(" + i + ")" + ext;
            i++;
            if (i > 9999) {
                candidate = base + "(" + System.currentTimeMillis() + ")" + ext;
                break;
            }
        }
        return candidate;
    }

    public static String buildObjectKey(String configPrefix, String ym, String projectDir,
                                        RpmOssCategory category, String originalFileName,
                                        Predicate<String> keyExists) {
        String cat = category == null ? RpmOssCategory.OTHER.getFolderName() : category.getFolderName();
        String safeFile = sanitizeFileName(originalFileName);
        if ("unnamed".equals(safeFile) && originalFileName != null && originalFileName.contains(".")) {
            String ext = originalFileName.substring(originalFileName.lastIndexOf('.'));
            safeFile = "unnamed" + ext.replaceAll("[^A-Za-z0-9.]", "");
        }
        StringBuilder dir = new StringBuilder();
        if (configPrefix != null && !configPrefix.isBlank()) {
            dir.append(trimSlash(configPrefix)).append('/');
        }
        dir.append(SEGMENT_RPM).append('/')
            .append(ym).append('/')
            .append(projectDir).append('/')
            .append(cat);
        String fileName = allocateFileName(safeFile, keyExists, dir.toString());
        return dir + "/" + fileName;
    }

    private static String trimSlash(String s) {
        String t = s;
        while (t.startsWith("/")) {
            t = t.substring(1);
        }
        while (t.endsWith("/")) {
            t = t.substring(0, t.length() - 1);
        }
        return t;
    }
}
```

按单测微调 `sanitizeProjectName`，保证 `"???"` → 空、`"智能矿山/关键:技术"` → `"智能矿山_关键_技术"`。

- [ ] **Step 5: 跑通单测**

```powershell
mvn -pl ruoyi-modules/ruoyi-rpm -Dtest=RpmOssPathBuilderTest test
```

Expected: `Tests run: 5, Failures: 0`

- [ ] **Step 6: Commit**

```powershell
git add RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/enums/RpmOssCategory.java `
  RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/oss/RpmOssPathBuilder.java `
  RuoYi-Vue-Plus-5.X/ruoyi-modules/ruoyi-rpm/src/test/java/org/dromara/rpm/service/support/oss/RpmOssPathBuilderTest.java
git commit -m "feat(rpm): add OSS path builder and category enum"
```

---

### Task 5: CategoryResolver + 错误码

**Files:**
- Create: `.../service/support/RpmOssUploadErrorMessages.java`
- Create: `.../service/support/oss/RpmOssCategoryResolver.java`
- Test: `.../RpmOssCategoryResolverTest.java`

- [ ] **Step 1: 错误码类**

```java
package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

public final class RpmOssUploadErrorMessages {
    public static final int CODE_PROJECT_REQUIRED = 520901;
    public static final int CODE_PROJECT_NOT_FOUND = 520902;
    public static final int CODE_CATEGORY_INVALID = 520903;

    public static final String PROJECT_REQUIRED = "项目ID不能为空";
    public static final String PROJECT_NOT_FOUND = "项目不存在";
    public static final String CATEGORY_INVALID = "附件类别无效";

    private RpmOssUploadErrorMessages() {}

    public static ServiceException projectRequired() {
        return new ServiceException(PROJECT_REQUIRED, CODE_PROJECT_REQUIRED);
    }

    public static ServiceException projectNotFound() {
        return new ServiceException(PROJECT_NOT_FOUND, CODE_PROJECT_NOT_FOUND);
    }

    public static ServiceException categoryInvalid() {
        return new ServiceException(CATEGORY_INVALID, CODE_CATEGORY_INVALID);
    }
}
```

- [ ] **Step 2: Resolver**

```java
package org.dromara.rpm.service.support.oss;

import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.enums.RpmOssCategory;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.service.support.RpmOssUploadErrorMessages;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

@Component
public class RpmOssCategoryResolver {

    private static final Set<String> BUDGET_CODES = Set.of("BUDGET", "APPLY_BUDGET");
    private static final Set<String> MONTHLY_CODES = Set.of("MONTHLY", "MONTH_REPORT");
    private static final Set<String> MID_CODES = Set.of("MID_TERM", "MIDTERM");
    private static final Set<String> ACHIEVE_CODES = Set.of("ACHIEVEMENT");
    private static final Set<String> CLOSURE_CODES = Set.of(
        "CLOSURE", "ACCEPT_MATERIAL_LIST", "TECH_NOVELTY_SEARCH");

    private final RpmProjectDocTypeMapper docTypeMapper;

    public RpmOssCategoryResolver(RpmProjectDocTypeMapper docTypeMapper) {
        this.docTypeMapper = docTypeMapper;
    }

    public RpmOssCategory resolve(String categoryCode, Long docTypeId) {
        if (categoryCode != null && !categoryCode.isBlank()) {
            RpmOssCategory c = RpmOssCategory.fromCode(categoryCode);
            if (c == null) {
                throw RpmOssUploadErrorMessages.categoryInvalid();
            }
            return c;
        }
        if (docTypeId != null) {
            RpmProjectDocType t = docTypeMapper.selectById(docTypeId);
            if (t != null) {
                return fromDocType(t);
            }
        }
        return RpmOssCategory.OTHER;
    }

    static RpmOssCategory fromDocType(RpmProjectDocType t) {
        String code = t.getTypeCode() == null ? "" : t.getTypeCode().trim().toUpperCase(Locale.ROOT);
        String name = t.getTypeName() == null ? "" : t.getTypeName();
        if (BUDGET_CODES.contains(code) || name.contains("预算")) {
            return RpmOssCategory.BUDGET;
        }
        if (MONTHLY_CODES.contains(code) || name.contains("月度")) {
            return RpmOssCategory.MONTHLY;
        }
        if (MID_CODES.contains(code) || name.contains("中期")) {
            return RpmOssCategory.MID_TERM;
        }
        if (ACHIEVE_CODES.contains(code) || name.contains("成果")) {
            return RpmOssCategory.ACHIEVEMENT;
        }
        if (CLOSURE_CODES.contains(code) || name.contains("结题") || name.contains("验收")) {
            return RpmOssCategory.CLOSURE;
        }
        String phase = t.getBizPhase();
        if ("APPLY".equalsIgnoreCase(phase) || "COMMON".equalsIgnoreCase(phase)) {
            return RpmOssCategory.APPLY_FORM;
        }
        if ("ACCEPTANCE".equalsIgnoreCase(phase)) {
            return RpmOssCategory.CLOSURE;
        }
        return RpmOssCategory.OTHER;
    }
}
```

- [ ] **Step 3: 单测 `fromDocType`**

覆盖：APPLY 阶段 → APPLY_FORM；名称含「预算」→ BUDGET；非法 categoryCode → 抛 520903。

- [ ] **Step 4: Commit**

```powershell
git commit -am "feat(rpm): add OSS category resolver and upload error codes"
```

---

### Task 6: Upload Service + Controller

**Files:**
- Create: `.../service/IRpmOssUploadService.java`
- Create: `.../service/impl/RpmOssUploadServiceImpl.java`
- Create: `.../controller/RpmOssUploadController.java`

- [ ] **Step 1: 接口**

```java
package org.dromara.rpm.service;

import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.web.multipart.MultipartFile;

public interface IRpmOssUploadService {
    SysOssVo upload(MultipartFile file, Long projectId, String category, Long docTypeId);
}
```

- [ ] **Step 2: 实现**

```java
package org.dromara.rpm.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.oss.core.OssClient;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.enums.RpmOssCategory;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmOssUploadService;
import org.dromara.rpm.service.support.RpmOssUploadErrorMessages;
import org.dromara.rpm.service.support.oss.RpmOssCategoryResolver;
import org.dromara.rpm.service.support.oss.RpmOssPathBuilder;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class RpmOssUploadServiceImpl implements IRpmOssUploadService {

    private final RpmProjectMapper projectMapper;
    private final RpmOssCategoryResolver categoryResolver;
    private final ISysOssService ossService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysOssVo upload(MultipartFile file, Long projectId, String category, Long docTypeId) {
        if (projectId == null) {
            throw RpmOssUploadErrorMessages.projectRequired();
        }
        RpmProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw RpmOssUploadErrorMessages.projectNotFound();
        }
        // 写权限由 Controller @SaCheckPermission("rpm:project:edit") 控制

        RpmOssCategory cat = categoryResolver.resolve(category, docTypeId);

        String ym = project.getOssStorageYm();
        String dir = project.getOssStorageDir();
        if (StringUtils.isBlank(ym) || StringUtils.isBlank(dir)) {
            ym = RpmOssPathBuilder.resolveYm(
                project.getFormalApplyTime(), project.getApplyFillDate(), project.getCreateTime());
            dir = RpmOssPathBuilder.buildProjectDir(project.getProjectId(), project.getProjectName());
            RpmProject patch = new RpmProject();
            patch.setProjectId(project.getProjectId());
            patch.setOssStorageYm(ym);
            patch.setOssStorageDir(dir);
            projectMapper.updateById(patch);
        }

        OssClient storage = OssFactory.instance();
        String key = RpmOssPathBuilder.buildObjectKey(
            storage.getPrefix(), ym, dir, cat, file.getOriginalFilename(), storage::exists);
        return ossService.upload(file, key);
    }
}
```

若 `@Version` 导致 `updateById` 因 version 为空失败，改为：`patch.setVersion(project.getVersion())`，冲突则重新 select 再写一次。

- [ ] **Step 3: Controller**

```java
package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.service.IRpmOssUploadService;
import org.dromara.system.domain.vo.SysOssUploadVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/oss")
public class RpmOssUploadController extends BaseController {

    private final IRpmOssUploadService uploadService;

    @SaCheckPermission("rpm:project:edit")
    @Log(title = "RPM附件上传", businessType = BusinessType.INSERT)
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<SysOssUploadVo> upload(
        @RequestPart("file") MultipartFile file,
        @RequestParam("projectId") Long projectId,
        @RequestParam(value = "category", required = false) String category,
        @RequestParam(value = "docTypeId", required = false) Long docTypeId) {
        SysOssVo oss = uploadService.upload(file, projectId, category, docTypeId);
        SysOssUploadVo vo = new SysOssUploadVo();
        vo.setUrl(oss.getUrl());
        vo.setFileName(oss.getOriginalName());
        vo.setOssId(String.valueOf(oss.getOssId()));
        return R.ok(vo);
    }
}
```

- [ ] **Step 4: 编译**

```powershell
mvn -pl ruoyi-modules/ruoyi-rpm -am compile -DskipTests
```

Expected: `BUILD SUCCESS`

- [ ] **Step 5: Commit**

```powershell
git commit -am "feat(rpm): add /rpm/oss/upload for project-scoped MinIO paths"
```

---

### Task 7: 前端 FileUpload 扩展

**Files:**
- Modify: `plus-ui-ts/src/components/FileUpload/index.vue`

- [ ] **Step 1: props**

```ts
  uploadUrl: propTypes.string.def(''),
  data: {
    type: Object,
    default: () => ({})
  }
```

- [ ] **Step 2: action**

将：

```ts
const uploadFileUrl = ref(baseUrl + '/resource/oss/upload');
```

改为：

```ts
const uploadFileUrl = computed(() =>
  props.uploadUrl ? props.uploadUrl : baseUrl + '/resource/oss/upload'
);
```

模板 `:action="uploadFileUrl"`，并增加 `:data="data"`。

- [ ] **Step 3: Commit**

```powershell
git add plus-ui-ts/src/components/FileUpload/index.vue
git commit -m "feat(ui): allow FileUpload custom action and form data"
```

---

### Task 8: RPM 上传入口接线

**Files:**
- `plus-ui-ts/src/views/rpm/project/index.vue` → `category: 'APPLY_FORM'`
- `plus-ui-ts/src/views/rpm/project/projectFile/index.vue` → `docTypeId` + `projectId`
- `plus-ui-ts/src/views/rpm/project/milestone/index.vue` → `MILESTONE`
- `plus-ui-ts/src/views/rpm/apply/plan/index.vue` → 有 projectId 时传参
- `plus-ui-ts/src/views/rpm/project/historicalArchive/index.vue` → 若有上传则接线

- [ ] **Step 1: 申报附件示例**

```ts
const rpmOssUploadUrl = computed(() =>
  form.value.projectId ? import.meta.env.VITE_APP_BASE_API + '/rpm/oss/upload' : ''
);
const rpmOssData = computed(() =>
  form.value.projectId
    ? { projectId: form.value.projectId, category: 'APPLY_FORM' }
    : {}
);
```

```vue
<FileUpload
  v-model="form.applyAttachmentOssIds"
  :limit="10"
  :file-size="20"
  :upload-url="rpmOssUploadUrl"
  :data="rpmOssData"
  class="w-full"
/>
```

空 `upload-url` 时组件回退系统上传。

- [ ] **Step 2: 材料库**

```vue
<FileUpload
  v-model="ossIdStr"
  :limit="1"
  :file-size="50"
  :upload-url="form.projectId ? (baseApi + '/rpm/oss/upload') : ''"
  :data="form.projectId ? { projectId: form.projectId, docTypeId: form.docTypeId } : {}"
/>
```

- [ ] **Step 3: 里程碑** — `category: 'MILESTONE'`

- [ ] **Step 4: Commit**

```powershell
git commit -am "feat(ui): route RPM attachment uploads to /rpm/oss/upload"
```

---

### Task 9: 手测与文档

- [ ] **Step 1: 执行 SQL**（本机 + Docker 所用 master）

- [ ] **Step 2: 草稿项目带 projectId 上传** → `sys_oss.file_name` 含 `rpm/{ym}/{id}_{name}/申报表/原名`

- [ ] **Step 3: 同名再传** → `(1)`；下载仍显示原名

- [ ] **Step 4: 系统头像上传** → 仍为 UUID 路径

- [ ] **Step 5: Spec 文首改为「已实现」；可选更新 handoff**

- [ ] **Step 6: Commit docs**

```powershell
git commit -am "docs: mark RPM MinIO storage design as implemented"
```

---

## Spec coverage

| Spec 项 | Task |
|---------|------|
| 路径规范 | 4, 6 |
| 年月混合 + 固化 | 3, 4, 6 |
| 项目目录 | 4, 6 |
| 业务大类 | 4, 5, 8 |
| 原名 + 序号 | 4, 6 |
| `/rpm/oss/upload` | 6 |
| 下载原名 | 既有，Task 9 验证 |
| RPM 全入口 | 8 |
| 不做迁移/加密 | 排除 |
| 系统 OSS 不变 | Task 2 仅新增重载 |

## Self-review notes

- 无 TBD 占位；类别启发式映射允许后续配置化。
- 固化字段更新需注意 `@Version`。
- `script/` 可能被 gitignore，执行 SQL 不可省。
