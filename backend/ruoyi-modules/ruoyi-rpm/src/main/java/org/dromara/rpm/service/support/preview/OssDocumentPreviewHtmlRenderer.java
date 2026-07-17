package org.dromara.rpm.service.support.preview;

import cn.hutool.http.HtmlUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableCell;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.apache.poi.hwpf.usermodel.TableRow;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.BodyElementType;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.dromara.common.core.utils.StringUtils;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTbl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGrid;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGridCol;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STVerticalJc;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 将 Office 文档渲染为 HTML，用于附件「内容识别预览」。
 * 尽量保留原版式：列宽、合并单元格、居中/对齐、加粗、字号、首行缩进。
 */
@Slf4j
public final class OssDocumentPreviewHtmlRenderer {

    private static final int MAX_EXCEL_ROWS = 200;
    private static final int MAX_EXCEL_COLS = 30;
    private static final double TWIPS_PER_PT = 20.0;
    private static final double TWIPS_PER_PX = 15.0;

    private OssDocumentPreviewHtmlRenderer() {
    }

    public static String docxToHtml(byte[] bytes) throws IOException {
        StringBuilder html = new StringBuilder(16384);
        html.append("<div class=\"oss-doc-preview\">");
        try (InputStream in = new ByteArrayInputStream(bytes);
             XWPFDocument doc = new XWPFDocument(in)) {
            // 按正文元素真实顺序交错渲染段落/表格，避免「先全部段落再全部表格」导致末页内容前置
            for (IBodyElement element : doc.getBodyElements()) {
                if (element.getElementType() == BodyElementType.PARAGRAPH && element instanceof XWPFParagraph paragraph) {
                    appendParagraph(html, paragraph);
                } else if (element.getElementType() == BodyElementType.TABLE && element instanceof XWPFTable table) {
                    appendDocxTable(html, table);
                }
            }
        }
        html.append("</div>");
        return html.toString();
    }

    private static void appendDocxTable(StringBuilder html, XWPFTable table) {
        CTTbl ctTbl = table.getCTTbl();
        BigInteger tblW = ctTbl.getTblPr() != null && ctTbl.getTblPr().getTblW() != null
            ? toBigInteger(ctTbl.getTblPr().getTblW().getW()) : null;
        String tableWidthStyle = "";
        if (tblW != null && tblW.intValue() > 0) {
            tableWidthStyle = "width:" + twipsToPx(tblW.intValue()) + "px;";
        }

        CTTblGrid grid = ctTbl.getTblGrid();
        int[] colWidths = null;
        if (grid != null) {
            List<CTTblGridCol> cols = grid.getGridColList();
            colWidths = new int[cols.size()];
            for (int i = 0; i < cols.size(); i++) {
                BigInteger w = toBigInteger(cols.get(i).getW());
                colWidths[i] = w != null ? w.intValue() : 0;
            }
        }

        // 第一遍：统计每个 vMerge restart 起点的跨行数
        // key = "rowIdx:startGridCol"，value = rowspan
        Map<String, Integer> rowSpanMap = computeRowSpans(table, colWidths);

        html.append("<table class=\"oss-doc-table\" style=\"").append(tableWidthStyle).append("\">");

        List<XWPFTableRow> rows = table.getRows();
        for (int rowIdx = 0; rowIdx < rows.size(); rowIdx++) {
            XWPFTableRow row = rows.get(rowIdx);
            html.append("<tr>");
            List<XWPFTableCell> cells = row.getTableCells();

            int gridColCursor = 0;

            for (XWPFTableCell cell : cells) {
                CTTcPr tcPr = cell.getCTTc().getTcPr();

                int gridSpan = 1;
                int cellWidthTwips = 0;
                String vAlign = "middle";

                if (tcPr != null) {
                    if (tcPr.getGridSpan() != null && tcPr.getGridSpan().getVal() != null) {
                        gridSpan = tcPr.getGridSpan().getVal().intValue();
                    }
                    BigInteger tcW = toBigInteger(tcPr.getTcW() != null ? tcPr.getTcW().getW() : null);
                    if (tcW != null) {
                        cellWidthTwips = tcW.intValue();
                    }
                    if (tcPr.getVAlign() != null) {
                        STVerticalJc.Enum va = tcPr.getVAlign().getVal();
                        if (va != null) {
                            vAlign = va.toString().toLowerCase();
                        }
                    }
                }

                if (cellWidthTwips <= 0 && colWidths != null) {
                    for (int c = gridColCursor; c < Math.min(gridColCursor + gridSpan, colWidths.length); c++) {
                        cellWidthTwips += colWidths[c];
                    }
                }

                int startGridCol = gridColCursor;
                gridColCursor += gridSpan;

                boolean isVMergeContinue = tcPr != null && tcPr.getVMerge() != null
                    && (tcPr.getVMerge().getVal() == null
                        || "continue".equals(tcPr.getVMerge().getVal().toString()));

                if (isVMergeContinue) {
                    continue;
                }

                StringBuilder style = new StringBuilder();
                if (cellWidthTwips > 0) {
                    style.append("width:").append(twipsToPx(cellWidthTwips)).append("px;");
                }
                style.append("vertical-align:").append(vAlign).append(";");

                html.append("<td");
                if (gridSpan > 1) {
                    html.append(" colspan=\"").append(gridSpan).append("\"");
                }
                String spanKey = rowIdx + ":" + startGridCol;
                Integer rowSpan = rowSpanMap.get(spanKey);
                if (rowSpan != null && rowSpan > 1) {
                    html.append(" rowspan=\"").append(rowSpan).append("\"");
                }
                html.append(" style=\"").append(style).append("\">");

                for (XWPFParagraph p : cell.getParagraphs()) {
                    appendParagraph(html, p);
                }

                html.append("</td>");
            }

            html.append("</tr>");
        }

        html.append("</table>");
    }

