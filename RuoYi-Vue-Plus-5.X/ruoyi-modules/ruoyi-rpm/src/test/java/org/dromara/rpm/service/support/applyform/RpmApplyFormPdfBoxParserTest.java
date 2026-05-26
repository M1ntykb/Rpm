package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormPdfBoxParserTest {

    private final RpmApplyFormPdfBoxParser parser =
        new RpmApplyFormPdfBoxParser(new RpmApplyFormOcrTextExtractorStub());

    @Test
    void supports_pdfSuffix_shouldReturnTrue() {
        assertTrue(parser.supports("申报表.pdf", new ByteArrayInputStream(new byte[0])));
    }

    @Test
    void supports_docxSuffix_shouldReturnFalse() {
        assertFalse(parser.supports("申报表.docx", new ByteArrayInputStream(new byte[0])));
    }

    @Test
    void supports_pdfMagic_shouldReturnTrue() {
        byte[] pdfHead = "%PDF-1.4".getBytes();
        assertTrue(parser.supports("unknown", new ByteArrayInputStream(pdfHead)));
    }
}
