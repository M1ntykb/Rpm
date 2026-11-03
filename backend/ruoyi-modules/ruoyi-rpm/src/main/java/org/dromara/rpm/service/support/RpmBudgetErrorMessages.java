package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 科研经费 / 预算明细域统一业务异常（错误码段 {@code 5202xx}）。
 *
 * <p>与 {@link RpmApprovalErrorMessages}（5201xx 审批链路）分离，便于前端与脚本按码分流。</p>
 */
public final class RpmBudgetErrorMessages {

    private RpmBudgetErrorMessages() {
    }

    // --- 预算明细 (520201~520209) ---

    /** 单条保存费用大类行（须走 applyTable 整表保存）。 */
    public static final int CODE_ITEM_PARENT_LINE_MUTATION = 520201;
    /** 预算金额为空或小于 0。 */
    public static final int CODE_ITEM_AMOUNT_INVALID = 520202;
    /** 预算明细不存在。 */
    public static final int CODE_ITEM_NOT_FOUND = 520203;
    /** 预算主表不存在。 */
    public static final int CODE_BUDGET_NOT_FOUND = 520204;
    /** 标准预算表模板行不可删除。 */
    public static final int CODE_ITEM_TEMPLATE_ROW_DELETE_FORBIDDEN = 520205;
    /** 批量保存时明细不存在或已变更。 */
    public static final int CODE_ITEM_STALE_OR_MISSING = 520206;
    /** 非法预算科目编码。 */
    public static final int CODE_ITEM_ILLEGAL_SUBJECT_CODE = 520207;
    /** 预算金额不能为负数（带科目名）。 */
    public static final int CODE_ITEM_NEGATIVE_AMOUNT = 520208;
    /** 删除时部分明细不存在。 */
    public static final int CODE_ITEM_DELETE_PARTIAL_MISSING = 520209;

    // --- 预算执行 (520210~520219) ---

    /** 预算执行记录不存在。 */
    public static final int CODE_EXECUTION_NOT_FOUND = 520210;
    /** 删除时部分执行记录不存在。 */
    public static final int CODE_EXECUTION_DELETE_PARTIAL_MISSING = 520211;
    /** 发生金额须大于 0。 */
    public static final int CODE_EXECUTION_AMOUNT_INVALID = 520212;
    /** 发生日期不能为空。 */
    public static final int CODE_EXECUTION_OCCUR_DATE_REQUIRED = 520213;
    /** 执行关联的预算明细不存在。 */
    public static final int CODE_EXECUTION_BUDGET_ITEM_NOT_FOUND = 520214;
    /** 执行关联的预算明细不属于当前项目。 */
    public static final int CODE_EXECUTION_ITEM_PROJECT_MISMATCH = 520215;
    /** 执行累计超出预算明细额度。 */
    public static final int CODE_EXECUTION_ITEM_BALANCE_EXCEEDED = 520216;
    /** 关联发票不存在，或不属于当前项目。 */
    public static final int CODE_EXECUTION_INVOICE_NOT_IN_PROJECT = 520217;

    // --- 预算主表 (520220~520229) ---

    /** 删除时部分预算主表记录不存在。 */
    public static final int CODE_BUDGET_DELETE_PARTIAL_MISSING = 520220;
    /** 预算状态非法。 */
    public static final int CODE_BUDGET_STATUS_INVALID = 520221;

    // --- 预算版本流 (520240~520249) ---

