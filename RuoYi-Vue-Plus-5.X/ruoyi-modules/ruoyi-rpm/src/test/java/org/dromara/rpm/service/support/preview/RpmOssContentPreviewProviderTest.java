package org.dromara.rpm.service.support.preview;

import org.dromara.system.domain.vo.SysOssPreviewVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Office HTML 预览回退单测：docx → content-html。
 */
@Tag("dev")
class RpmOssContentPreviewProviderTest {

    private final RpmOssContentPreviewProvider provider = new RpmOssContentPreviewProvider();

    @Test
    void tryFillOfficeHtmlPreview_docx_setsContentHtml() throws Exception {
        byte[] docxBytes = buildMinimalDocx("华北有色工程勘察院申报表预览样例");
        SysOssVo oss = new SysOssVo();
        oss.setOssId(1L);
        SysOssPreviewVo target = new SysOssPreviewVo();

        boolean ok = provider.tryFillOfficeHtmlPreview(oss, "docx", docxBytes, target);

        assertTrue(ok);
        assertEquals("content-html", target.getPreviewMode());
        assertTrue(target.getContentHtml() != null && target.getContentHtml().contains("华北有色"));
        assertTrue(target.getContentHtml().contains("oss-doc-preview"));
        assertFalse(Boolean.TRUE.equals(target.getOcrUsed()));
    }

    @Test
    void tryFillOfficeHtmlPreview_pdf_notSupported() {
        SysOssPreviewVo target = new SysOssPreviewVo();
        boolean ok = provider.tryFillOfficeHtmlPreview(new SysOssVo(), "pdf", "%PDF-1.4".getBytes(StandardCharsets.US_ASCII), target);
        assertFalse(ok);
    }

    @Test
    void tryFillPreview_txt_setsContentText() {
        SysOssPreviewVo target = new SysOssPreviewVo();
        boolean ok = provider.tryFillPreview(new SysOssVo(), "txt", "hello-rpm".getBytes(StandardCharsets.UTF_8), target);
        assertTrue(ok);
        assertEquals("content-text", target.getPreviewMode());
        assertEquals("hello-rpm", target.getContentText());
    }

    private static byte[] buildMinimalDocx(String paragraphText) throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph p = doc.createParagraph();
            XWPFRun run = p.createRun();
            run.setText(paragraphText);
            doc.write(out);
            return out.toByteArray();
        }
    }
}
