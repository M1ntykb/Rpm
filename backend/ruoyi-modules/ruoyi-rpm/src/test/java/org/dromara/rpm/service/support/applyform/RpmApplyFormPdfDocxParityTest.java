package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 华北有色申报表：PDF 文本层成员表应与 DOCX 表格结构识别结果一致。
 */
@Tag("dev")
class RpmApplyFormPdfDocxParityTest {

    @Test
    void pdfTextLayerMembers_shouldMatchDocxTableStructure() throws Exception {
        Path docx = RpmApplyFormTestPaths.tempFile("rpm_apply_sample.docx");
        Path pdf = RpmApplyFormTestPaths.tempFile("test-download.pdf");
        if (!Files.exists(docx) || !Files.exists(pdf)) {
            return;
        }

        List<RpmProjectMemberBo> docxMembers = RpmApplyFormDocxStructureReader.parseMembers(Files.readAllBytes(docx));
        assertEquals(8, docxMembers.size());

        String raw;
        try (PDDocument document = Loader.loadPDF(Files.readAllBytes(pdf))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            raw = stripper.getText(document);
        }
        String block = RpmApplyFormPdfTextNormalizer.extractMemberBlock(raw);
        List<RpmProjectMemberBo> pdfMembers = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        assertEquals(8, pdfMembers.size());

        Map<String, RpmProjectMemberBo> pdfByName = pdfMembers.stream()
            .collect(Collectors.toMap(RpmProjectMemberBo::getName, Function.identity(), (a, b) -> a));

        for (RpmProjectMemberBo expected : docxMembers) {
            RpmProjectMemberBo actual = pdfByName.get(expected.getName());
            assertNotNull(actual, "missing member " + expected.getName());
            assertField(expected.getName(), "education", expected.getEducation(), actual.getEducation());
            assertField(expected.getName(), "major", expected.getMajor(), actual.getMajor());
            assertField(expected.getName(), "title", expected.getTitle(), actual.getTitle());
            assertField(expected.getName(), "position", expected.getPosition(), actual.getPosition());
            assertRole(expected.getName(), expected.getProjectRole(), actual.getProjectRole());
        }
    }

    private static void assertRole(String name, String expected, String actual) {
        String normExpected = normalizeRole(expected);
        String normActual = normalizeRole(actual);
        assertEquals(normExpected, normActual, "role for " + name);
    }

    private static String normalizeRole(String role) {
        if ("项目负责".equals(role) || "项目负责人".equals(role)) {
            return "项目总负责";
        }
        return role;
    }

    private static void assertField(String name, String field, String expected, String actual) {
        assertEquals(blankToEmpty(expected), blankToEmpty(actual), field + " for " + name);
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