    /** 仅草稿可编辑。 */
    public static final int CODE_BUDGET_NOT_DRAFT = 520240;
    /** 状态流转非法。 */
    public static final int CODE_BUDGET_TRANSITION_INVALID = 520241;
    /** 提交须至少一条明细。 */
    public static final int CODE_BUDGET_SUBMIT_ITEMS_EMPTY = 520242;
    /** 仅已锁定版本可变更修订。 */
    public static final int CODE_BUDGET_REVISE_NOT_LOCKED = 520243;
    /** 该项目已有草稿版本。 */
    public static final int CODE_BUDGET_DRAFT_ALREADY_EXISTS = 520244;
    /** 非草稿版本不可删除。 */
    public static final int CODE_BUDGET_NOT_DRAFT_FOR_DELETE = 520245;
    /** 人事主数据提供者不可用。 */
    public static final int CODE_HR_PROVIDER_UNAVAILABLE = 520246;
    /** 人事主数据未解析到项目负责人。 */
    public static final int CODE_HR_LEADER_NOT_RESOLVED = 520247;

    // --- 申报预算 (520230~520239) ---

    /** 申报预算版本已锁定。 */
    public static final int CODE_APPLY_BUDGET_LOCKED = 520230;
    /** 申报预算明细为空。 */
    public static final int CODE_APPLY_BUDGET_ITEMS_EMPTY = 520231;
    /** 申报预算科目编码重复。 */
    public static final int CODE_APPLY_BUDGET_DUPLICATE_SUBJECT = 520232;
    /** 申报预算缺少模板科目（数量不全）。 */
    public static final int CODE_APPLY_BUDGET_TEMPLATE_INCOMPLETE = 520233;
    /** 申报预算缺少指定模板科目。 */
    public static final int CODE_APPLY_BUDGET_TEMPLATE_MISSING = 520234;

    public static final String ITEM_PARENT_LINE_MUTATION =
        "费用大类金额由小类汇总，请使用「科研项目费用预算表」整表保存（PUT /rpm/project/budget/item/applyTable）";
    public static final String ITEM_AMOUNT_INVALID = "预算金额不能为空且不能小于0";
    public static final String ITEM_NOT_FOUND = "预算明细不存在";
    public static final String BUDGET_NOT_FOUND = "预算主表不存在";
    public static final String ITEM_TEMPLATE_ROW_DELETE_FORBIDDEN = "标准预算表行不可删除：{}";
    public static final String ITEM_STALE_OR_MISSING = "预算明细不存在或已变更";
    public static final String ITEM_ILLEGAL_SUBJECT_CODE = "非法预算科目编码：{}";
    public static final String ITEM_NEGATIVE_AMOUNT = "预算金额不能为负数：{}";
    public static final String ITEM_DELETE_PARTIAL_MISSING = "预算明细不存在或已删除";

    public static final String EXECUTION_NOT_FOUND = "预算执行记录不存在";
    public static final String EXECUTION_DELETE_PARTIAL_MISSING = "预算执行记录不存在或已删除";
    public static final String EXECUTION_AMOUNT_INVALID = "发生金额必须大于0";
    public static final String EXECUTION_OCCUR_DATE_REQUIRED = "发生日期不能为空";
    public static final String EXECUTION_BUDGET_ITEM_NOT_FOUND = "关联预算明细不存在";
    public static final String EXECUTION_ITEM_PROJECT_MISMATCH = "预算执行关联的预算明细不属于当前项目";
    public static final String EXECUTION_ITEM_BALANCE_EXCEEDED =
        "预算执行累计金额超出预算明细额度，当前明细可执行余额不足";
    public static final String EXECUTION_INVOICE_NOT_IN_PROJECT = "关联发票不存在或不属于当前项目";

    public static final String BUDGET_DELETE_PARTIAL_MISSING = "预算记录不存在或已删除";
    public static final String BUDGET_STATUS_INVALID = "预算状态仅支持 0/1/2/3";

    public static final String BUDGET_NOT_DRAFT = "仅草稿状态的预算版本可编辑";
    public static final String BUDGET_TRANSITION_INVALID = "当前预算状态不允许该操作";
    public static final String BUDGET_SUBMIT_ITEMS_EMPTY = "提交预算版本须至少一条明细";
    public static final String BUDGET_REVISE_NOT_LOCKED = "仅已锁定版本可发起变更修订";
    public static final String BUDGET_DRAFT_ALREADY_EXISTS = "该项目已有草稿预算版本，请先处理后再新建或修订";
    public static final String BUDGET_NOT_DRAFT_FOR_DELETE = "仅草稿状态的预算版本可删除";

