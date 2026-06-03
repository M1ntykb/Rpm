package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormSectionBoundaryInspectTest {

    @Test
    void parseSampleDocx_progressTargetInnovation_shouldNotBleedIntoNextSections() throws Exception {
        Path docx = Path.of(System.getenv("TEMP"), "rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            return;
        }
        RpmApplyFormParseVo vo = new RpmApplyFormDocxParser().parseBytes(Files.readAllBytes(docx));

        assertNotNull(vo.getProgressPlan());
        assertNotNull(vo.getExpectedTarget());
        assertNotNull(vo.getInnovationPoints());

        assertFalse(vo.getProgressPlan().contains("研究目标"), "progressPlan bleeds into 研究目标");
        assertFalse(vo.getProgressPlan().contains("主要研究开发内容"), "progressPlan bleeds");
        assertFalse(vo.getProgressPlan().contains("项目创新点"), "progressPlan bleeds into 创新点");

        assertFalse(vo.getExpectedTarget().contains("主要研究开发内容"), "expectedTarget bleeds");
        assertFalse(vo.getExpectedTarget().contains("项目创新点"), "expectedTarget bleeds into 创新点");

        assertFalse(vo.getInnovationPoints().contains("研究方法和工艺技术路线"), "innovationPoints bleeds");
        assertFalse(vo.getInnovationPoints().contains("预期的经济、社会效益"), "innovationPoints bleeds");
        assertFalse(vo.getInnovationPoints().contains("项目组主要成员"), "innovationPoints bleeds into 成员");

        assertTrue(vo.getProgressPlan().length() < 800, "progressPlan too long: " + vo.getProgressPlan().length());
        assertTrue(vo.getExpectedTarget().length() < 800, "expectedTarget too long: " + vo.getExpectedTarget().length());
        assertTrue(vo.getInnovationPoints().length() < 1200, "innovationPoints too long: " + vo.getInnovationPoints().length());
    }
}
