package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmWorkflowBizExtSupportTest {

    private static final Clock FIXED = Clock.fixed(Instant.parse("2026-09-21T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void apply_usesProjectNoAndTitle() {
        RpmProject project = new RpmProject();
        project.setProjectId(88L);
        project.setProjectNo("KY-2026-001");
        project.setProjectName("华北有色某勘察项目");
        StartProcessDTO dto = new StartProcessDTO();
        RpmWorkflowBizExtSupport.apply(dto, project, "rpm_project_upgrade", null, FIXED);
        assertEquals("华北有色某勘察项目 · 升类申报", dto.getBizExt().getBusinessTitle());
        assertEquals("KY-2026-001", dto.getBizExt().getBusinessCode());
    }

    @Test
    void apply_generatesStableCodeWhenNoProjectNo() {
        RpmProject project = new RpmProject();
        project.setProjectId(123456L);
        project.setProjectName("无号项目");
        StartProcessDTO dto = new StartProcessDTO();
        RpmWorkflowBizExtSupport.apply(dto, project, "rpm_project_change", "预算调整", FIXED);
        assertEquals("无号项目 · 字段变更 · 预算调整", dto.getBizExt().getBusinessTitle());
        assertEquals("KY-BG-20260921-3456", dto.getBizExt().getBusinessCode());
        assertTrue(!dto.getBizExt().getBusinessCode().matches("^\\d{13,}$"));
    }
}
