package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.domain.vo.RpmApplyFormBudgetLineVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;

import java.math.BigDecimal;
import java.util.List;

/**
 * 申报表解析结果：预算明细合并与 recognizedFields 标记。
 */
final class RpmApplyFormBudgetParseSupport {

    private RpmApplyFormBudgetParseSupport() {
    }

    static void applyBudgetLines(RpmApplyFormParseVo vo, List<RpmApplyFormBudgetLineBo> parsed, ParseOptions opts) {
        if (vo == null || parsed == null || parsed.isEmpty()) {
            return;
        }
        if (opts != null && !opts.isParseBudgetTable()) {
            return;
        }
        if (!RpmApplyFormBudgetParser.hasRecognizedAmounts(parsed)) {
            vo.getParseNotes().add("预算表未识别到有效金额，请手工填写科研项目费用预算表");
            return;
        }
        vo.setBudgetLines(parsed.stream().map(RpmApplyFormBudgetLineVo::fromBo).toList());
        vo.getRecognizedFields().put("budgetLines", true);
        long filled = parsed.stream()
            .filter(l -> l.getAmountWan() != null && l.getAmountWan().compareTo(BigDecimal.ZERO) > 0)
            .count();
        vo.getParseNotes().add("预算表已识别 " + filled + " 行科目金额（万元），大类汇总已自动计算，请核对");
        syncCoverBudgetFromLines(vo, parsed);
    }

    /** 封面总经费/申请经费与支出+拨款合计一致时补全封面字段。 */
    private static void syncCoverBudgetFromLines(RpmApplyFormParseVo vo, List<RpmApplyFormBudgetLineBo> lines) {
        if (vo == null || lines == null) {
            return;
        }
        BigDecimal expense = BigDecimal.ZERO;
        BigDecimal income = BigDecimal.ZERO;
        for (RpmApplyFormBudgetLineBo line : lines) {
            if (line.getAmountWan() == null || line.getSubjectCode() == null) {
                continue;
            }
            if (line.getSubjectCode().startsWith("I")) {
                income = income.add(line.getAmountWan());
            } else if (RpmApplyBudgetSubjectRules.countsTowardExpenseTotal(line.getSubjectCode())) {
                expense = expense.add(line.getAmountWan());
            }
        }
        if (expense.compareTo(BigDecimal.ZERO) > 0 && vo.getTotalBudgetWan() == null) {
            vo.setTotalBudgetWan(expense);
            vo.getRecognizedFields().put("totalBudgetWan", true);
        }
        BigDecimal applied = expense.add(income);
        if (applied.compareTo(BigDecimal.ZERO) > 0 && vo.getAppliedBudgetWan() == null) {
            vo.setAppliedBudgetWan(applied);
            vo.getRecognizedFields().put("appliedBudgetWan", true);
        }
    }
}
