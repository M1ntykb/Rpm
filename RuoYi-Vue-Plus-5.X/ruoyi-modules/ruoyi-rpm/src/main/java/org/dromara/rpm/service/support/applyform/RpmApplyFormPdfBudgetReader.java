package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PDF 文本层《科研项目费用预算表》：按行解析。
 * PDFBox 按坐标排序后常见「20 1.软件 2.8」同行结构；扁平串游标解析会把序号误当金额。
 */
public final class RpmApplyFormPdfBudgetReader {

    /** 子目行：可选表序号 + 「1.软件 2.8」或「2.专利权0.3」（金额可紧贴科目名） */
    private static final Pattern CHILD_AMOUNT_LINE = Pattern.compile(
        "^(?:\\d+\\s+)?(\\d+\\.\\S+?)\\s*([\\d]+(?:\\.[\\d]+)?)\\s*$");
    private static final Pattern TRAILING_AMOUNT = Pattern.compile("([\\d]+(?:\\.[\\d]+)?)\\s*$");

    private RpmApplyFormPdfBudgetReader() {
    }

    public static List<RpmApplyFormBudgetLineBo> parse(String rawPdfText) {
        if (StringUtils.isBlank(rawPdfText)) {
            return List.of();
        }
        String section = extractBudgetSection(rawPdfText);
        if (StringUtils.isBlank(section)) {
            return List.of();
        }
        List<String> lines = splitLines(section);
        BigDecimal declaredTotal = extractDeclaredTotal(lines);
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();

        for (String line : lines) {
            String row = normalizeLine(line);
            if (StringUtils.isBlank(row)) {
                continue;
            }
            Matcher child = CHILD_AMOUNT_LINE.matcher(row);
            if (!child.matches()) {
                continue;
            }
            BigDecimal amount = parseAmount(child.group(2));
            if (amount == null) {
                continue;
            }
            if (declaredTotal != null && amount.compareTo(declaredTotal) > 0) {
                continue;
            }
            String code = matchSubjectCode(child.group(1).trim());
            if (code == null || RpmApplyBudgetSubjectRules.isExpenseParent(code)) {
                continue;
            }
            amounts.put(code, amount);
        }

        List<RpmApplyFormBudgetLineBo> result = RpmApplyFormBudgetParser.buildLines(amounts, Map.of());
        if (!passesSanity(result, declaredTotal)) {
            return List.of();
        }
        return result;
    }

    static String extractBudgetSection(String text) {
        String normalized = text.replace('\r', '\n');
        int start = normalized.indexOf("科研项目费用预算表");
        if (start < 0) {
            start = normalized.indexOf("费用预算表");
        }
        if (start < 0) {
            return "";
        }
        int end = indexOfAny(normalized, start + 1,
            "申报单位意见",
            "财务部意见",
            "科技创新工作委员会",
            "科研项目资金概算表");
        if (end < 0) {
            end = normalized.length();
        }
        return normalized.substring(start, end);
    }

    private static List<String> splitLines(String section) {
        List<String> lines = new ArrayList<>();
        for (String line : section.split("\n")) {
            if (StringUtils.isNotBlank(line)) {
                lines.add(line);
            }
        }
        return lines;
    }

    private static String normalizeLine(String line) {
        return line.replace('\u00A0', ' ').replace('　', ' ').replaceAll("\\s{2,}", " ").trim();
    }

    private static BigDecimal extractDeclaredTotal(List<String> lines) {
        BigDecimal expenseTotal = null;
        BigDecimal incomeTotal = null;
        for (String line : lines) {
            String row = stripLeadingSerial(normalizeLine(line));
            if (row.contains("支出费用合计")) {
                expenseTotal = trailingAmount(row);
            } else if (row.contains("收入资金合计")) {
                incomeTotal = trailingAmount(row);
            }
        }
        if (incomeTotal != null) {
            return incomeTotal;
        }
        return expenseTotal;
    }

    private static BigDecimal trailingAmount(String row) {
        Matcher m = TRAILING_AMOUNT.matcher(row);
        if (!m.find()) {
            return null;
        }
        return parseAmount(m.group(1));
    }

    private static String stripLeadingSerial(String row) {
        return row.replaceFirst("^\\d+\\s+", "");
    }

    private static String matchSubjectCode(String labelPart) {
        for (RpmApplyBudgetSubjectRules.TemplateRow row : RpmApplyBudgetSubjectRules.defaultTemplateRows()) {
            if (RpmApplyBudgetSubjectRules.isExpenseParent(row.code())) {
                continue;
            }
            if (RpmApplyFormBudgetParser.labelsMatch(row.name(), labelPart)) {
                return row.code();
            }
        }
        return null;
    }

    private static boolean passesSanity(List<RpmApplyFormBudgetLineBo> lines, BigDecimal declaredTotal) {
        if (!RpmApplyFormBudgetParser.hasRecognizedAmounts(lines)) {
            return false;
        }
        if (declaredTotal == null) {
            return true;
        }
        BigDecimal sum = BigDecimal.ZERO;
        int nonZeroLeaves = 0;
        for (RpmApplyFormBudgetLineBo line : lines) {
            if (line.getAmountWan() == null || line.getAmountWan().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            String code = line.getSubjectCode();
            if (code == null || RpmApplyBudgetSubjectRules.isExpenseParent(code)) {
                continue;
            }
            if (RpmApplyBudgetSubjectRules.countsTowardExpenseTotal(code) || code.startsWith("I")) {
                sum = sum.add(line.getAmountWan());
                nonZeroLeaves++;
            }
        }
        if (sum.compareTo(declaredTotal.add(new BigDecimal("0.02"))) > 0) {
            return false;
        }
        if (nonZeroLeaves > 6 && sum.subtract(declaredTotal).abs().compareTo(new BigDecimal("0.05")) > 0) {
            return false;
        }
        return true;
    }

    private static BigDecimal parseAmount(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static int indexOfAny(String text, int from, String... keys) {
        int best = -1;
        for (String key : keys) {
            int idx = text.indexOf(key, from);
            if (idx >= 0 && (best < 0 || idx < best)) {
                best = idx;
            }
        }
        return best;
    }
}
