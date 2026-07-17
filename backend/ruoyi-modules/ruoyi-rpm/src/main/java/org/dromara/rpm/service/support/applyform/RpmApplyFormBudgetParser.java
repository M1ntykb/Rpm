package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 《科研项目费用预算表》文本/表格解析：按模板科目顺序匹配行标签与预算额（万元）。
 */
final class RpmApplyFormBudgetParser {

    private static final Pattern AMOUNT = Pattern.compile("([\\d]+(?:\\.[\\d]+)?)");
    private static final Pattern YEAR_HEADER = Pattern.compile("^20\\d{2}年?$");

    private RpmApplyFormBudgetParser() {
    }

    static List<RpmApplyFormBudgetLineBo> parseFromText(String rawText) {
        if (StringUtils.isBlank(rawText)) {
            return List.of();
        }
        String block = extractBudgetBlock(rawText);
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        Map<String, String> remarks = new LinkedHashMap<>();
        List<RpmApplyBudgetSubjectRules.TemplateRow> template = RpmApplyBudgetSubjectRules.defaultTemplateRows();
        int cursor = 0;
        for (RpmApplyBudgetSubjectRules.TemplateRow row : template) {
            String key = labelKey(row.name());
            int idx = indexOfLabel(block, key, cursor);
            if (idx < 0) {
                continue;
            }
            cursor = idx + key.length();
            if (RpmApplyBudgetSubjectRules.isExpenseParent(row.code())) {
                continue;
            }
            AmountRemark parsed = readAmountRemarkAfter(block, cursor);
            if (parsed.amount() != null) {
                amounts.put(row.code(), parsed.amount());
            }
            if (StringUtils.isNotBlank(parsed.remark())) {
                remarks.put(row.code(), parsed.remark());
            }
            if (parsed.consumed() > 0) {
                cursor += parsed.consumed();
            }
        }
        return buildLines(amounts, remarks);
    }

    static List<RpmApplyFormBudgetLineBo> buildLines(Map<String, BigDecimal> amountsWan, Map<String, String> remarks) {
        List<RpmApplyFormBudgetLineBo> lines = new ArrayList<>();
        for (RpmApplyBudgetSubjectRules.TemplateRow row : RpmApplyBudgetSubjectRules.defaultTemplateRows()) {
            RpmApplyFormBudgetLineBo line = new RpmApplyFormBudgetLineBo();
            line.setSubjectCode(row.code());
            line.setSubjectName(row.name());
            line.setSortOrder(row.sort());
            BigDecimal wan = amountsWan.get(row.code());
            line.setAmountWan(wan != null ? scaleWan(wan) : BigDecimal.ZERO);
            if (remarks != null && remarks.containsKey(row.code())) {
                line.setRemark(StringUtils.trim(remarks.get(row.code())));
            }
            lines.add(line);
        }
        recomputeParentAmountsWan(lines);
        return lines;
    }

    static void recomputeParentAmountsWan(List<RpmApplyFormBudgetLineBo> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        Map<String, RpmApplyFormBudgetLineBo> byCode = new LinkedHashMap<>();
        for (RpmApplyFormBudgetLineBo line : lines) {
            if (line.getSubjectCode() != null) {
                byCode.put(line.getSubjectCode(), line);
            }
        }
        for (Map.Entry<String, List<String>> e : RpmApplyBudgetSubjectRules.expenseParentToChildrenMap().entrySet()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (String child : e.getValue()) {
                RpmApplyFormBudgetLineBo childLine = byCode.get(child);
                if (childLine != null && childLine.getAmountWan() != null) {
                    sum = sum.add(childLine.getAmountWan());
                }
            }
            RpmApplyFormBudgetLineBo parent = byCode.get(e.getKey());
            if (parent != null) {
                parent.setAmountWan(scaleWan(sum));
            }
        }
    }

    static boolean hasRecognizedAmounts(List<RpmApplyFormBudgetLineBo> lines) {
        if (lines == null || lines.isEmpty()) {
            return false;
        }
        for (RpmApplyFormBudgetLineBo line : lines) {
            if (line.getAmountWan() == null || line.getAmountWan().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            String code = line.getSubjectCode();
            if (code != null && RpmApplyBudgetSubjectRules.countsTowardExpenseTotal(code)) {
                return true;
            }
            if (code != null && code.startsWith("I")) {
                return true;
            }
        }
        return false;
    }

    static String extractBudgetBlock(String text) {
        String flat = text.replace('\r', ' ').replace('\n', ' ');
        int start = flat.indexOf("科研项目费用预算表");
        if (start < 0) {
            start = flat.indexOf("费用预算表");
        }
        if (start < 0) {
            return "";
        }
        int end = indexOfAny(flat, start + 1,
            "支出费用合计",
            "申报单位意见",
            "财务部意见",
            "科技创新工作委员会");
        if (end < 0) {
            end = flat.length();
        }
        return flat.substring(start, end);
    }

    static boolean labelsMatch(String templateName, String cellLabel) {
        String a = labelKey(templateName);
        String b = labelKey(cellLabel);
        if (StringUtils.isBlank(a) || StringUtils.isBlank(b)) {
            return false;
        }
        return a.equals(b) || a.endsWith(b) || b.endsWith(a);
    }

    static String labelKey(String name) {
        if (name == null) {
            return "";
        }
        return name.replace('\u00A0', ' ')
            .replace('　', ' ')
            .replaceAll("\\s+", "")
            .trim();
    }

    static BigDecimal parseAmountCell(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        String s = raw.replace('\u00A0', ' ').replace('\n', ' ').trim();
        if (YEAR_HEADER.matcher(s).matches() || s.contains("预算依据") || s.contains("发生额")) {
            return null;
        }
        Matcher m = AMOUNT.matcher(s);
        if (!m.find()) {
            return null;
        }
        try {
            return scaleWan(new BigDecimal(m.group(1)));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static String parseRemarkCell(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        String s = raw.replace('\u00A0', ' ').replace('\n', ' ').trim();
        if (s.isEmpty() || YEAR_HEADER.matcher(s).matches() || AMOUNT.matcher(s).matches()) {
            return null;
        }
        if (s.contains("预算依据") || s.contains("发生额")) {
            return null;
        }
        return s;
    }

    private static AmountRemark readAmountRemarkAfter(String block, int from) {
        if (from >= block.length()) {
            return AmountRemark.empty();
        }
        String tail = block.substring(from, Math.min(block.length(), from + 80));
        Matcher m = AMOUNT.matcher(tail);
        if (!m.find()) {
            return AmountRemark.empty();
        }
        BigDecimal amount = scaleWan(new BigDecimal(m.group(1)));
        return new AmountRemark(amount, null, m.end());
    }

    private static int indexOfLabel(String block, String key, int from) {
        if (StringUtils.isBlank(key)) {
            return -1;
        }
        String compact = block.replace(" ", "").replace('　', ' ');
        String keyCompact = key.replace(" ", "");
        int idx = compact.indexOf(keyCompact, Math.max(0, from - 20));
        return idx;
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

    private static BigDecimal scaleWan(BigDecimal wan) {
        return wan.setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    private record AmountRemark(BigDecimal amount, String remark, int consumed) {
        static AmountRemark empty() {
            return new AmountRemark(null, null, 0);
        }
    }
}