    public static final String HR_PROVIDER_UNAVAILABLE = "人事主数据提供者不可用，请检查 rpm.hr 配置";
    public static final String HR_LEADER_NOT_RESOLVED = "人事主数据未解析到项目负责人";

    public static final String APPLY_BUDGET_LOCKED = "该申报预算版本已锁定，无法修改";
    public static final String APPLY_BUDGET_ITEMS_EMPTY = "预算明细不能为空";
    public static final String APPLY_BUDGET_DUPLICATE_SUBJECT = "预算科目编码重复：{}";
    public static final String APPLY_BUDGET_TEMPLATE_INCOMPLETE = "预算明细缺少模板科目，请刷新页面后重试";
    public static final String APPLY_BUDGET_TEMPLATE_MISSING = "预算明细缺少模板科目：{}";

    public static ServiceException itemParentLineMutation() {
        return new ServiceException(ITEM_PARENT_LINE_MUTATION, CODE_ITEM_PARENT_LINE_MUTATION);
    }

    public static ServiceException itemAmountInvalid() {
        return new ServiceException(ITEM_AMOUNT_INVALID, CODE_ITEM_AMOUNT_INVALID);
    }

    public static ServiceException itemNotFound() {
        return new ServiceException(ITEM_NOT_FOUND, CODE_ITEM_NOT_FOUND);
    }

    public static ServiceException budgetNotFound() {
        return new ServiceException(BUDGET_NOT_FOUND, CODE_BUDGET_NOT_FOUND);
    }

    public static ServiceException itemTemplateRowDeleteForbidden(String subjectName) {
        return new ServiceException(
            ITEM_TEMPLATE_ROW_DELETE_FORBIDDEN.replace("{}", subjectName),
            CODE_ITEM_TEMPLATE_ROW_DELETE_FORBIDDEN);
    }

    public static ServiceException itemStaleOrMissing() {
        return new ServiceException(ITEM_STALE_OR_MISSING, CODE_ITEM_STALE_OR_MISSING);
    }

    public static ServiceException itemIllegalSubjectCode(String subjectCode) {
        return new ServiceException(
            ITEM_ILLEGAL_SUBJECT_CODE.replace("{}", subjectCode),
            CODE_ITEM_ILLEGAL_SUBJECT_CODE);
    }

    public static ServiceException itemNegativeAmount(String subjectName) {
        return new ServiceException(
            ITEM_NEGATIVE_AMOUNT.replace("{}", subjectName),
            CODE_ITEM_NEGATIVE_AMOUNT);
    }

    public static ServiceException itemDeletePartialMissing() {
        return new ServiceException(ITEM_DELETE_PARTIAL_MISSING, CODE_ITEM_DELETE_PARTIAL_MISSING);
    }

    public static ServiceException executionNotFound() {
        return new ServiceException(EXECUTION_NOT_FOUND, CODE_EXECUTION_NOT_FOUND);
    }

    public static ServiceException executionDeletePartialMissing() {
        return new ServiceException(EXECUTION_DELETE_PARTIAL_MISSING, CODE_EXECUTION_DELETE_PARTIAL_MISSING);
    }

    public static ServiceException executionAmountInvalid() {
        return new ServiceException(EXECUTION_AMOUNT_INVALID, CODE_EXECUTION_AMOUNT_INVALID);
    }

    public static ServiceException executionOccurDateRequired() {
        return new ServiceException(EXECUTION_OCCUR_DATE_REQUIRED, CODE_EXECUTION_OCCUR_DATE_REQUIRED);
    }

    public static ServiceException executionBudgetItemNotFound() {
        return new ServiceException(EXECUTION_BUDGET_ITEM_NOT_FOUND, CODE_EXECUTION_BUDGET_ITEM_NOT_FOUND);
    }

