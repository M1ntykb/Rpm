package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormSectionBoundaryTest {

    @Test
    void parse_mergedBodyWithoutEndMarker_shouldStopAtNextSectionHeader() {
        String progressBody = "2026年1-3月完成野外采样与镜下鉴定工作。";
        String targetBody = "查明锂矿化特征并建立成因模式。";
        String summaryBody = "开展岩石学、矿物学与地球化学研究。";
        String innovationBody = "创新点：建立锂矿化分带模型。关键技术：微区原位分析。";
        String routeBody = "技术路线：样品采集-测试-建模。";
        String text = """
            项目进度安排（简要叙述）：%s
            研究目标（简述）：%s
            主要研究开发内容（简要叙述）：%s
            项目创新点及拟解决的关键技术问题（简述）：%s
            研究方法和工艺技术路线（简要叙述）：%s
            预期的经济、社会效益分析及成果应用、产业化衔接情况（简要叙述）：预计效益良好。
            """.formatted(progressBody, targetBody, summaryBody, innovationBody, routeBody);

        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);

        assertEquals(progressBody, vo.getProgressPlan());
        assertEquals(targetBody, vo.getExpectedTarget());
        assertEquals(innovationBody, vo.getInnovationPoints());
        assertFalse(vo.getProgressPlan().contains("研究目标"));
        assertFalse(vo.getExpectedTarget().contains("主要研究开发内容"));
        assertFalse(vo.getInnovationPoints().contains("研究方法和工艺技术路线"));
    }

    @Test
    void tryFillSectionFromLabelValue_shouldTrimTrailingSections() {
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        String value = """
            2026年1-3月完成野外工作。研究目标（简述）：查明锂矿化特征。
            主要研究开发内容（简要叙述）：开展岩石学研究。
            """;
        RpmApplyFormTemplateParser.tryFillSectionFromLabelValue(vo, "项目进度安排（简要叙述）", value);

        assertNotNull(vo.getProgressPlan());
        assertTrue(vo.getProgressPlan().contains("野外工作"));
        assertFalse(vo.getProgressPlan().contains("研究目标"));
    }

    @Test
    void tryFillSectionFromMergedCell_shouldNotCaptureFollowingSections() {
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        String cell = """
            项目创新点及拟解决的关键技术问题（简述）：创新点：锂矿分带模型。
            研究方法和工艺技术路线（简要叙述）：样品采集与测试。
            预期的经济、社会效益分析及成果应用、产业化衔接情况（简要叙述）：效益良好。
            """;
        RpmApplyFormTemplateParser.tryFillSectionFromMergedCell(vo, cell);

        assertNotNull(vo.getInnovationPoints());
        assertTrue(vo.getInnovationPoints().contains("锂矿分带"));
        assertFalse(vo.getInnovationPoints().contains("研究方法和工艺技术路线"));
        assertFalse(vo.getInnovationPoints().contains("预期的经济"));
    }

    @Test
    void refreshSectionBoundaries_shouldFixOverfilledFields() {
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        vo.setProgressPlan("进度正文。研究目标（简述）：目标正文。主要研究开发内容（简要叙述）：后续全部内容");
        vo.setExpectedTarget("目标正文。主要研究开发内容（简要叙述）：后续内容");
        vo.setInnovationPoints("创新正文。研究方法和工艺技术路线（简要叙述）：路线正文");

        RpmApplyFormTemplateParser.refreshSectionBoundaries(vo);

        assertEquals("进度正文。", vo.getProgressPlan());
        assertEquals("目标正文。", vo.getExpectedTarget());
        assertEquals("创新正文。", vo.getInnovationPoints());
    }

    @Test
    void resolveContentStart_colonBeforeNextSectionParen_shouldNotSkipToNextSection() {
        String text = """
            项目进度安排：2023年9月-11月，主要任务是：搜集文献；2024年3月-4月，完成结题报告。
            研究目标（简述总体目标、可取得的具体成果形态和能否形成的知识产权情况）：通过本科研项目1、查明矿区内锂的矿化分布规律。
            主要研究开发内容（简要叙述）：根据项目设定的目标任务，拟开展以下主要研究工作。
            """;
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertNotNull(vo.getProgressPlan());
        assertTrue(vo.getProgressPlan().contains("2023年9月"));
        assertTrue(vo.getProgressPlan().contains("结题报告"));
        assertFalse(vo.getProgressPlan().contains("通过本科研项目"));
        assertNotNull(vo.getExpectedTarget());
        assertTrue(vo.getExpectedTarget().contains("通过本科研项目"));
        assertFalse(vo.getExpectedTarget().contains("根据项目设定"));
        assertNotNull(vo.getResearchSummary());
        assertTrue(vo.getResearchSummary().contains("根据项目设定"));
    }

    @Test
    void parseKanukaSampleDoc_shouldMapEachSectionCorrectly() throws Exception {
        Path doc = Path.of(System.getenv("TEMP"), "rpm_kanuka_sample.doc");
        if (!Files.exists(doc)) {
            return;
        }
        RpmApplyFormParseVo vo = new RpmApplyFormDocParser().parseBytes(Files.readAllBytes(doc));
        assertNotNull(vo.getProgressPlan());
        assertTrue(vo.getProgressPlan().contains("2023年9月"), "progress=" + vo.getProgressPlan());
        assertFalse(vo.getProgressPlan().contains("通过本科研项目"));
        assertNotNull(vo.getExpectedTarget());
        assertTrue(vo.getExpectedTarget().contains("通过本科研项目"));
        assertFalse(vo.getExpectedTarget().contains("根据项目设定的目标任务"));
        assertNotNull(vo.getResearchSummary());
        assertTrue(vo.getResearchSummary().contains("根据项目设定的目标任务"));
        assertNotEquals(vo.getExpectedTarget(), vo.getResearchSummary());
        assertNotNull(vo.getInnovationPoints());
        assertTrue(vo.getInnovationPoints().contains("项目创新点") || vo.getInnovationPoints().contains("kanuka"));
        assertFalse(vo.getInnovationPoints().contains("技术路线如下"));
    }
}
