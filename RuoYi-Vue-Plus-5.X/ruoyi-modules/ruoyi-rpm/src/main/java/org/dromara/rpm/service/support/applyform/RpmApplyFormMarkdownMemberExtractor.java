package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 从 Unlimited-OCR Markdown 表格直接提取成员行（姓名/性别/年龄/职称等列）。
 */
public final class RpmApplyFormMarkdownMemberExtractor {

    private static final Pattern PIPE_TABLE_ROW = Pattern.compile("^\\|(.+)\\|$");
    private static final Pattern TABLE_SEPARATOR = Pattern.compile("^\\|[\\s\\-:|]+\\|$");
    private static final Pattern NAME_LIKE = Pattern.compile("[\\u4e00-\\u9fa5·]{2,12}");

    private RpmApplyFormMarkdownMemberExtractor() {
    }

    /**
     * 解析 Markdown 中的成员 pipe 表格；无法识别时返回空列表，由上层 fallback 到 OCR 文本 regex。
     */
    public static List<RpmProjectMemberBo> extractMembers(String markdown) {
        if (StringUtils.isBlank(markdown)) {
            return List.of();
        }
        List<String[]> tableRows = new ArrayList<>();
        boolean inMemberTable = false;
        for (String rawLine : markdown.replace("\r\n", "\n").split("\n")) {
            String line = rawLine.trim();
            if (TABLE_SEPARATOR.matcher(line).matches()) {
                inMemberTable = true;
                continue;
            }
            Matcher pipe = PIPE_TABLE_ROW.matcher(line);
            if (!pipe.matches()) {
                if (inMemberTable && !tableRows.isEmpty()) {
                    break;
                }
                continue;
            }
            String[] cells = splitCells(pipe.group(1));
            if (isHeaderRow(cells)) {
                inMemberTable = true;
                continue;
            }
            if (inMemberTable && looksLikeMemberRow(cells)) {
                tableRows.add(cells);
            }
        }
        if (tableRows.isEmpty()) {
            return List.of();
        }
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (String[] cells : tableRows) {
            RpmProjectMemberBo bo = rowToMember(cells);
            if (bo != null && StringUtils.isNotBlank(bo.getName())) {
                members.add(bo);
            }
        }
        return RpmApplyFormMemberParser.mergeAndCapOcrMembers(List.of(), members);
    }

    private static String[] splitCells(String pipeInner) {
        String[] raw = pipeInner.split("\\|");
        List<String> cells = new ArrayList<>();
        for (String cell : raw) {
            cells.add(cell.trim());
        }
        return cells.toArray(new String[0]);
    }

    private static boolean isHeaderRow(String[] cells) {
        if (cells.length == 0) {
            return false;
        }
        String joined = String.join("", cells);
        return joined.contains("姓名") || joined.contains("性别") || joined.contains("年龄");
    }

    private static boolean looksLikeMemberRow(String[] cells) {
        if (cells.length < 2) {
            return false;
        }
        return NAME_LIKE.matcher(cells[0]).find();
    }

    private static RpmProjectMemberBo rowToMember(String[] cells) {
        RpmProjectMemberBo bo = new RpmProjectMemberBo();
        bo.setName(cells[0]);
        if (cells.length > 1) {
            bo.setGender(normalizeGender(cells[1]));
        }
        if (cells.length > 2) {
            bo.setAge(parseAge(cells[2]));
        }
        if (cells.length > 3) {
            bo.setEducation(cells[3]);
        }
        if (cells.length > 4) {
            bo.setMajor(StringUtils.isBlank(cells[4]) ? null : cells[4]);
        }
        if (cells.length > 5) {
            bo.setTitle(StringUtils.isBlank(cells[5]) ? null : cells[5]);
        }
        if (cells.length > 6) {
            bo.setPosition(StringUtils.isBlank(cells[6]) ? null : cells[6]);
        }
        if (cells.length > 7) {
            bo.setProjectRole(StringUtils.isBlank(cells[7]) ? null : cells[7]);
        }
        return bo;
    }

    private static String normalizeGender(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        if (raw.contains("男")) {
            return "男";
        }
        if (raw.contains("女")) {
            return "女";
        }
        return raw.trim();
    }

    private static Integer parseAge(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        Matcher m = Pattern.compile("(\\d{1,2})").matcher(raw);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return null;
    }
}
