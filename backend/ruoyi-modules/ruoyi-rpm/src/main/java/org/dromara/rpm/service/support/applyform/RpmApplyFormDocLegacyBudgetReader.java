package org.dromara.rpm.service.support.applyform;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 从 .doc 表格结构读取费用预算表明细。
 */
public final class RpmApplyFormDocLegacyBudgetReader {

    private RpmApplyFormDocLegacyBudgetReader() {
    }

    public static List<RpmApplyFormBudgetLineBo> parse(byte[] docBytes) throws IOException {
        if (docBytes == null || docBytes.length == 0) {
            return List.of();
        }
        try (InputStream in = new ByteArrayInputStream(docBytes);
             HWPFDocument doc = new HWPFDocument(in)) {
            TableIterator iter = new TableIterator(doc.getRange());
            while (iter.hasNext()) {
                Table table = iter.next();
                List<RpmApplyFormBudgetLineBo> fromTable = RpmApplyFormBudgetTableParse.parse(
                    RpmApplyFormWordTableRows.fromHwpf(table));
                if (RpmApplyFormBudgetParser.hasRecognizedAmounts(fromTable)) {
                    return fromTable;
                }
            }
        }
        return List.of();
    }
}
