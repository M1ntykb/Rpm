package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;

import java.nio.file.Files;
import java.nio.file.Path;

/** 开发调试：打印 OCR 文本片段 */
public final class RpmApplyFormOcrDebugCli {

    private RpmApplyFormOcrDebugCli() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: RpmApplyFormOcrDebugCli <scan.pdf>");
            System.exit(1);
        }
        byte[] pdf = Files.readAllBytes(Path.of(args[0]));
        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.getOcrTesseract().setEnabled(true);
        props.getOcrTesseract().setDatapath("auto");
        props.getOcrTesseract().setDpi(300);
        props.getOcrTesseract().setMaxPages(3);
        RpmApplyFormTesseractOcrTextExtractor ocr = new RpmApplyFormTesseractOcrTextExtractor(props);
        if (!ocr.isAvailable()) {
            System.err.println("OCR unavailable");
            System.exit(2);
        }
        String text = ocr.extractFromPdf(pdf);
        System.out.println("OCR length=" + (text == null ? 0 : text.length()));
        System.out.println("scanned=" + RpmApplyFormPdfScanDetector.isLikelyScanned(text));
        if (text != null && !text.isBlank()) {
            int n = Math.min(2500, text.length());
            System.out.println("--- snippet ---");
            System.out.println(text.substring(0, n));
        }
    }
}
