package org.dromara.rpm.service.support.applyform;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 从申报表 Word 表格行列结构补全正文八段（标签列 + 内容列、或单格「标签+正文」）。
 */
public final class RpmApplyFormBodyStructureReader {

    private RpmApplyFormBodyStructureReader() {
    }

    public static void enrichFromDocx(byte[] docxBytes, RpmApplyFormParseVo vo) throws IOException {
        try (InputStream in = new ByteArrayInputStream(docxBytes);
             XWPFDocument doc = new XWPFDocument(in)) {
            for (XWPFTable table : doc.getTables()) {
                enrichFromRows(vo, RpmApplyFormWordTableRows.fromXwpf(table));
            }
        }
    }

    public static void enrichFromDoc(byte[] docBytes, RpmApplyFormParseVo vo) throws IOException {
        try (InputStream in = new ByteArrayInputStream(docBytes);
             HWPFDocument doc = new HWPFDocument(in)) {
            Range range = doc.getRange();
            TableIterator iter = new TableIterator(range);
            while (iter.hasNext()) {
                Table table = iter.next();
                enrichFromRows(vo, RpmApplyFormWordTableRows.fromHwpf(table));
            }
        }
    }

    private static void enrichFromRows(RpmApplyFormParseVo vo, List<List<String>> rows) {
        for (List<String> cells : rows) {
            if (cells == null || cells.isEmpty()) {
                continue;
            }
            String c0 = cells.size() > 0 ? cells.get(0) : null;
            String c1 = cells.size() > 1 ? cells.get(1) : null;
            if (RpmApplyFormTemplateParser.isNotBlank(c0) && RpmApplyFormTemplateParser.isNotBlank(c1)) {
                RpmApplyFormTemplateParser.tryFillSectionFromLabelValue(vo, c0, c1);
            } else if (RpmApplyFormTemplateParser.isNotBlank(c0)) {
                RpmApplyFormTemplateParser.tryFillSectionFromSingleCellRow(vo, c0);
            }
            for (String cell : cells) {
                if (RpmApplyFormTemplateParser.isNotBlank(cell)) {
                    RpmApplyFormTemplateParser.tryFillSectionFromMergedCell(vo, cell);
                }
            }
        }
    }
}
