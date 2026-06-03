package org.dromara.rpm.service.support.applyform;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.apache.poi.hwpf.usermodel.TableRow;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 从 Word 97-2003 .doc 字节提取纯文本（正文段落 + 表格单元格）。
 */
public final class RpmApplyFormDocLegacyTextExtractor {

    private RpmApplyFormDocLegacyTextExtractor() {
    }

    public static String extractText(byte[] docBytes) throws IOException {
        try (InputStream in = new ByteArrayInputStream(docBytes);
             HWPFDocument doc = new HWPFDocument(in)) {
            StringBuilder sb = new StringBuilder(4096);
            Range range = doc.getRange();
            appendRangeParagraphs(sb, range);
            TableIterator iter = new TableIterator(range);
            while (iter.hasNext()) {
                Table table = iter.next();
                for (int r = 0; r < table.numRows(); r++) {
                    TableRow row = table.getRow(r);
                    if (row == null) {
                        continue;
                    }
                    for (int c = 0; c < row.numCells(); c++) {
                        if (row.getCell(c) != null) {
                            appendParagraph(sb, row.getCell(c).text());
                        }
                    }
                }
            }
            return sb.toString();
        }
    }

    private static void appendRangeParagraphs(StringBuilder sb, Range range) {
        if (range == null) {
            return;
        }
        int num = range.numParagraphs();
        for (int i = 0; i < num; i++) {
            appendParagraph(sb, range.getParagraph(i).text());
        }
    }

    private static void appendParagraph(StringBuilder sb, String text) {
        if (text == null) {
            return;
        }
        String t = RpmApplyFormWordTableRows.normalizeCell(text);
        if (t.isEmpty()) {
            return;
        }
        sb.append(t);
    }
}
