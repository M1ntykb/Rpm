package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormPdfBoxParserTest {

    private final RpmApplyFormPdfBoxParser parser = new RpmApplyFormPdfBoxParser(
        new RpmApplyFormOcrTextExtractorStub(),
        new RpmApplyFormOcrTextPipeline(new RpmApplyFormOcrProperties()));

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

    @Test
    void parse_textLayerSamplePdf_shouldNotThrow() throws Exception {
        Path pdf = RpmApplyFormTestPaths.tempFile("test-download.pdf");
        if (!Files.exists(pdf)) {
            return;
        }
        byte[] bytes = Files.readAllBytes(pdf);
        RpmApplyFormParseVo vo = parser.parse(new ByteArrayInputStream(bytes),
            ParseOptions.defaults().setEnableOcr(true));
        assertNotNull(vo);
        assertFalse(vo.getMemberList().isEmpty(), "memberList should not be empty");
    }
}
