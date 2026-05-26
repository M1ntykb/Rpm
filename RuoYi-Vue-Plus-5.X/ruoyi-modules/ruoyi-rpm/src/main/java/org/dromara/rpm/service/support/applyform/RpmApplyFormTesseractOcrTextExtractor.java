package org.dromara.rpm.service.support.applyform;

import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.IOException;

/**
 * 本地 Tesseract OCR：PDF 渲染为图片后逐页识别（M2.5 真实实现，需安装 Tesseract + chi_sim 语言包）。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rpm.apply-form.ocr-tesseract", name = "enabled", havingValue = "true")
public class RpmApplyFormTesseractOcrTextExtractor implements RpmApplyFormOcrTextExtractor {

    @Value("${rpm.apply-form.ocr-tesseract.datapath:}")
    private String datapath;

    @Value("${rpm.apply-form.ocr-tesseract.language:chi_sim+eng}")
    private String language;

    @Value("${rpm.apply-form.ocr-tesseract.dpi:200}")
    private int dpi;

    @Value("${rpm.apply-form.ocr-tesseract.max-pages:15}")
    private int maxPages;

    private volatile ITesseract tesseract;
    private volatile Boolean available;

    @Override
    public boolean isAvailable() {
        if (available != null) {
            return available;
        }
        synchronized (this) {
            if (available != null) {
                return available;
            }
            try {
                ITesseract engine = createEngine();
                engine.setLanguage(language);
                tesseract = engine;
                available = true;
                log.info("Tesseract OCR ready language={} datapath={}", language,
                    StringUtils.isBlank(datapath) ? "(default)" : datapath);
            } catch (Exception ex) {
                available = false;
                log.warn("Tesseract OCR unavailable: {}", ex.getMessage());
            }
        }
        return available;
    }

    @Override
    public String extractFromPdf(byte[] pdfBytes) throws IOException {
        if (!isAvailable() || tesseract == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = Math.min(document.getNumberOfPages(), Math.max(1, maxPages > 0 ? maxPages : 15));
            float renderDpi = dpi > 0 ? dpi : 200f;
            for (int page = 0; page < pageCount; page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, renderDpi);
                String pageText = tesseract.doOCR(image);
                if (StringUtils.isNotBlank(pageText)) {
                    sb.append(pageText.trim()).append('\n');
                }
            }
        } catch (Exception ex) {
            log.warn("Tesseract OCR failed on PDF: {}", ex.getMessage());
            throw new IOException("Tesseract OCR failed: " + ex.getMessage(), ex);
        }
        return sb.toString().trim();
    }

    private ITesseract createEngine() {
        Tesseract engine = new Tesseract();
        if (StringUtils.isNotBlank(datapath)) {
            engine.setDatapath(datapath.trim());
        }
        String lang = StringUtils.isNotBlank(language) ? language : "chi_sim+eng";
        engine.setLanguage(lang);
        engine.setPageSegMode(1);
        return engine;
    }
}
