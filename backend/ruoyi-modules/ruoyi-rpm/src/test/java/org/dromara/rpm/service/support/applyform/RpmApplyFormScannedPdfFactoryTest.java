package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormScannedPdfFactoryTest {

    @Test
    void toImageOnlyPdf_stripsTextLayer() throws Exception {
        Path source = Path.of("ruoyi-modules", "ruoyi-rpm", "target", "rpm-source-applyform.pdf");
        if (!Files.isRegularFile(source)) {
            source = Path.of("target", "rpm-source-applyform.pdf");
        }
        Assumptions.assumeTrue(Files.isRegularFile(source) && Files.size(source) > 1000,
            "skip: run scan OCR smoke first to download source PDF");
        byte[] original = Files.readAllBytes(source);
        assertFalse(RpmApplyFormScannedPdfFactory.hasNoTextLayer(original));

        byte[] scanned = RpmApplyFormScannedPdfFactory.toImageOnlyPdf(original, 150f);
        assertTrue(scanned.length > 1000);
        assertTrue(RpmApplyFormScannedPdfFactory.hasNoTextLayer(scanned));
    }
}
