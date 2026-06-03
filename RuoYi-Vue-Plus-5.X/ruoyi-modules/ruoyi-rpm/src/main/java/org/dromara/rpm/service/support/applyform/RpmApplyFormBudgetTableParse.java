package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 申报表费用预算表解析（费用项目在 col1，金额多在 col2），docx/doc 共用。
 */
final class RpmApplyFormBudgetTableParse {

    private RpmApplyFormBudgetTableParse() {
    }

    static List<RpmApplyFormBudgetLineBo> parse(List<List<String>> tableRows) {
        if (tableRows == null || tableRows.isEmpty()) {
            return List.of();
        }
        int startRow = findBudgetStartRow(tableRows);
        if (startRow < 0) {
            return List.of();
        }
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        Map<String, String> remarks = new LinkedHashMap<>();
        List<RpmApplyBudgetSubjectRules.TemplateRow> template = RpmApplyBudgetSubjectRules.defaultTemplateRows();
        int templateIdx = 0;
        for (int r = startRow; r < tableRows.size(); r++) {
            List<String> cells = tableRows.get(r);
            if (cells == null || cells.isEmpty()) {
                continue;
            }
            String label = cellAt(cells, 1);
            if (StringUtils.isBlank(label)) {
                String joined = String.join("", cells);
                if (joined.contains("费用项目") && joined.contains("预算")) {
                    continue;
                }
                continue;
            }
            if (isBudgetEnd(label)) {
                break;
            }
            while (templateIdx < template.size()
                && !RpmApplyFormBudgetParser.labelsMatch(template.get(templateIdx).name(), label)) {
                templateIdx++;
            }
            if (templateIdx >= template.size()) {
                break;
            }
            RpmApplyBudgetSubjectRules.TemplateRow matched = template.get(templateIdx);
            templateIdx++;
            if (RpmApplyBudgetSubjectRules.isExpenseParent(matched.code())) {
                continue;
            }
            BigDecimal amount = firstAmount(cells, 2, 3, 4);
            if (amount != null) {
                amounts.put(matched.code(), amount);
            }
            String remark = firstRemark(cells, 3, 4, 5);
            if (StringUtils.isNotBlank(remark)) {
                remarks.put(matched.code(), remark);
            }
        }
        return RpmApplyFormBudgetParser.buildLines(amounts, remarks);
    }

    private static int findBudgetStartRow(List<List<String>> tableRows) {
        for (int r = 0; r < tableRows.size(); r++) {
            List<String> cells = tableRows.get(r);
            if (cells == null) {
                continue;
            }
            String label = cellAt(cells, 1);
            if (StringUtils.isBlank(label)) {
                String joined = String.join("", cells);
                if (joined.contains("费用项目") && joined.contains("预算")) {
                    return r + 1;
                }
                continue;
            }
            if (label.contains("一、研发活动") || label.startsWith("一、")) {
                return r;
            }
        }
        return -1;
    }

    private static boolean isBudgetEnd(String label) {
        return label.contains("支出费用合计")
            || label.contains("申报单位意见")
            || label.contains("财务部意见")
            || label.contains("收入资金合计");
    }

    private static BigDecimal firstAmount(List<String> cells, int... indexes) {
        for (int i : indexes) {
            BigDecimal amount = RpmApplyFormBudgetParser.parseAmountCell(cellAt(cells, i));
            if (amount != null) {
                return amount;
            }
        }
        return null;
    }

    private static String firstRemark(List<String> cells, int... indexes) {
        for (int i : indexes) {
            String remark = RpmApplyFormBudgetParser.parseRemarkCell(cellAt(cells, i));
            if (StringUtils.isNotBlank(remark)) {
                return remark;
            }
        }
        return null;
    }

    private static String cellAt(List<String> cells, int index) {
        if (cells == null || index < 0 || index >= cells.size()) {
            return "";
        }
        return cells.get(index);
    }
}
