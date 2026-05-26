package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Tesseract 未安装时 {@link RpmApplyFormTesseractOcrTextExtractor#isAvailable()} 应安全返回 false。
 */
class RpmApplyFormTesseractOcrTextExtractorTest {

    @Test
    void isAvailableDoesNotThrowWhenTesseractMissing() {
        RpmApplyFormTesseractOcrTextExtractor extractor = new RpmApplyFormTesseractOcrTextExtractor();
        assertDoesNotThrow(extractor::isAvailable);
        assertFalse(extractor.isAvailable(), "CI/dev without Tesseract should report unavailable");
    }
}
