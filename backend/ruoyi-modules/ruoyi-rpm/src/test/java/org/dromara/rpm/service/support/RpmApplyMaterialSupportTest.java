package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyMaterialSupportTest {
    @Mock private RpmProjectDocTypeMapper docTypeMapper;
    @Mock private RpmProjectFileMapper fileMapper;
    @InjectMocks private RpmApplyMaterialSupport support;

    @Test
    void applicationAttachmentUsesSavedProjectAttachmentWithoutFileQuery() {
        RpmProject project = project();
        assertFalse(support.hasMaterial(project, "APPLY_FORM"));
        project.setApplyAttachmentOssIds("1234567890123456789");
        assertTrue(support.hasMaterial(project, "APPLY_FORM"));
        verifyNoInteractions(docTypeMapper, fileMapper);
    }

    @Test
    void formalPreviewReportsMissingAttachmentAndAllMissingTypeConfigurations() {
        when(docTypeMapper.selectList(any())).thenReturn(List.of());
        var issues = support.formalFailures(project());
        assertEquals(3, issues.size());
        assertEquals("material:APPLY_FORM", issues.get(0).get("fieldCode"));
        assertEquals("material:TASK_BOOK", issues.get(1).get("fieldCode"));
        assertEquals("material:IMPLEMENTATION_PLAN", issues.get(2).get("fieldCode"));
    }

    @Test
    void configuredTypeWithoutProjectFileStillFailsRequirement() {
        RpmProjectDocType type = new RpmProjectDocType();
        type.setDocTypeId(8L);
        when(docTypeMapper.selectList(any())).thenReturn(List.of(type));
        when(fileMapper.selectCount(any())).thenReturn(0L);
        assertFalse(support.hasMaterial(project(), "TASK_BOOK"));
    }

    private RpmProject project() {
        RpmProject project = new RpmProject();
        project.setProjectId(3L);
        project.setTenantId("000000");
        return project;
    }
}