    /**
     * 扫描表格，为每个 vMerge restart 起点统计其 rowspan（含自身 + 后续 continue 行数）。
     */
    private static Map<String, Integer> computeRowSpans(XWPFTable table, int[] colWidths) {
        Map<String, Integer> rowSpanMap = new HashMap<>();
        List<XWPFTableRow> rows = table.getRows();
        for (int rowIdx = 0; rowIdx < rows.size(); rowIdx++) {
            int gridColCursor = 0;
            for (XWPFTableCell cell : rows.get(rowIdx).getTableCells()) {
                CTTcPr tcPr = cell.getCTTc().getTcPr();
                int gridSpan = 1;
                if (tcPr != null && tcPr.getGridSpan() != null && tcPr.getGridSpan().getVal() != null) {
                    gridSpan = tcPr.getGridSpan().getVal().intValue();
                }
                int startGridCol = gridColCursor;
                gridColCursor += gridSpan;

                boolean isRestart = tcPr != null && tcPr.getVMerge() != null
                    && tcPr.getVMerge().getVal() != null
                    && "restart".equals(tcPr.getVMerge().getVal().toString());
                if (!isRestart) {
                    continue;
                }

                int span = 1;
                for (int nextRow = rowIdx + 1; nextRow < rows.size(); nextRow++) {
                    if (findContinueCellAtCol(rows.get(nextRow), startGridCol, colWidths)) {
                        span++;
                    } else {
                        break;
                    }
                }
                rowSpanMap.put(rowIdx + ":" + startGridCol, span);
            }
        }
        return rowSpanMap;
    }

