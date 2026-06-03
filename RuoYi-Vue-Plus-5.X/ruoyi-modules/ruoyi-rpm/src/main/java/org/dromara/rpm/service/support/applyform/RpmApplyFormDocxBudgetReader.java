package org.dromara.rpm.service.support.applyform;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 从 docx 表格结构读取《科研项目费用预算表》明细。
 */
public final class RpmApplyFormDocxBudgetReader {

    private RpmApplyFormDocxBudgetReader() {
    }

    public static List<RpmApplyFormBudgetLineBo> parse(byte[] docxBytes) throws IOException {
        if (docxBytes == null || docxBytes.length == 0) {
            return List.of();
        }
        try (InputStream in = new ByteArrayInputStream(docxBytes);
             XWPFDocument doc = new XWPFDocument(in)) {
            for (XWPFTable table : doc.getTables()) {
                List<RpmApplyFormBudgetLineBo> fromTable = RpmApplyFormBudgetTableParse.parse(
                    RpmApplyFormWordTableRows.fromXwpf(table));
                if (RpmApplyFormBudgetParser.hasRecognizedAmounts(fromTable)) {
                    return fromTable;
                }
            }
        }
        return List.of();
    }
}
