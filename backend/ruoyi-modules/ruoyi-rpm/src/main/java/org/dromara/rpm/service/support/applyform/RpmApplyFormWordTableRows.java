package org.dromara.rpm.service.support.applyform;

import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableCell;
import org.apache.poi.hwpf.usermodel.TableRow;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

import java.util.ArrayList;
import java.util.List;

/**
 * 将 Word 表格（docx / doc）统一为「行 → 单元格文本」结构，供成员表/预算表解析复用。
 */
final class RpmApplyFormWordTableRows {

    private RpmApplyFormWordTableRows() {
    }

    static List<List<String>> fromXwpf(XWPFTable table) {
        if (table == null) {
            return List.of();
        }
        List<List<String>> rows = new ArrayList<>(table.getNumberOfRows());
        for (int r = 0; r < table.getNumberOfRows(); r++) {
            XWPFTableRow row = table.getRow(r);
            if (row == null) {
                continue;
            }
            List<String> cells = new ArrayList<>(row.getTableCells().size());
            for (XWPFTableCell cell : row.getTableCells()) {
                cells.add(normalizeCell(cell.getText()));
            }
            rows.add(cells);
        }
        return rows;
    }

    static List<List<String>> fromHwpf(Table table) {
        if (table == null) {
            return List.of();
        }
        List<List<String>> rows = new ArrayList<>(table.numRows());
        for (int r = 0; r < table.numRows(); r++) {
            TableRow row = table.getRow(r);
            if (row == null) {
                continue;
            }
            int cellCount = row.numCells();
            List<String> cells = new ArrayList<>(cellCount);
            for (int c = 0; c < cellCount; c++) {
                TableCell cell = row.getCell(c);
                cells.add(normalizeCell(cell == null ? "" : cell.text()));
            }
            rows.add(cells);
        }
        return rows;
    }

    static String normalizeCell(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('\u0007', ' ')
            .replace('\u00A0', ' ')
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replaceAll("\\s{2,}", " ")
            .trim();
    }
}
