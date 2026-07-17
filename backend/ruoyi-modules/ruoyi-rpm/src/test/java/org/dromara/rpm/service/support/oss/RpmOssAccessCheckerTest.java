package org.dromara.rpm.service.support.oss;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RpmOssAccessCheckerTest {

    @Test
    void extractProjectId_fromStoragePath() {
        assertEquals(2058808855381372929L,
            RpmOssAccessChecker.extractProjectId(
                "rpm/2026/02/2058808855381372929_科研项目管理系统/申报表/a.docx"));
    }

    @Test
    void extractProjectId_fromPrefixedPath() {
        assertEquals(510001L,
            RpmOssAccessChecker.extractProjectId(
                "cxzx/rpm/2026/03/510001_li-resource/合同/b.pdf"));
    }

    @Test
    void extractProjectId_whenLegacyFlatKey_shouldNull() {
        assertNull(RpmOssAccessChecker.extractProjectId("2026/05/26/b7be8724ba1b4db08b070b8710ba8af9.docx"));
    }
}
