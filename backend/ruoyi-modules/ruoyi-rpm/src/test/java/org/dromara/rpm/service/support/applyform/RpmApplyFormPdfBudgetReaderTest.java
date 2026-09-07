package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PDF 文本层预算表应与 DOCX 表格结构识别结果一致（华北有色样表）。
 */
@Tag("dev")
class RpmApplyFormPdfBudgetReaderTest {

    @Test
    void parseSamplePdf_shouldMatchDocxBudgetLines() throws Exception {
        Path docx = RpmApplyFormTestPaths.tempFile("rpm_apply_sample.docx");
        Path pdf = RpmApplyFormTestPaths.tempFile("test-download.pdf");
        if (!Files.exists(docx) || !Files.exists(pdf)) {
            return;
        }

        List<RpmApplyFormBudgetLineBo> docxLines = RpmApplyFormDocxBudgetReader.parse(Files.readAllBytes(docx));
        assertTrue(RpmApplyFormBudgetParser.hasRecognizedAmounts(docxLines));

        String raw;
        try (PDDocument document = Loader.loadPDF(Files.readAllBytes(pdf))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            raw = stripper.getText(document);
        }
        List<RpmApplyFormBudgetLineBo> pdfLines = RpmApplyFormPdfBudgetReader.parse(raw);
        assertTrue(RpmApplyFormBudgetParser.hasRecognizedAmounts(pdfLines));

        Map<String, RpmApplyFormBudgetLineBo> pdfByCode = pdfLines.stream()
            .collect(Collectors.toMap(RpmApplyFormBudgetLineBo::getSubjectCode, Function.identity(), (a, b) -> a));

        long pdfNonZero = pdfLines.stream()
            .filter(l -> l.getAmountWan() != null && l.getAmountWan().compareTo(BigDecimal.ZERO) > 0)
            .count();
        assertTrue(pdfNonZero <= 5, "pdf budget should not flood with spurious amounts, got " + pdfNonZero);

        assertAmount(pdfByCode.get("D17"), "2.8");
        assertAmount(pdfByCode.get("D18"), "0.3");
        assertAmount(pdfByCode.get("D16"), "3.1");
    }

    private static void assertAmount(RpmApplyFormBudgetLineBo line, String expected) {
        assertNotNull(line, "missing budget line");
        assertEquals(0, new BigDecimal(expected).compareTo(line.getAmountWan()), line.getSubjectCode());
    }
}
