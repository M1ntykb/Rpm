package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 申报表成员表（8 列）解析，与 docx/doc 表格行列无关。
 */
final class RpmApplyFormMemberTableParse {

    private static final Pattern CHINESE_NAME = Pattern.compile("^[\\u4e00-\\u9fa5·A-Za-z]{2,12}$");

    private RpmApplyFormMemberTableParse() {
    }

    static List<RpmProjectMemberBo> parseMembers(List<List<String>> tableRows) {
        if (tableRows == null || tableRows.isEmpty()) {
            return List.of();
        }
        int headerRow = findMemberHeaderRow(tableRows);
        if (headerRow < 0) {
            return List.of();
        }
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (int r = headerRow + 1; r < tableRows.size(); r++) {
            List<String> cells = tableRows.get(r);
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

    private static int findMemberHeaderRow(List<List<String>> tableRows) {
        for (int r = 0; r < tableRows.size(); r++) {
            List<String> cells = tableRows.get(r);
            if (cells == null || cells.isEmpty()) {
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
        if (cells == null || cells.size() < 8) {
            return null;
        }
        String name = cells.get(0);
        if (StringUtils.isBlank(name) || "姓名".equals(name) || !CHINESE_NAME.matcher(name).matches()) {
            return null;
        }
        RpmProjectMemberBo row = new RpmProjectMemberBo();
        row.setName(name);
        row.setGender(cells.get(1));
        row.setAge(parseAge(cells.get(2)));
        row.setEducation(cells.get(3));
        row.setMajor(cells.get(4));
        String title = sanitizeMemberField(cells.get(5));
        String position = sanitizeMemberField(cells.get(6));
        String projectRole = sanitizeMemberField(cells.get(7));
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
        if (StringUtils.isBlank(raw) || "年龄".equals(raw)) {
            return null;
        }
        try {
            return Integer.parseInt(raw.replaceAll("\\D", ""));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String blankToNull(String value) {
        return StringUtils.isBlank(value) ? null : value;
    }
}
