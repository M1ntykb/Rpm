package org.dromara.rpm.service.support.applyform;

import java.util.regex.Pattern;

/**
 * PDFBox 提取文本的归一化（M2：修复封面日期空格、单行化正文，供 TemplateParser 使用）。
 */
final class RpmApplyFormPdfTextNormalizer {

    private static final Pattern SPACED_CHINESE_DATE = Pattern.compile(
        "(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*日");

    private RpmApplyFormPdfTextNormalizer() {
    }

    static String forTemplate(String rawText) {
        if (rawText == null) {
            return "";
        }
        String text = rawText.replace('\r', ' ');
        text = SPACED_CHINESE_DATE.matcher(text).replaceAll("$1年$2月$3日");
        return text.replace('\n', ' ').replaceAll("\\s{2,}", " ").trim();
    }

    static String extractMemberBlock(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        String text = rawText.replace('\r', '\n');
        int start = text.indexOf("项目组主要成员情况");
        if (start < 0) {
            return "";
        }
        int end = text.indexOf("科研项目费用预算表", start);
        if (end < 0) {
            end = text.indexOf("科研项目资金概算表", start);
        }
        if (end < 0) {
            end = text.length();
        }
        return text.substring(start, end);
    }
}
