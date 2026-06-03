package org.dromara.rpm.service.support.applyform;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 本地探查 docx 预算表结构（dev）。
 */
@Tag("dev")
class RpmApplyFormDocxBudgetInspectTest {

    @Test
    void dumpBudgetTables() throws Exception {
        Path docx = Path.of(System.getenv("TEMP"), "rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            return;
        }
        byte[] bytes = Files.readAllBytes(docx);
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            int ti = 0;
            for (XWPFTable table : doc.getTables()) {
                String joined = tableText(table);
                if (!joined.contains("预算") && !joined.contains("材料") && !joined.contains("D01")) {
                    ti++;
                    continue;
                }
                System.out.println("=== TABLE " + ti + " rows=" + table.getNumberOfRows() + " ===");
                for (int r = 0; r < table.getNumberOfRows(); r++) {
                    if (r < 50) {
                        continue;
                    }
                    XWPFTableRow row = table.getRow(r);
                    if (row == null) {
                        continue;
                    }
                    StringBuilder cells = new StringBuilder();
                    for (XWPFTableCell cell : row.getTableCells()) {
                        cells.append('[').append(cell.getText().replace('\n', ' ').trim()).append(']');
                    }
                    System.out.println("R" + r + ": " + cells);
                }
                ti++;
            }
        }
    }

    private static String tableText(XWPFTable table) {
        StringBuilder sb = new StringBuilder();
        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                sb.append(cell.getText());
            }
        }
        return sb.toString();
    }
}
