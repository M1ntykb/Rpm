package org.dromara.rpm.service.support.applyform;

import cn.hutool.core.io.IoUtil;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 从 docx 字节提取纯文本（段落 + 表格单元格按行拼接）。
 */
public final class RpmApplyFormDocxTextExtractor {

    private RpmApplyFormDocxTextExtractor() {
    }

    public static String extractText(byte[] docxBytes) throws IOException {
        try (InputStream in = new ByteArrayInputStream(docxBytes);
             XWPFDocument doc = new XWPFDocument(in)) {
            StringBuilder sb = new StringBuilder(4096);
            for (XWPFParagraph p : doc.getParagraphs()) {
                appendParagraph(sb, p.getText());
            }
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        appendParagraph(sb, cell.getText());
                    }
                }
            }
            return sb.toString();
        }
    }

    private static void appendParagraph(StringBuilder sb, String text) {
        if (text == null) {
            return;
        }
        String t = text.replace('\u00A0', ' ').trim();
        if (t.isEmpty()) {
            return;
        }
        sb.append(t);
    }
}
