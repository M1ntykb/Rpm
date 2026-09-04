package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IApplyFormParserTest {

    @Test
    void defaultOptionsShouldNotBeNull() {
        ParseOptions opts = ParseOptions.defaults();
        assertNotNull(opts);
        assertTrue(opts.isParseBudgetTable());
    }

    @Test
    void parseExceptionShouldCarryCodeAndNotes() {
        RpmApplyFormParseException ex = RpmApplyFormParseException.unsupportedFormat("test.txt");
        assertEquals(RpmApplyFormParseException.CODE_UNSUPPORTED, ex.getCode());
        assertNotNull(ex.getParseNotes());
        assertTrue(ex.getMessage().contains("test.txt"));
    }

    @Test
    void parseFailed_shouldKeepStableMessageWithoutRawReason() {
        RpmApplyFormParseException ex = RpmApplyFormParseException.parseFailed(
            "C:\\secret\\file.docx POI parse error", "请确认文件未损坏，或改用手工录入");
        assertEquals(RpmApplyFormParseException.CODE_PARSE_FAILED, ex.getCode());
        assertEquals("申报表解析失败", ex.getMessage());
        assertTrue(ex.getParseNotes().contains("手工录入"));
        assertTrue(ex.getMessage() == null || !ex.getMessage().contains("C:\\secret"));
    }

    @Test
    void parserSupport_matrix() {
        RpmApplyFormDocParser doc = new RpmApplyFormDocParser();
        RpmApplyFormDocxParser docx = new RpmApplyFormDocxParser();
        RpmApplyFormPdfBoxParser pdf = new RpmApplyFormPdfBoxParser(
            new RpmApplyFormOcrTextExtractorStub(),
            new RpmApplyFormOcrTextPipeline(new RpmApplyFormOcrProperties()));
        assertTrue(doc.supports("a.doc", new ByteArrayInputStream(new byte[0])));
        assertFalse(doc.supports("a.docx", new ByteArrayInputStream(new byte[0])));
        assertTrue(docx.supports("a.docx", new ByteArrayInputStream(new byte[0])));
        assertFalse(docx.supports("a.doc", new ByteArrayInputStream(new byte[0])));
        assertFalse(pdf.supports("a.docx", new ByteArrayInputStream(new byte[0])));
        assertTrue(pdf.supports("a.pdf", new ByteArrayInputStream(new byte[0])));
        assertFalse(docx.supports("a.pdf", new ByteArrayInputStream(new byte[0])));
    }
}
