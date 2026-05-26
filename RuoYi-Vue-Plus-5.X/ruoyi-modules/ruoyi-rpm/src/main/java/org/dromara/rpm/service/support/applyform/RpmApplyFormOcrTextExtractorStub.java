package org.dromara.rpm.service.support.applyform;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * OCR 占位实现：未接入 Tesseract/云 API 时始终不可用。
 */
@Component
@ConditionalOnProperty(prefix = "rpm.apply-form.ocr-tesseract", name = "enabled", havingValue = "false", matchIfMissing = true)
public class RpmApplyFormOcrTextExtractorStub implements RpmApplyFormOcrTextExtractor {

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public String extractFromPdf(byte[] pdfBytes) {
        return "";
    }
}
