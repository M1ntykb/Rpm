package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * 将含文本层的 PDF 转为「纯图片页」PDF，用于 OCR 联调（模拟扫描件）。
 */
final class RpmApplyFormScannedPdfFactory {

    private RpmApplyFormScannedPdfFactory() {
    }

    static byte[] toImageOnlyPdf(byte[] sourcePdf, float dpi) throws IOException {
        if (dpi <= 0) {
            dpi = 150f;
        }
        try (PDDocument src = Loader.loadPDF(sourcePdf);
             PDDocument dest = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDFRenderer renderer = new PDFRenderer(src);
            int pages = src.getNumberOfPages();
            for (int i = 0; i < pages; i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, dpi);
                float widthPt = image.getWidth() / dpi * 72f;
                float heightPt = image.getHeight() / dpi * 72f;
                PDPage page = new PDPage(new PDRectangle(widthPt, heightPt));
                dest.addPage(page);
                PDImageXObject pdImage = LosslessFactory.createFromImage(dest, image);
                try (PDPageContentStream cs = new PDPageContentStream(dest, page)) {
                    cs.drawImage(pdImage, 0, 0, widthPt, heightPt);
                }
            }
            dest.save(out);
            return out.toByteArray();
        }
    }

    /** PDFBox 文本层是否像扫描件（无有效文本） */
    static boolean hasNoTextLayer(byte[] pdfBytes) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return RpmApplyFormPdfScanDetector.isLikelyScanned(stripper.getText(doc));
        }
    }
}
