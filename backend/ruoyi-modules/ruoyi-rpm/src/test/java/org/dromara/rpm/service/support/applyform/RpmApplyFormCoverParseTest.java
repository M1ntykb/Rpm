package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormCoverParseTest {

    @Test
    void parseInlineText_projectNameContainingXiangMu_shouldExtract() {
        String text = """
            填报单位：技术创新中心 2026年2月26日
            项目名称科研项目管理系统项目负责人袁恺擘项目总经费（万元）3.1申请经费（万元）3.1计划起止时间2026.01-2026.7
            """;
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertEquals("科研项目管理系统", vo.getProjectName());
        assertEquals("袁恺擘", vo.getLeaderName());
        assertTrue(vo.getRecognizedFields().get("projectName"));
    }

    @Test
    void parseSampleDocx_shouldExtractProjectName() throws Exception {
        Path docx = RpmApplyFormTestPaths.tempFile("rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            return;
        }
        RpmApplyFormDocxParser parser = new RpmApplyFormDocxParser();
        RpmApplyFormParseVo vo = parser.parseBytes(Files.readAllBytes(docx));
        assertNotNull(vo.getProjectName());
        assertFalse(vo.getProjectName().isBlank());
        assertEquals("科研项目管理系统", vo.getProjectName());
        assertTrue(vo.getRecognizedFields().get("projectName"));
    }
}
