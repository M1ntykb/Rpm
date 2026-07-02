package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 扫描 PDF → Tesseract OCR → 申报表解析（需 tessdata + 可选从 OSS 下载样例 PDF）。
 */
@Tag("dev")
class RpmApplyFormOcrIntegrationTest {

    private static final int MIN_OCR_MEMBERS = 7;
    private static final int MIN_OCR_RECOGNIZED_FIELDS = 8;

    private static final long SAMPLE_PDF_OSS_ID = 2058835477618741250L;

    @Test
    void scannedPdfOcrParse_endToEnd() throws Exception {
        byte[] sourcePdf = loadSamplePdfBytes();
        Assumptions.assumeTrue(sourcePdf != null && sourcePdf.length > 1000, "skip: no sample PDF bytes");

        byte[] scanned = RpmApplyFormScannedPdfFactory.toImageOnlyPdf(sourcePdf, 150f);
        assertTrue(RpmApplyFormScannedPdfFactory.hasNoTextLayer(scanned), "fixture should have no text layer");

        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.setOcrEnabled(true);
        props.getOcrTesseract().setEnabled(true);
        props.getOcrTesseract().setDatapath("auto");
        props.getOcrTesseract().setDpi(150);
        props.getOcrTesseract().setMaxPages(10);
        props.getOcrTesseract().setMemberRegionEnabled(true);
        props.getOcrTesseract().setMemberRegionDpi(500);
        props.getOcrTesseract().setMemberRegionPage(3);
        props.getOcrTesseract().setMemberRegionTopRatio(0.38f);
        props.getOcrTesseract().setMemberRegionBottomRatio(0.96f);

        RpmApplyFormTesseractOcrTextExtractor ocr = new RpmApplyFormTesseractOcrTextExtractor(props);
        Assumptions.assumeTrue(ocr.isAvailable(), "skip: Tesseract/tessdata not available");

        RpmApplyFormPdfBoxParser parser = new RpmApplyFormPdfBoxParser(ocr, new RpmApplyFormOcrTextPipeline(props));
        RpmApplyFormParseVo vo = parser.parse(new ByteArrayInputStream(scanned),
            ParseOptions.defaults().setEnableOcr(true));

        assertNotNull(vo);
        assertTrue(vo.getTemplateName().contains("OCR"), "template should indicate OCR path");
        assertTrue(vo.getParseNotes().stream().anyMatch(n -> n.contains("OCR")),
            "parseNotes should mention OCR");

        int memberCount = vo.getMemberList() == null ? 0 : vo.getMemberList().size();
        long recognizedCount = vo.getRecognizedFields().values().stream().filter(Boolean::booleanValue).count();
        assertTrue(memberCount >= MIN_OCR_MEMBERS || recognizedCount >= MIN_OCR_RECOGNIZED_FIELDS,
            "OCR should recognize >=" + MIN_OCR_MEMBERS + " members or >=" + MIN_OCR_RECOGNIZED_FIELDS
                + " fields; got members=" + memberCount + " fields=" + recognizedCount);
    }

    private static Path moduleTarget(String name) {
        Path cwd = Path.of("").toAbsolutePath();
        if (cwd.getFileName() != null && "ruoyi-rpm".equals(cwd.getFileName().toString())) {
            return cwd.resolve("target").resolve(name);
        }
        Path nested = cwd.resolve("ruoyi-modules").resolve("ruoyi-rpm").resolve("target").resolve(name);
        if (Files.isDirectory(nested.getParent())) {
            return nested;
        }
        return cwd.resolve("target").resolve(name);
    }

    @Test
    void exportScannedFixtureToTarget() throws Exception {
        byte[] sourcePdf = loadSamplePdfBytes();
        Assumptions.assumeTrue(sourcePdf != null && sourcePdf.length > 1000, "skip: no sample PDF");
        byte[] scanned = RpmApplyFormScannedPdfFactory.toImageOnlyPdf(sourcePdf, 150f);
        Path out = moduleTarget("rpm-scan-applyform.pdf");
        Files.createDirectories(out.getParent());
        Files.write(out, scanned);
        assertTrue(Files.size(out) > 1000);
        assertTrue(RpmApplyFormScannedPdfFactory.hasNoTextLayer(scanned));
    }

    private static byte[] loadSamplePdfBytes() throws Exception {
        Path local = moduleTarget("rpm-source-applyform.pdf");
        if (Files.isRegularFile(local) && Files.size(local) > 1000) {
            return Files.readAllBytes(local);
        }
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:8080/resource/oss/download/" + SAMPLE_PDF_OSS_ID))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .build();
            HttpResponse<byte[]> resp = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() == 200 && resp.body().length > 1000
                && new String(resp.body(), 0, Math.min(5, resp.body().length)).startsWith("%PDF")) {
                Files.createDirectories(local.getParent());
                Files.write(local, resp.body());
                return resp.body();
            }
        } catch (Exception ignored) {
            // backend may require auth; smoke script downloads first
        }
        return null;
    }
}
