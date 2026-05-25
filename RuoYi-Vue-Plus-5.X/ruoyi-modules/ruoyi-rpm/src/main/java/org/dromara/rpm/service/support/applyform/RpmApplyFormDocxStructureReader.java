package org.dromara.rpm.service.support.applyform;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 从 docx 表格结构读取申报表字段（避免整表单元格无分隔拼接导致列错位）。
 */
public final class RpmApplyFormDocxStructureReader {

    private static final Pattern CHINESE_NAME = Pattern.compile("^[\\u4e00-\\u9fa5·A-Za-z]{2,12}$");

    private RpmApplyFormDocxStructureReader() {
    }

    public static List<RpmProjectMemberBo> parseMembers(byte[] docxBytes) throws IOException {
        try (InputStream in = new ByteArrayInputStream(docxBytes);
             XWPFDocument doc = new XWPFDocument(in)) {
            for (XWPFTable table : doc.getTables()) {
                List<RpmProjectMemberBo> members = parseMemberTable(table);
                if (!members.isEmpty()) {
                    return members;
                }
            }
        }
        return List.of();
    }

    private static List<RpmProjectMemberBo> parseMemberTable(XWPFTable table) {
        int headerRow = findMemberHeaderRow(table);
        if (headerRow < 0) {
            return List.of();
        }
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (int r = headerRow + 1; r < table.getNumberOfRows(); r++) {
            XWPFTableRow row = table.getRow(r);
            if (row == null) {
                continue;
            }
            List<String> cells = readRowCells(row);
            if (isMemberEndRow(cells)) {
                break;
            }
            RpmProjectMemberBo member = mapMemberRow(cells);
            if (member != null) {
                members.add(member);
            }
        }
        return members;
    }

    private static int findMemberHeaderRow(XWPFTable table) {
        for (int r = 0; r < table.getNumberOfRows(); r++) {
            List<String> cells = readRowCells(table.getRow(r));
            if (cells.isEmpty()) {
                continue;
            }
            String joined = String.join("", cells);
            if (joined.contains("姓名") && joined.contains("性别") && joined.contains("学历")
                && joined.contains("专业") && joined.contains("职称")) {
                return r;
            }
        }
        return -1;
    }

    private static boolean isMemberEndRow(List<String> cells) {
        String joined = String.join("", cells);
        return joined.contains("科研项目费用预算表")
            || joined.contains("科研项目资金概算表")
            || joined.contains("费用预算表");
    }

    private static RpmProjectMemberBo mapMemberRow(List<String> cells) {
        if (cells.size() < 8) {
            return null;
        }
        String name = normalizeCell(cells.get(0));
        if (StringUtils.isBlank(name) || "姓名".equals(name) || !CHINESE_NAME.matcher(name).matches()) {
            return null;
        }
        RpmProjectMemberBo row = new RpmProjectMemberBo();
        row.setName(name);
        row.setGender(normalizeCell(cells.get(1)));
        row.setAge(parseAge(cells.get(2)));
        row.setEducation(normalizeCell(cells.get(3)));
        row.setMajor(normalizeCell(cells.get(4)));

        String title = sanitizeMemberField(normalizeCell(cells.get(5)));
        String position = sanitizeMemberField(normalizeCell(cells.get(6)));
        String projectRole = sanitizeMemberField(normalizeCell(cells.get(7)));

        row.setTitle(blankToNull(title));
        row.setPosition(blankToNull(position));
        row.setProjectRole(blankToNull(projectRole));
        return row;
    }

    private static String sanitizeMemberField(String value) {
        if (StringUtils.isBlank(value) || isHeaderToken(value)) {
            return "";
        }
        return value;
    }

    private static boolean isHeaderToken(String value) {
        return "姓名".equals(value) || "性别".equals(value) || "年龄".equals(value)
            || "学历".equals(value) || "专业".equals(value) || "职称".equals(value)
            || "职务".equals(value);
    }

    private static Integer parseAge(String raw) {
        String s = normalizeCell(raw);
        if (StringUtils.isBlank(s) || "年龄".equals(s)) {
            return null;
        }
        try {
            return Integer.parseInt(s.replaceAll("\\D", ""));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static List<String> readRowCells(XWPFTableRow row) {
        if (row == null) {
            return List.of();
        }
        List<String> cells = new ArrayList<>(row.getTableCells().size());
        for (XWPFTableCell cell : row.getTableCells()) {
            cells.add(normalizeCell(cell.getText()));
        }
        return cells;
    }

    private static String normalizeCell(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('\u00A0', ' ').replace('\n', ' ').replaceAll("\\s{2,}", " ").trim();
    }

    private static String blankToNull(String value) {
        return StringUtils.isBlank(value) ? null : value;
    }
}
