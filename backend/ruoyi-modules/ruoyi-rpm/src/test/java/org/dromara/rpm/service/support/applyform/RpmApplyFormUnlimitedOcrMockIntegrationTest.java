package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.service.support.applyform.ocr.unlimited.RpmApplyFormUnlimitedOcrClient;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Java↔Mock vLLM 全链路集成测试（无需 GPU）。
 * <p>前置：python script/shell/rpm_unlimited_ocr_mock.py --port 10000
 * <p>验证：UnlimitedOcrTextExtractor → Mock HTTP → Markdown 适配 → PdfBoxParser → 解析 VO
 */
@Tag("dev")
class RpmApplyFormUnlimitedOcrMockIntegrationTest {

    private static final String MOCK_URL = "http://127.0.0.1:10000";

    @Test
    void unlimitedOcr_mockFullPipeline_shouldParseVo() throws Exception {
        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.setOcrEnabled(true);
        props.setOcrEngine("unlimited");
        props.getOcrUnlimited().setEnabled(true);
        props.getOcrUnlimited().setBaseUrl(MOCK_URL);
        props.getOcrUnlimited().setPdfDpi(150);
        props.getOcrUnlimited().setMaxPages(3);
        props.getOcrUnlimited().setRequestTimeoutMs(60000);

        RpmApplyFormUnlimitedOcrClient client = new RpmApplyFormUnlimitedOcrClient(props);
        Assumptions.assumeTrue(client.isHealthy(), "skip: mock vLLM not running at " + MOCK_URL);

        RpmApplyFormUnlimitedOcrTextExtractor extractor = new RpmApplyFormUnlimitedOcrTextExtractor(props, client);
        Assumptions.assumeTrue(extractor.isAvailable(), "skip: Unlimited extractor not available");

        byte[] pdfBytes = createMinimalPdf();
        String ocrText = extractor.extractFromPdf(pdfBytes, OcrExtractOptions.empty());
        assertTrue(ocrText.contains("项目名称") || ocrText.contains("申报"),
            "OCR text should contain project fields, got: " + ocrText.substring(0, Math.min(80, ocrText.length())));

        String rawMarkdown = RpmApplyFormUnlimitedOcrTextExtractorHolder.pollLastRawMarkdown();
        assertNotNull(rawMarkdown, "raw markdown should be captured");

        java.util.List<org.dromara.rpm.domain.bo.RpmProjectMemberBo> members =
            RpmApplyFormMarkdownMemberExtractor.extractMembers(rawMarkdown);
        assertTrue(members.size() >= 3, "should extract >=3 members from mock table, got " + members.size());

        RpmApplyFormOcrTextPipeline pipeline = new RpmApplyFormOcrTextPipeline(props);
        RpmApplyFormPdfBoxParser parser = new RpmApplyFormPdfBoxParser(extractor, pipeline);
        RpmApplyFormParseVo vo = parser.parse(new ByteArrayInputStream(pdfBytes),
            ParseOptions.defaults().setEnableOcr(true));

        assertNotNull(vo);
        assertTrue(vo.getOcrEngine() == null || "unlimited".equals(vo.getOcrEngine()),
            "ocrEngine should be unlimited or null, got: " + vo.getOcrEngine());
        System.out.println("[MOCK INTEGRATION] templateName=" + vo.getTemplateName());
        System.out.println("[MOCK INTEGRATION] members=" + (vo.getMemberList() == null ? 0 : vo.getMemberList().size()));
        System.out.println("[MOCK INTEGRATION] parseNotes=" + vo.getParseNotes());
    }

    private byte[] createMinimalPdf() throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(out);
            return out.toByteArray();
        }
    }
}
