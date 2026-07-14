package org.dromara.system.service.support.oss;

import org.dromara.system.enums.UserOssCategory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("dev")
class SysUserOssPathBuilderTest {

    @Test
    void buildObjectKey_basicAvatarPath() {
        assertEquals("users/000000/2026/07/1/头像/photo.png",
            SysUserOssPathBuilder.buildObjectKey("", "000000", "2026/07", 1L, UserOssCategory.AVATAR, "photo.png", k -> false));
    }

    @Test
    void buildObjectKey_withPrefix() {
        String key = SysUserOssPathBuilder.buildObjectKey(
            "prod", "000000", "2026/07", 1L, UserOssCategory.ID_DOC, "id.pdf", k -> false);
        assertEquals("prod/users/000000/2026/07/1/证件/id.pdf", key);
    }

    @Test
    void buildObjectKey_nullCategory_usesOtherFolder() {
        String key = SysUserOssPathBuilder.buildObjectKey(
            "", "000000", "2026/07", 1L, null, "doc.pdf", k -> false);
        assertEquals("users/000000/2026/07/1/其他/doc.pdf", key);
    }

    @Test
    void allocateFileName_addsSuffixOnConflict() {
        Predicate<String> exists = Set.of(
            "users/000000/2026/07/1/头像/avatar.png",
            "users/000000/2026/07/1/头像/avatar(1).png"
        )::contains;
        String key = SysUserOssPathBuilder.buildObjectKey(
            "", "000000", "2026/07", 1L, UserOssCategory.AVATAR, "avatar.png", exists);
        assertEquals("users/000000/2026/07/1/头像/avatar(2).png", key);
    }

    @Test
    void resolveYm_usesAsiaShanghai() {
        Date date = Date.from(LocalDate.of(2026, 7, 15).atStartOfDay(ZoneId.of("Asia/Shanghai")).toInstant());
        assertEquals("2026/07", SysUserOssPathBuilder.resolveYm(date));
    }

    @Test
    void sanitizeFileName_stripsPathAndIllegalChars() {
        assertEquals("evil_name_.pdf",
            SysUserOssPathBuilder.sanitizeFileName("../evil:name?.pdf"));
    }

    @Test
    void buildObjectKey_sanitizesFileNameInPath() {
        String key = SysUserOssPathBuilder.buildObjectKey(
            "", "000000", "2026/07", 1L, UserOssCategory.OTHER, "../evil:name?.pdf", k -> false);
        assertEquals("users/000000/2026/07/1/其他/evil_name_.pdf", key);
    }
}
