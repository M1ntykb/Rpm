package org.dromara.rpm.service.support.oss;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.system.domain.vo.SysOssVo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RpmOssBelongGuardsTest {

    @Test
    void assertOssBelongsToProject_whenStorageDirMatches_shouldPass() {
        RpmProject project = new RpmProject();
        project.setProjectId(2058808855381372929L);
        project.setOssStorageDir("2058808855381372929_科研项目管理系统");
        SysOssVo oss = new SysOssVo();
        oss.setFileName("rpm/2026/02/2058808855381372929_科研项目管理系统/申报表/a.docx");
        assertDoesNotThrow(() -> RpmOssBelongGuards.assertOssBelongsToProject(project, oss));
    }

    @Test
    void assertOssBelongsToProject_whenOtherProject_shouldThrow() {
        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        project.setOssStorageDir("1_demo");
        SysOssVo oss = new SysOssVo();
        oss.setFileName("rpm/2026/02/999_other/合同/a.pdf");
        assertThrows(ServiceException.class, () -> RpmOssBelongGuards.assertOssBelongsToProject(project, oss));
    }
}
