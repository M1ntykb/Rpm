package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RpmApplyFormTesseractOcrTextExtractorTest {

    @TempDir
    Path tempDir;

    @Test
    void isAvailableFalseWhenDatapathMissing() {
        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.getOcrTesseract().setDatapath("/nonexistent/tessdata");
        RpmApplyFormTesseractOcrTextExtractor extractor = new RpmApplyFormTesseractOcrTextExtractor(props);
        assertDoesNotThrow(extractor::isAvailable);
        assertFalse(extractor.isAvailable());
    }

    @Test
    void isAvailableFalseWhenLanguageFilesMissing() throws Exception {
        Path tessdata = tempDir.resolve("tessdata");
        Files.createDirectories(tessdata);
        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.getOcrTesseract().setDatapath(tessdata.toString());
        RpmApplyFormTesseractOcrTextExtractor extractor = new RpmApplyFormTesseractOcrTextExtractor(props);
        assertFalse(extractor.isAvailable());
    }
}
