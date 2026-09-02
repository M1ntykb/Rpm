package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.DateUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmInvoiceRecord;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 预算执行 / 发票 / 里程碑更新写入项目履历（业务优化 5.9）。
 * <p>{@code field_code} 带实体前缀，避免同项目多条记录互相覆盖。
 */
@Component
@RequiredArgsConstructor
public class RpmBizChangeAuditSupport {

    public static final String CHANGE_TYPE_BUDGET_EXECUTION = "BUDGET_EXECUTION";
    public static final String CHANGE_TYPE_INVOICE = "INVOICE_RECORD";
    public static final String CHANGE_TYPE_MILESTONE = "MILESTONE";

    private final RpmProjectStatusLogService statusLogService;

    public void logBudgetExecutionUpdate(RpmProject project, RpmBudgetExecution before, RpmBudgetExecution after, String reason) {
        if (project == null || before == null || after == null || before.getExecutionId() == null) {
            return;
        }
        String prefix = "BE:" + before.getExecutionId() + ":";
        logChanged(project, CHANGE_TYPE_BUDGET_EXECUTION, reason, snapshotBudget(prefix, before), snapshotBudget(prefix, after));
    }

    public void logInvoiceUpdate(RpmProject project, RpmInvoiceRecord before, RpmInvoiceRecord after, String reason) {
        if (project == null || before == null || after == null || before.getInvoiceId() == null) {
            return;
        }
        String prefix = "INV:" + before.getInvoiceId() + ":";
        logChanged(project, CHANGE_TYPE_INVOICE, reason, snapshotInvoice(prefix, before), snapshotInvoice(prefix, after));
    }

    public void logMilestoneUpdate(RpmProject project, RpmProjectMilestone before, RpmProjectMilestone after, String reason) {
        if (project == null || before == null || after == null || before.getMilestoneId() == null) {
            return;
        }
        String prefix = "MS:" + before.getMilestoneId() + ":";
        logChanged(project, CHANGE_TYPE_MILESTONE, reason, snapshotMilestone(prefix, before), snapshotMilestone(prefix, after));
    }

    private void logChanged(RpmProject project, String changeType, String reason,
                            Map<String, String> before, Map<String, String> after) {
        Long uid = currentUserId();
        Date now = new Date();
        String r = StringUtils.blankToDefault(reason, "修改");
        for (String key : after.keySet()) {
            statusLogService.saveIfChanged(project, changeType, key, before.get(key), after.get(key), r, uid, now);
        }
    }

    private static Map<String, String> snapshotBudget(String prefix, RpmBudgetExecution e) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(prefix + "amount", decimal(e.getAmount()));
        m.put(prefix + "occurDate", formatDate(e.getOccurDate()));
        m.put(prefix + "budgetItemId", e.getBudgetItemId() == null ? "" : String.valueOf(e.getBudgetItemId()));
        m.put(prefix + "voucherNo", StringUtils.blankToDefault(e.getVoucherNo(), ""));
        m.put(prefix + "summary", StringUtils.blankToDefault(e.getSummary(), ""));
        m.put(prefix + "executionType", StringUtils.blankToDefault(e.getExecutionType(), ""));
        return fingerprintMap(m);
    }

    private static Map<String, String> snapshotInvoice(String prefix, RpmInvoiceRecord e) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(prefix + "amountWithTax", decimal(e.getAmountWithTax()));
        m.put(prefix + "invoiceNumber", StringUtils.blankToDefault(e.getInvoiceNumber(), ""));
        m.put(prefix + "invoiceDate", formatDate(e.getInvoiceDate()));
        m.put(prefix + "subjectCode", StringUtils.blankToDefault(e.getSubjectCode(), ""));
        m.put(prefix + "sellerName", StringUtils.blankToDefault(e.getSellerName(), ""));
        m.put(prefix + "summary", StringUtils.blankToDefault(e.getSummary(), ""));
        return fingerprintMap(m);
    }

    private static Map<String, String> snapshotMilestone(String prefix, RpmProjectMilestone e) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(prefix + "name", StringUtils.blankToDefault(e.getMilestoneName(), ""));
        m.put(prefix + "status", StringUtils.blankToDefault(e.getMilestoneStatus(), ""));
        m.put(prefix + "planDate", formatDate(e.getPlanDate()));
        m.put(prefix + "actualDate", formatDate(e.getActualDate()));
        m.put(prefix + "predecessorId", e.getPredecessorId() == null ? "" : String.valueOf(e.getPredecessorId()));
        m.put(prefix + "completionNote", StringUtils.blankToDefault(e.getCompletionNote(), ""));
        return fingerprintMap(m);
    }

    private static Map<String, String> fingerprintMap(Map<String, String> raw) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : raw.entrySet()) {
            out.put(e.getKey(), RpmApplyFormDataQualitySupport.fingerprint(e.getValue()));
        }
        return out;
    }

    private static String formatDate(Date date) {
        return date == null ? "" : DateUtils.formatDate(date);
    }

    private static String decimal(BigDecimal n) {
        return n == null ? "" : n.stripTrailingZeros().toPlainString();
    }

    private static Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception ignored) {
            return null;
        }
    }
}
