package org.dromara.rpm.service.support.applyform;

import java.util.regex.Pattern;

/**
 * Tesseract OCR 文本归一化：合并 CJK 字符间空格、修复常见 OCR 噪声，供 TemplateParser / MemberParser 使用。
 */
final class RpmApplyFormOcrTextNormalizer {

    /** CJK 与 CJK 之间的空格（OCR 常见「项 目 名 称」） */
    private static final Pattern CJK_INTERNAL_SPACE = Pattern.compile(
        "(?<=[\\u3400-\\u4dbf\\u4e00-\\u9fff])\\s+(?=[\\u3400-\\u4dbf\\u4e00-\\u9fff])");

    /** CJK 与标点/数字之间的空格 */
    private static final Pattern CJK_BOUNDARY_SPACE = Pattern.compile(
        "(?<=[\\u3400-\\u4dbf\\u4e00-\\u9fff])\\s+(?=[：:，,。.（(）)0-9])|"
            + "(?<=[：:，,。.（(）)0-9])\\s+(?=[\\u3400-\\u4dbf\\u4e00-\\u9fff])");

    /** 「2026. 01」→「2026.01」 */
    private static final Pattern SPACED_DOT_MONTH = Pattern.compile("(\\d{4})\\.\\s*(\\d{1,2})");

    /** 半角字母数字与 CJK 之间的空格 */
    private static final Pattern LATIN_CJK_SPACE = Pattern.compile(
        "(?<=[A-Za-z0-9])\\s+(?=[\\u3400-\\u4dbf\\u4e00-\\u9fff])|"
            + "(?<=[\\u3400-\\u4dbf\\u4e00-\\u9fff])\\s+(?=[A-Za-z0-9])");

    /** OCR 常把「项目」识别成「目」（项字丢失） */
    private static final Pattern DROPPED_XIANG = Pattern.compile("目(?=组|进|创)");

    /** 成员行：姓名与年龄之间性别误识为囗/口/O 等 */
    private static final Pattern MISREAD_GENDER_BEFORE_AGE = Pattern.compile(
        "([\\u4e00-\\u9fa5·]{2,12})\\s*[囗口〇O0oQqIl1|]\\s*(\\d{1,2})\\b");

    /** 成员行：姓名后直接跟年龄（性别列丢失） */
    private static final Pattern MISSING_GENDER_BEFORE_AGE = Pattern.compile(
        "([\\u4e00-\\u9fa5·]{2,12})\\s+(\\d{1,2})\\s+(本科|硕士|博士|专科|高中|职高|中级|高级|技术员|工程师|主任)");

    /** 成员区起始锚点（按优先级） */
    private static final String[] MEMBER_START_ANCHORS = {
        "项目组主要成员情况",
        "主要成员情况",
        "在本项目中所起的主要作用",
        "姓名性别年龄"
    };

    /** 成员区结束锚点 */
    private static final String[] MEMBER_END_ANCHORS = {
        "科研项目费用预算表",
        "科研项目资金概算表"
    };

    private RpmApplyFormOcrTextNormalizer() {
    }

    static String forTemplate(String rawText) {
        if (rawText == null) {
            return "";
        }
        String text = rawText.replace('\r', '\n');
        text = fixCommonOcrTypos(text);
        text = collapseCjkSpaces(text);
        text = repairDroppedXiang(text);
        text = SPACED_DOT_MONTH.matcher(text).replaceAll("$1.$2");
        return RpmApplyFormPdfTextNormalizer.forTemplate(text);
    }

    static String prepareRaw(String rawText) {
        if (rawText == null) {
            return "";
        }
        String text = fixCommonOcrTypos(rawText.replace('\r', '\n'));
        text = collapseCjkSpaces(text);
        return repairDroppedXiang(text);
    }

    /** 成员表专用归一化：在 {@link #prepareRaw} 基础上修复性别锚点与学历拆行。 */
    static String prepareMemberRaw(String rawText) {
        String text = prepareRaw(rawText);
        text = repairMemberGenderAnchors(text);
        text = repairEducationLineBreaks(text);
        return text;
    }

    static String extractMemberBlock(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        String text = prepareMemberRaw(rawText);
        int start = indexOfAny(text, MEMBER_START_ANCHORS);
        if (start < 0) {
            return "";
        }
        int end = indexOfAny(text, MEMBER_END_ANCHORS, start + 1);
        if (end < 0) {
            end = text.length();
        }
        return text.substring(start, end);
    }

    /** 成员区裁剪 OCR 结果：补全区段标题便于 MemberParser 定位。 */
    static String wrapMemberRegionOcr(String regionText) {
        if (regionText == null || regionText.isBlank()) {
            return "";
        }
        String prepared = prepareMemberRaw(regionText);
        if (prepared.contains("主要成员") || prepared.contains("项目组主要成员")) {
            return prepared;
        }
        return "项目组主要成员情况\n" + prepared;
    }

    private static int indexOfAny(String text, String[] keywords) {
        return indexOfAny(text, keywords, 0);
    }

    private static int indexOfAny(String text, String[] keywords, int fromIndex) {
        int best = -1;
        for (String keyword : keywords) {
            int idx = text.indexOf(keyword, Math.max(0, fromIndex));
            if (idx >= 0 && (best < 0 || idx < best)) {
                best = idx;
            }
        }
        return best;
    }

    static String repairDroppedXiang(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return DROPPED_XIANG.matcher(text).replaceAll("项目");
    }

    static String collapseCjkSpaces(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String prev;
        String cur = text;
        do {
            prev = cur;
            cur = CJK_INTERNAL_SPACE.matcher(prev).replaceAll("");
            cur = CJK_BOUNDARY_SPACE.matcher(cur).replaceAll("");
            cur = LATIN_CJK_SPACE.matcher(cur).replaceAll("");
        } while (!cur.equals(prev));
        return cur;
    }

    static int fuzzyIndexOf(String text, String keyword) {
        return fuzzyIndexOf(text, keyword, 0);
    }

    static int fuzzyIndexOf(String text, String keyword, int fromIndex) {
        if (text == null || keyword == null || keyword.isEmpty()) {
            return -1;
        }
        String collapsed = prepareRaw(text);
        String key = collapseCjkSpaces(keyword);
        return collapsed.indexOf(key, Math.max(0, fromIndex));
    }

    private static String fixCommonOcrTypos(String text) {
        return text
            .replace("Exce1l", "Excel")
            .replace("exce1l", "excel")
            .replace("OCR", "OCR");
    }

    static String repairMemberGenderAnchors(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String repaired = MISREAD_GENDER_BEFORE_AGE.matcher(text).replaceAll("$1 男 $2");
        return MISSING_GENDER_BEFORE_AGE.matcher(repaired).replaceAll("$1 男 $2");
    }

    /** 将「硕士研」+换行+「究生」等拆行合并，便于行首锚点聚类。 */
    static String repairEducationLineBreaks(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text
            .replaceAll("硕士研\\s*\\R+\\s*究生", "硕士研究生")
            .replaceAll("博士研\\s*\\R+\\s*究生", "博士研究生")
            .replaceAll("硕士研\\s+究生", "硕士研究生")
            .replaceAll("博士研\\s+究生", "博士研究生");
    }
}
