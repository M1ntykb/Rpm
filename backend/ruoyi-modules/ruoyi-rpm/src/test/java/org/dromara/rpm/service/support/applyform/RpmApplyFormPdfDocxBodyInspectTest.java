package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

@Tag("dev")
class RpmApplyFormPdfDocxBodyInspectTest {

    @Test
    void dumpWeakBodyFields() throws Exception {
        Path docx = Path.of(System.getenv("TEMP"), "rpm_apply_sample.docx");
        Path pdf = Path.of(System.getenv("TEMP"), "test-download.pdf");
        if (!Files.exists(docx) || !Files.exists(pdf)) {
            return;
        }
        String docxText = RpmApplyFormDocxTextExtractor.extractText(Files.readAllBytes(docx));
        RpmApplyFormParseVo docxVo = RpmApplyFormTemplateParser.parse(docxText);

        String rawPdf;
        try (PDDocument document = Loader.loadPDF(Files.readAllBytes(pdf))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            rawPdf = stripper.getText(document);
        }
        RpmApplyFormParseVo pdfVo = RpmApplyFormTemplateParser.parse(RpmApplyFormPdfTextNormalizer.forTemplate(rawPdf));

        for (String field : new String[] { "researchFoundation", "innovationPoints", "expectedBenefits" }) {
            System.out.println("=== " + field + " DOCX ===");
            System.out.println(get(docxVo, field));
            System.out.println("=== " + field + " PDF ===");
            System.out.println(get(pdfVo, field));
        }
        int idx = rawPdf.indexOf("预期的经济");
        if (idx >= 0) {
            System.out.println("=== PDF raw around expectedBenefits ===");
            System.out.println(rawPdf.substring(idx, Math.min(rawPdf.length(), idx + 500)).replace("\r", "\\r").replace("\n", "\\n"));
        }
    }

    private static String get(RpmApplyFormParseVo vo, String field) {
        return switch (field) {
            case "researchFoundation" -> vo.getResearchFoundation();
            case "innovationPoints" -> vo.getInnovationPoints();
            case "expectedBenefits" -> vo.getExpectedBenefits();
            default -> "";
        };
    }
}
