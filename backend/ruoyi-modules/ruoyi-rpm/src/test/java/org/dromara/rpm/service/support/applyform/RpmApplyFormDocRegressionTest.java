package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * .doc 申报表识别回归：华北样表 + Kanuka 单行同格样表。
 */
@Tag("dev")
class RpmApplyFormDocRegressionTest {

    private static Path kanukaDoc() {
        return RpmApplyFormTestPaths.tempFile("rpm_kanuka_sample.doc");
    }

    private static Path applySampleDoc() {
        String temp = System.getenv("TEMP");
        if (temp != null) {
            Path p = Path.of(temp, "rpm_apply_sample.doc");
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        Path cp = Path.of("src/test/resources/rpm/applyform/科研项目申报表-科研项目管理系统.doc");
        if (Files.isRegularFile(cp)) {
            return cp;
        }
        return null;
    }

    @Test
    void parseKanukaDoc_allBodySections_shouldNotCrossContaminate() throws Exception {
        Path doc = kanukaDoc();
        if (!Files.exists(doc)) {
            return;
        }
        RpmApplyFormParseVo vo = new RpmApplyFormDocParser().parseBytes(Files.readAllBytes(doc));

        assertNotNull(vo.getBackgroundNecessity());
        assertTrue(vo.getBackgroundNecessity().length() > 20);

        assertNotNull(vo.getProgressPlan());
        assertTrue(vo.getProgressPlan().contains("2023年9月"), "progress=" + vo.getProgressPlan());
        assertTrue(vo.getProgressPlan().contains("结题") || vo.getProgressPlan().contains("科研"));
        assertFalse(vo.getProgressPlan().contains("通过本科研项目"));

        assertNotNull(vo.getExpectedTarget());
        assertTrue(vo.getExpectedTarget().contains("通过本科研项目"));
        assertFalse(vo.getExpectedTarget().contains("根据项目设定的目标任务"));

        assertNotNull(vo.getResearchSummary());
        assertTrue(vo.getResearchSummary().contains("根据项目设定的目标任务"));
        assertNotEquals(vo.getExpectedTarget(), vo.getResearchSummary());

        assertNotNull(vo.getInnovationPoints());
        assertTrue(vo.getInnovationPoints().contains("创新") || vo.getInnovationPoints().contains("kanuka"));
        assertFalse(vo.getInnovationPoints().contains("技术路线如下"));

        assertNotNull(vo.getTechnicalRoute());
        assertFalse(vo.getTechnicalRoute().contains("项目组主要成员"));

        assertTrue(vo.getRecognizedFields().get("progressPlan"));
        assertTrue(vo.getRecognizedFields().get("expectedTarget"));
        assertTrue(vo.getRecognizedFields().get("researchSummary"));
        assertTrue(vo.getRecognizedFields().get("innovationPoints"));
    }

    @Test
    void parseKanukaDoc_singleCellRow_shouldPreferTableContent() {
        String cell = """
            项目进度安排： 2023年9月-11月，主要任务是：搜集文献；2024年3月-4月，完成结题报告。
            研究目标（简述总体目标、可取得的具体成果形态和能否形成的知识产权情况）：通过本科研项目1、查明矿区内锂的矿化分布规律。
            """;
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        RpmApplyFormTemplateParser.tryFillSectionFromSingleCellRow(vo, cell);
        assertNotNull(vo.getProgressPlan());
        assertTrue(vo.getProgressPlan().contains("2023年9月"));
        assertFalse(vo.getProgressPlan().contains("通过本科研项目"));
    }

    @Test
    void parseApplySampleDoc_whenPresent_shouldRecognizeTemplate() throws Exception {
        Path doc = applySampleDoc();
        if (doc == null) {
            return;
        }
        RpmApplyFormParseVo vo = new RpmApplyFormDocParser().parseBytes(Files.readAllBytes(doc));
        assertNotNull(vo.getTemplateName());
        assertTrue(vo.getTemplateName().contains("doc"));
        assertTrue(vo.getRecognizedFields().get("backgroundNecessity")
            || vo.getRecognizedFields().get("projectName"));
    }
}
