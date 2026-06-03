package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormBackgroundNecessityParseTest {

    @Test
    void parse_withoutColonAfterLabelSuffix_shouldExtractBackground() {
        String text = """
            填报单位：技术创新中心 2026年2月26日项目名称科研项目管理系统项目负责人袁恺擘
            项目研究的主要目的、意义和必要性（简要叙述）传统科研课题管理依赖线下纸质申报，效率低。
            项目研究工作基础及条件（简述）：已有系统分析基础。
            """;
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertNotNull(vo.getBackgroundNecessity());
        assertTrue(vo.getBackgroundNecessity().contains("传统科研"));
        assertTrue(vo.getRecognizedFields().get("backgroundNecessity"));
    }

    @Test
    void parse_twoColumnTableRow_shouldExtractBackgroundFromValueCell() {
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        RpmApplyFormTemplateParser.tryFillSectionFromLabelValue(vo,
            "项目研究的主要目的、意义和必要性（简要叙述）",
            "传统科研课题管理依赖线下纸质申报，效率低。");
        assertNotNull(vo.getBackgroundNecessity());
        assertTrue(vo.getBackgroundNecessity().contains("传统科研"));
    }

    @Test
    void parseSampleDocx_shouldExtractBackgroundNecessity() throws Exception {
        Path docx = Path.of(System.getenv("TEMP"), "rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            return;
        }
        String text = RpmApplyFormDocxTextExtractor.extractText(Files.readAllBytes(docx));
        int idx = text.indexOf("主要目的");
        if (idx >= 0) {
            System.out.println("SNIPPET=" + text.substring(Math.max(0, idx - 10), Math.min(text.length(), idx + 120)));
        }
        RpmApplyFormParseVo vo = new RpmApplyFormDocxParser().parseBytes(Files.readAllBytes(docx));
        assertNotNull(vo.getBackgroundNecessity(), "background empty, notes=" + vo.getParseNotes());
        assertTrue(vo.getBackgroundNecessity().length() > 20);
        assertTrue(vo.getRecognizedFields().get("backgroundNecessity"));
    }
}
