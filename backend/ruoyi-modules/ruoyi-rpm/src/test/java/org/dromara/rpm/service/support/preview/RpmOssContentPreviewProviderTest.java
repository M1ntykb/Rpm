package org.dromara.rpm.service.support.preview;

import org.dromara.system.domain.vo.SysOssPreviewVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 内容预览：文本 + 旧版 doc HTML；docx 改由前端 docx-preview。
 */
@Tag("dev")
class RpmOssContentPreviewProviderTest {

    private final RpmOssContentPreviewProvider provider = new RpmOssContentPreviewProvider();

    @Test
    void tryFillOfficeHtmlPreview_docx_notSupported() throws Exception {
        byte[] docxBytes = buildMinimalDocx("样例");
        SysOssPreviewVo target = new SysOssPreviewVo();
        boolean ok = provider.tryFillOfficeHtmlPreview(new SysOssVo(), "docx", docxBytes, target);
        assertFalse(ok);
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

    @Test
    void docxToHtml_preservesBodyElementOrder() throws Exception {
        byte[] docxBytes = buildOrderedDocx();
        String html = OssDocumentPreviewHtmlRenderer.docxToHtml(docxBytes);
        assertTrue(html != null);
        int cover = html.indexOf("封面标题");
        int form = html.indexOf("申报书主表");
        int budget = html.indexOf("资金概算表");
        assertTrue(cover >= 0 && form > cover && budget > form,
            "body order should be cover -> form table -> budget, got: " + html);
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

    private static byte[] buildOrderedDocx() throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph cover = doc.createParagraph();
            cover.createRun().setText("封面标题");
            var form = doc.createTable(1, 1);
            form.getRow(0).getCell(0).setText("申报书主表");
            var budget = doc.createTable(1, 1);
            budget.getRow(0).getCell(0).setText("资金概算表");
            doc.write(out);
            return out.toByteArray();
        }
    }
}
