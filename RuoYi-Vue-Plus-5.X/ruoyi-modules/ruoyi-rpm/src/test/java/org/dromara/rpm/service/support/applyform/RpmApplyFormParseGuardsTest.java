package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.system.domain.vo.SysOssVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
class RpmApplyFormParseGuardsTest {

    @Test
    void assertOssInProjectApplyAttachments_whenBound_shouldPass() {
        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        project.setApplyAttachmentOssIds("100,200");
        assertDoesNotThrow(() -> RpmApplyFormParseGuards.assertOssInProjectApplyAttachments(project, 200L));
    }

    @Test
    void assertOssInProjectApplyAttachments_whenNotBound_shouldThrow() {
        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        project.setApplyAttachmentOssIds("100");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> RpmApplyFormParseGuards.assertOssInProjectApplyAttachments(project, 999L));
        assertEquals("所选附件不属于本项目申报附件，无法识别", ex.getMessage());
    }

    @Test
    void assertOssInProjectApplyAttachments_whenEmptyList_shouldThrow() {
        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        ServiceException ex = assertThrows(ServiceException.class,
            () -> RpmApplyFormParseGuards.assertOssInProjectApplyAttachments(project, 100L));
        assertEquals("请先将申报表附件登记到项目后再识别", ex.getMessage());
    }

    @Test
    void assertParseFileSize_whenOver50Mb_shouldThrow() {
        SysOssVo oss = new SysOssVo();
        oss.setOssId(1L);
        oss.setExt1("{\"fileSize\":" + (RpmApplyFormParseGuards.PARSE_MAX_FILE_SIZE_BYTES + 1) + "}");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> RpmApplyFormParseGuards.assertParseFileSize(oss));
        assertEquals("申报表文件过大(>50MB)，请拆分 PDF 或改用手工录入", ex.getMessage());
    }
}