    /**
     * 判断指定行的指定逻辑列位置是否为 vMerge continue 单元格。
     */
    private static boolean findContinueCellAtCol(XWPFTableRow row, int targetCol, int[] colWidths) {
        int gridColCursor = 0;
        for (XWPFTableCell cell : row.getTableCells()) {
            CTTcPr tcPr = cell.getCTTc().getTcPr();
            int gridSpan = 1;
            if (tcPr != null && tcPr.getGridSpan() != null && tcPr.getGridSpan().getVal() != null) {
                gridSpan = tcPr.getGridSpan().getVal().intValue();
            }
            int start = gridColCursor;
            gridColCursor += gridSpan;
            if (start == targetCol) {
                return tcPr != null && tcPr.getVMerge() != null
                    && (tcPr.getVMerge().getVal() == null
                        || "continue".equals(tcPr.getVMerge().getVal().toString()));
            }
        }
        return false;
    }

    private static void appendParagraph(StringBuilder html, XWPFParagraph paragraph) {
        String text = extractParagraphText(paragraph);
        if (StringUtils.isBlank(text)) {
            return;
        }
        ParagraphAlignment align = paragraph.getAlignment();
        String alignCss = alignmentToCss(align);

        // 首行缩进：通过 CTPPr/CTInd 读取
        int firstLineIndent = readFirstLineIndent(paragraph);
        String indentStyle = "";
        if (firstLineIndent > 0) {
            indentStyle = "text-indent:" + twipsToPx(firstLineIndent) + "px;";
        }

        StringBuilder style = new StringBuilder();
        if (alignCss != null) {
            style.append("text-align:").append(alignCss).append(";");
        }
        style.append(indentStyle);

        html.append("<p style=\"").append(style).append("\">");

        for (XWPFRun run : paragraph.getRuns()) {
            String runText = run.text();
            if (StringUtils.isBlank(runText)) {
                continue;
            }
            boolean bold = run.isBold();
            int fontSize = run.getFontSize();
            String runStyle = "";
            if (fontSize > 0) {
                runStyle += "font-size:" + fontSize + "pt;";
            }
            if (bold) {
                runStyle += "font-weight:bold;";
            }
            if (StringUtils.isNotBlank(runStyle)) {
                html.append("<span style=\"").append(runStyle).append("\">")
                    .append(escape(runText)).append("</span>");
            } else {
                html.append(escape(runText));
            }
        }

        html.append("</p>");
    }

    /**
     * 读取段落首行缩进（twips），来自底层 CTPPr/CTInd。
     */
    private static int readFirstLineIndent(XWPFParagraph paragraph) {
        try {
            if (paragraph.getCTP() != null
                && paragraph.getCTP().getPPr() != null
                && paragraph.getCTP().getPPr().getInd() != null) {
                BigInteger fl = toBigInteger(paragraph.getCTP().getPPr().getInd().getFirstLine());
                return fl != null ? fl.intValue() : 0;
            }
        } catch (Exception ex) {
            // POI 读取首行缩进偶发 NPE/ClassCast（畸形 docx），降级为 0 缩进即可
            log.debug("readFirstLineIndent fallback to 0: {}", ex.getMessage());
        }
        return 0;
    }

