package org.dromara.rpm.service.support.applyform;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.service.support.applyform.ocr.unlimited.RpmApplyFormUnlimitedOcrClient;
import org.dromara.rpm.service.support.applyform.ocr.unlimited.RpmApplyFormUnlimitedOcrOutputAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Unlimited-OCR HTTP 侧车实现：PDF 渲染 PNG → multi-page OpenAI API → Markdown 适配为纯文本。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "rpm.apply-form.ocr-unlimited", name = "enabled", havingValue = "true")
public class RpmApplyFormUnlimitedOcrTextExtractor implements RpmApplyFormOcrTextExtractor {

    private final RpmApplyFormOcrProperties ocrProperties;
    private final RpmApplyFormUnlimitedOcrClient client;

    @PostConstruct
    void warmUp() {
        if (isAvailable()) {
            log.info("Unlimited-OCR client ready baseUrl={}", ocrProperties.getOcrUnlimited().getBaseUrl());
        }
    }

    @Override
    public String engineId() {
        return RpmApplyFormOcrEngineIds.UNLIMITED;
    }

    @Override
    public String engineDisplayName() {
        return "Unlimited-OCR";
    }

    @Override
    public boolean supportsSinglePassMember() {
        return true;
    }

    @Override
    public boolean isAvailable() {
        return client.isHealthy();
    }

    @Override
    public String extractFromPdf(byte[] pdfBytes, OcrExtractOptions opts) throws IOException {
        if (!isAvailable()) {
            return "";
        }
        RpmApplyFormOcrProperties.Unlimited cfg = ocrProperties.getOcrUnlimited();
        int maxPages = resolveMaxPages(cfg, opts);
        float dpi = cfg.getPdfDpi() > 0 ? cfg.getPdfDpi() : 300f;

        List<String> base64Pages = new ArrayList<>();
        List<String> mimeTypes = new ArrayList<>();
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = Math.min(document.getNumberOfPages(), maxPages);
            for (int page = 0; page < pageCount; page++) {
                if (opts != null) {
                    opts.reportFullPageProgress(page, pageCount);
                }
                BufferedImage image = renderer.renderImageWithDPI(page, dpi, ImageType.RGB);
                base64Pages.add(encodePng(image));
                mimeTypes.add("image/png");
                image.flush();
            }
        }

        if (base64Pages.isEmpty()) {
            return "";
        }
        String markdown = client.inferMultiPage(base64Pages, mimeTypes);
        RpmApplyFormUnlimitedOcrTextExtractorHolder.setLastRawMarkdown(markdown);
        return RpmApplyFormUnlimitedOcrOutputAdapter.toPlainText(markdown);
    }

    @Override
    public String extractMemberRegionFromPdf(byte[] pdfBytes, OcrExtractOptions opts) {
        // single-pass multi-page 已覆盖成员表
        return "";
    }

    private static int resolveMaxPages(RpmApplyFormOcrProperties.Unlimited cfg, OcrExtractOptions opts) {
        if (opts != null && opts.maxPages() > 0) {
            return opts.maxPages();
        }
        return cfg.getMaxPages() > 0 ? cfg.getMaxPages() : 15;
    }

    private static String encodePng(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }
}
