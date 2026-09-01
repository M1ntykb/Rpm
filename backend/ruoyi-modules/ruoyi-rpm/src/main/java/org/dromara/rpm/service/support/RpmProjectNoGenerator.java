package org.dromara.rpm.service.support;

import org.dromara.common.core.utils.StringUtils;

import java.util.Collection;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 科研项目编号规则（华勘院起草口径）。
 * <p>格式：{@code HKYGS} + 年份4位 + {@code -} + 类别(A/B/C/O/X) + 可选专项标记 {@code Z} + 流水号（不补零）。
 * 例：普通 C 类 {@code HKYGS2026-C1}；C 类专项 {@code HKYGS2026-CZ1}。
 * 普通与专项流水各自独立递增。</p>
 */
public final class RpmProjectNoGenerator {

    public static final String ORG_PREFIX = "HKYGS";

    private RpmProjectNoGenerator() {
    }

    /**
     * 规范化类别：仅保留 A/B/C/O，其余为 X。
     */
    public static String normalizeCategory(String projectCategory) {
        String cat = StringUtils.isBlank(projectCategory) ? "X" : projectCategory.trim().toUpperCase(Locale.ROOT);
        if ("A".equals(cat) || "B".equals(cat) || "C".equals(cat) || "O".equals(cat)) {
            return cat;
        }
        return "X";
    }

    /**
     * 编号类别位：开放课题 K、合作研发 H，其余走 A/B/C/O/X。
     */
    public static String resolveNoToken(String projectCategory, String projectKind) {
        if (projectKind != null) {
            String kind = projectKind.trim().toUpperCase(Locale.ROOT);
            if ("OPEN_TOPIC".equals(kind)) {
                return "K";
            }
            if ("COOP_RD".equals(kind)) {
                return "H";
            }
        }
        return normalizeCategory(projectCategory);
    }

    /**
     * 编号前缀（不含流水），如 {@code HKYGS2026-C} / {@code HKYGS2026-CZ}。
     */
    public static String buildPrefix(int year, String projectCategory, boolean specialProject) {
        return buildPrefix(year, projectCategory, null, specialProject);
    }

    public static String buildPrefix(int year, String projectCategory, String projectKind, boolean specialProject) {
        String cat = resolveNoToken(projectCategory, projectKind);
        String stem = specialProject ? cat + "Z" : cat;
        return ORG_PREFIX + year + "-" + stem;
    }

    /**
     * 从已有编号中解析某前缀下的最大流水；无匹配时返回 0。
     */
    public static int maxSequence(Collection<String> projectNos, String prefix) {
        if (projectNos == null || projectNos.isEmpty() || StringUtils.isBlank(prefix)) {
            return 0;
        }
        Pattern pattern = Pattern.compile("^" + Pattern.quote(prefix) + "(\\d+)$");
        int max = 0;
        for (String no : projectNos) {
            if (StringUtils.isBlank(no)) {
                continue;
            }
            Matcher m = pattern.matcher(no.trim());
            if (!m.matches()) {
                continue;
            }
            try {
                max = Math.max(max, Integer.parseInt(m.group(1)));
            } catch (NumberFormatException ignored) {
                // skip malformed
            }
        }
        return max;
    }

    public static String format(String prefix, int sequence) {
        return prefix + sequence;
    }

    /**
     * 是否已符合华勘院编号格式。
     */
    public static boolean matchesOfficialFormat(String projectNo) {
        if (StringUtils.isBlank(projectNo)) {
            return false;
        }
        return projectNo.trim().matches("^HKYGS\\d{4}-[ABCOXKH]Z?\\d+$");
    }
}
