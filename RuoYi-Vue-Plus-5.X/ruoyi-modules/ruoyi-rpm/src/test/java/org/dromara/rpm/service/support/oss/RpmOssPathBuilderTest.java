package org.dromara.rpm.service.support.oss;

import org.dromara.rpm.enums.OssStorageZone;
import org.dromara.rpm.enums.RpmOssCategory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

@Tag("dev")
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

    @Test
    void buildObjectKey_nullCategory_usesOtherFolder() {
        String key = RpmOssPathBuilder.buildObjectKey(
            "", "2026/07", "1_demo", null, "doc.pdf", k -> false);
        assertEquals("rpm/2026/07/1_demo/其他/doc.pdf", key);
    }

    @Test
    void sanitizeFileName_stripsPathAndIllegalChars() {
        assertEquals("evil_name_.pdf",
            RpmOssPathBuilder.sanitizeFileName("../evil:name?.pdf"));
    }

    @Test
    void buildObjectKey_sanitizesFileNameInPath() {
        String key = RpmOssPathBuilder.buildObjectKey(
            "", "2026/07", "1_demo", RpmOssCategory.OTHER, "../evil:name?.pdf", k -> false);
        assertEquals("rpm/2026/07/1_demo/其他/evil_name_.pdf", key);
    }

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

    private static Date date(int y, int m, int d) {
        return Date.from(LocalDate.of(y, m, d).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