    /**
     * POI 的 CTTblWidth.getW() / CTInd.getFirstLine() 等返回的是 Object（实际为 BigInteger），
     * 这里统一安全转换。
     */
    private static BigInteger toBigInteger(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof BigInteger bi) {
            return bi;
        }
        return new BigInteger(obj.toString());
    }

    private static String extractParagraphText(XWPFParagraph paragraph) {
        StringBuilder sb = new StringBuilder();
        for (XWPFRun run : paragraph.getRuns()) {
            sb.append(run.text());
        }
        String t = sb.toString().replace('\u0007', ' ').replace('\u00A0', ' ').trim();
        return t;
    }

    private static String alignmentToCss(ParagraphAlignment align) {
        if (align == null) {
            return null;
        }
        return switch (align) {
            case CENTER -> "center";
            case RIGHT -> "right";
            case BOTH, DISTRIBUTE -> "justify";
            case LEFT -> null; // 默认
            default -> null;
        };
    }

    public static String docToHtml(byte[] bytes) throws IOException {
        StringBuilder html = new StringBuilder(8192);
        html.append("<div class=\"oss-doc-preview\">");
        try (InputStream in = new ByteArrayInputStream(bytes);
             HWPFDocument doc = new HWPFDocument(in)) {
            Range range = doc.getRange();
            // 按偏移交错输出段落与表格，避免「先全部段落再全部表格」导致表格堆积在文末、正文像纯文本
            TableIterator tableIterator = new TableIterator(range);
            Table nextTable = tableIterator.hasNext() ? tableIterator.next() : null;
            int i = 0;
            while (i < range.numParagraphs()) {
                var paragraph = range.getParagraph(i);
                int paraStart = paragraph.getStartOffset();
                while (nextTable != null && paraStart >= nextTable.getStartOffset()) {
                    appendHwpfTable(html, nextTable);
                    nextTable = tableIterator.hasNext() ? tableIterator.next() : null;
                }
                if (paragraph.isInTable()) {
                    i++;
                    continue;
                }
                String text = paragraph.text();
                if (StringUtils.isNotBlank(text)) {
                    html.append("<p>").append(escape(text)).append("</p>");
                }
                i++;
            }
            while (nextTable != null) {
                appendHwpfTable(html, nextTable);
                nextTable = tableIterator.hasNext() ? tableIterator.next() : null;
            }
        }
        html.append("</div>");
        return html.toString();
    }

    private static void appendHwpfTable(StringBuilder html, Table table) {
        html.append("<table class=\"oss-doc-table\">");
        for (int r = 0; r < table.numRows(); r++) {
            TableRow row = table.getRow(r);
            if (row == null) {
                continue;
            }
            html.append("<tr>");
            for (int c = 0; c < row.numCells(); c++) {
                TableCell cell = row.getCell(c);
                if (cell == null) {
                    continue;
                }
                html.append("<td>").append(escape(cell.text())).append("</td>");
            }
            html.append("</tr>");
        }
        html.append("</table>");
    }

    public static String excelToHtml(byte[] bytes, String suffix) throws IOException {
        try (InputStream in = new ByteArrayInputStream(bytes);
             Workbook workbook = openWorkbook(in, suffix)) {
            Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null) {
                return wrapHtml("<p>（空工作表）</p>");
            }
            StringBuilder html = new StringBuilder(8192);
            html.append("<div class=\"oss-doc-preview\">");
            html.append("<p class=\"oss-sheet-name\">").append(escape(sheet.getSheetName())).append("</p>");
            html.append("<table class=\"oss-doc-table\">");
            DataFormatter formatter = new DataFormatter();
            int firstRow = sheet.getFirstRowNum();
            int lastRow = Math.min(sheet.getLastRowNum(), firstRow + MAX_EXCEL_ROWS - 1);
            for (int r = firstRow; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                html.append("<tr>");
                int firstCell = Math.max(row.getFirstCellNum(), 0);
                int lastCell = Math.min(row.getLastCellNum(), firstCell + MAX_EXCEL_COLS);
                for (int c = firstCell; c < lastCell; c++) {
                    Cell cell = row.getCell(c);
                    String value = cell == null ? "" : formatter.formatCellValue(cell);
                    html.append("<td>").append(escape(value)).append("</td>");
                }
                html.append("</tr>");
            }
            html.append("</table></div>");
            return html.toString();
        }
    }

    private static Workbook openWorkbook(InputStream in, String suffix) throws IOException {
        if ("xls".equals(suffix)) {
            return new HSSFWorkbook(in);
        }
        return new XSSFWorkbook(in);
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        return HtmlUtil.escape(text.replace('\u0007', ' ').replace('\u00A0', ' ').trim());
    }

    private static String wrapHtml(String inner) {
        return "<div class=\"oss-doc-preview\">" + inner + "</div>";
    }

    private static int twipsToPx(int twips) {
        return (int) Math.round(twips / TWIPS_PER_PX);
    }

    private static double twipsToPt(int twips) {
        return twips / TWIPS_PER_PT;
    }

}