    public static ServiceException executionItemProjectMismatch() {
        return new ServiceException(EXECUTION_ITEM_PROJECT_MISMATCH, CODE_EXECUTION_ITEM_PROJECT_MISMATCH);
    }

    public static ServiceException executionItemBalanceExceeded() {
        return new ServiceException(EXECUTION_ITEM_BALANCE_EXCEEDED, CODE_EXECUTION_ITEM_BALANCE_EXCEEDED);
    }

    public static ServiceException executionInvoiceNotInProject() {
        return new ServiceException(EXECUTION_INVOICE_NOT_IN_PROJECT, CODE_EXECUTION_INVOICE_NOT_IN_PROJECT);
    }

    public static ServiceException budgetDeletePartialMissing() {
        return new ServiceException(BUDGET_DELETE_PARTIAL_MISSING, CODE_BUDGET_DELETE_PARTIAL_MISSING);
    }

    public static ServiceException budgetStatusInvalid() {
        return new ServiceException(BUDGET_STATUS_INVALID, CODE_BUDGET_STATUS_INVALID);
    }

    public static ServiceException budgetNotDraft() {
        return new ServiceException(BUDGET_NOT_DRAFT, CODE_BUDGET_NOT_DRAFT);
    }

    public static ServiceException budgetTransitionInvalid() {
        return new ServiceException(BUDGET_TRANSITION_INVALID, CODE_BUDGET_TRANSITION_INVALID);
    }

    public static ServiceException budgetSubmitItemsEmpty() {
        return new ServiceException(BUDGET_SUBMIT_ITEMS_EMPTY, CODE_BUDGET_SUBMIT_ITEMS_EMPTY);
    }

    public static ServiceException budgetReviseNotLocked() {
        return new ServiceException(BUDGET_REVISE_NOT_LOCKED, CODE_BUDGET_REVISE_NOT_LOCKED);
    }

    public static ServiceException budgetDraftAlreadyExists() {
        return new ServiceException(BUDGET_DRAFT_ALREADY_EXISTS, CODE_BUDGET_DRAFT_ALREADY_EXISTS);
    }

    public static ServiceException budgetNotDraftForDelete() {
        return new ServiceException(BUDGET_NOT_DRAFT_FOR_DELETE, CODE_BUDGET_NOT_DRAFT_FOR_DELETE);
    }

    public static ServiceException hrProviderUnavailable() {
        return new ServiceException(HR_PROVIDER_UNAVAILABLE, CODE_HR_PROVIDER_UNAVAILABLE);
    }

    public static ServiceException hrLeaderNotResolved() {
        return new ServiceException(HR_LEADER_NOT_RESOLVED, CODE_HR_LEADER_NOT_RESOLVED);
    }

    public static ServiceException applyBudgetLocked() {
        return new ServiceException(APPLY_BUDGET_LOCKED, CODE_APPLY_BUDGET_LOCKED);
    }

    public static ServiceException applyBudgetItemsEmpty() {
        return new ServiceException(APPLY_BUDGET_ITEMS_EMPTY, CODE_APPLY_BUDGET_ITEMS_EMPTY);
    }

    public static ServiceException applyBudgetDuplicateSubject(String codes) {
        return new ServiceException(
            APPLY_BUDGET_DUPLICATE_SUBJECT.replace("{}", codes),
            CODE_APPLY_BUDGET_DUPLICATE_SUBJECT);
    }

    public static ServiceException applyBudgetTemplateIncomplete() {
        return new ServiceException(APPLY_BUDGET_TEMPLATE_INCOMPLETE, CODE_APPLY_BUDGET_TEMPLATE_INCOMPLETE);
    }

    public static ServiceException applyBudgetTemplateMissing(String code) {
        return new ServiceException(
            APPLY_BUDGET_TEMPLATE_MISSING.replace("{}", code),
            CODE_APPLY_BUDGET_TEMPLATE_MISSING);
    }
}
