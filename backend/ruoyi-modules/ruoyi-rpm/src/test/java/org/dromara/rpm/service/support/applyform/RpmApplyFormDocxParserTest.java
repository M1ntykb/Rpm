package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormDocxParserTest {

    private final RpmApplyFormDocxParser parser = new RpmApplyFormDocxParser();

    @Test
    void supports_docxSuffix_shouldReturnTrue() {
        assertTrue(parser.supports("申报表.docx", new ByteArrayInputStream(new byte[0])));
    }

    @Test
    void supports_pdfSuffix_shouldReturnFalse() {
        assertFalse(parser.supports("申报表.pdf", new ByteArrayInputStream(new byte[0])));
    }

    @Test
    void supports_zipMagic_shouldReturnTrue() throws Exception {
        byte[] zipHead = {0x50, 0x4B, 0x03, 0x04, 0x00};
        assertTrue(parser.supports("unknown", new ByteArrayInputStream(zipHead)));
    }
}
