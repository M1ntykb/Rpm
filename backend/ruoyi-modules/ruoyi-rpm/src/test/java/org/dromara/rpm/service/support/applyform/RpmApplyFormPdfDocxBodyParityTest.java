package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 正文 8 段：PDF 文本层与 DOCX 提取结果相似度（华北有色样表）。
 */
class RpmApplyFormPdfDocxBodyParityTest {

    private static final List<String> BODY_FIELDS = List.of(
        "backgroundNecessity", "researchFoundation", "progressPlan", "expectedTarget",
        "researchSummary", "innovationPoints", "technicalRoute", "expectedBenefits"
    );

    private static final Pattern WS = Pattern.compile("\\s+");

    @Test
    void pdfBodySections_shouldBeMostlyConsistentWithDocx() throws Exception {
        Path docx = RpmApplyFormTestPaths.tempFile("rpm_apply_sample.docx");
        Path pdf = RpmApplyFormTestPaths.tempFile("test-download.pdf");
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
        String normalized = RpmApplyFormPdfTextNormalizer.forTemplate(rawPdf);
        RpmApplyFormParseVo pdfVo = RpmApplyFormTemplateParser.parse(normalized);

        for (String field : BODY_FIELDS) {
            String d = norm(getField(docxVo, field));
            String p = norm(getField(pdfVo, field));
            assertTrue(p.length() >= 10, field + " pdf too short: " + p.length());
            double ratio = similarity(d, p);
            if ("expectedBenefits".equals(field) || "researchFoundation".equals(field) || "innovationPoints".equals(field)) {
                assertTrue(ratio >= 0.65, field + " similarity " + ratio + " below 0.65");
            } else {
                assertTrue(ratio >= 0.80, field + " similarity " + ratio + " below 0.80");
            }
        }
    }

    private static String getField(RpmApplyFormParseVo vo, String field) {
        return switch (field) {
            case "backgroundNecessity" -> vo.getBackgroundNecessity();
            case "researchFoundation" -> vo.getResearchFoundation();
            case "progressPlan" -> vo.getProgressPlan();
            case "expectedTarget" -> vo.getExpectedTarget();
            case "researchSummary" -> vo.getResearchSummary();
            case "innovationPoints" -> vo.getInnovationPoints();
            case "technicalRoute" -> vo.getTechnicalRoute();
            case "expectedBenefits" -> vo.getExpectedBenefits();
            default -> "";
        };
    }

    private static String norm(String s) {
        if (s == null) {
            return "";
        }
        return WS.matcher(s.trim()).replaceAll("");
    }

    private static double similarity(String a, String b) {
        if (a.isEmpty() && b.isEmpty()) {
            return 1.0;
        }
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        int max = Math.max(a.length(), b.length());
        int common = 0;
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                } else {
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                }
                common = Math.max(common, dp[i][j]);
            }
        }
        int lcs = dp[a.length()][b.length()];
        return (double) lcs / max;
    }
}
