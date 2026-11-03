import i18n from '@/lang';

/** 与后端 {@code RpmBudgetErrorMessages} 对齐（5202xx）。 */
export const RPM_BUDGET_ERROR_CODE_MIN = 520201;
export const RPM_BUDGET_ERROR_CODE_MAX = 520249;

export const RpmBudgetErrorCode = {
  ITEM_PARENT_LINE_MUTATION: 520201,
  ITEM_AMOUNT_INVALID: 520202,
  ITEM_NOT_FOUND: 520203,
  BUDGET_NOT_FOUND: 520204,
  ITEM_TEMPLATE_ROW_DELETE_FORBIDDEN: 520205,
  ITEM_STALE_OR_MISSING: 520206,
  ITEM_ILLEGAL_SUBJECT_CODE: 520207,
  ITEM_NEGATIVE_AMOUNT: 520208,
  ITEM_DELETE_PARTIAL_MISSING: 520209,
  EXECUTION_NOT_FOUND: 520210,
  EXECUTION_DELETE_PARTIAL_MISSING: 520211,
  EXECUTION_AMOUNT_INVALID: 520212,
  EXECUTION_OCCUR_DATE_REQUIRED: 520213,
  EXECUTION_BUDGET_ITEM_NOT_FOUND: 520214,
  EXECUTION_ITEM_PROJECT_MISMATCH: 520215,
  EXECUTION_ITEM_BALANCE_EXCEEDED: 520216,
  EXECUTION_INVOICE_NOT_IN_PROJECT: 520217,
  BUDGET_DELETE_PARTIAL_MISSING: 520220,
  BUDGET_STATUS_INVALID: 520221,
  APPLY_BUDGET_LOCKED: 520230,
  APPLY_BUDGET_ITEMS_EMPTY: 520231,
  APPLY_BUDGET_DUPLICATE_SUBJECT: 520232,
  APPLY_BUDGET_TEMPLATE_INCOMPLETE: 520233,
  APPLY_BUDGET_TEMPLATE_MISSING: 520234,
  BUDGET_NOT_DRAFT: 520240,
  BUDGET_TRANSITION_INVALID: 520241,
  BUDGET_SUBMIT_ITEMS_EMPTY: 520242,
  BUDGET_REVISE_NOT_LOCKED: 520243,
  BUDGET_DRAFT_ALREADY_EXISTS: 520244,
  BUDGET_NOT_DRAFT_FOR_DELETE: 520245,
  HR_PROVIDER_UNAVAILABLE: 520246,
  HR_LEADER_NOT_RESOLVED: 520247
} as const;

const CODE_TO_I18N_KEY: Record<number, string> = {
  [RpmBudgetErrorCode.ITEM_PARENT_LINE_MUTATION]: 'rpmBudgetError.itemParentLineMutation',
  [RpmBudgetErrorCode.ITEM_AMOUNT_INVALID]: 'rpmBudgetError.itemAmountInvalid',
  [RpmBudgetErrorCode.ITEM_NOT_FOUND]: 'rpmBudgetError.itemNotFound',
  [RpmBudgetErrorCode.BUDGET_NOT_FOUND]: 'rpmBudgetError.budgetNotFound',
  [RpmBudgetErrorCode.ITEM_TEMPLATE_ROW_DELETE_FORBIDDEN]: 'rpmBudgetError.itemTemplateRowDeleteForbidden',
  [RpmBudgetErrorCode.ITEM_STALE_OR_MISSING]: 'rpmBudgetError.itemStaleOrMissing',
  [RpmBudgetErrorCode.ITEM_ILLEGAL_SUBJECT_CODE]: 'rpmBudgetError.itemIllegalSubjectCode',
  [RpmBudgetErrorCode.ITEM_NEGATIVE_AMOUNT]: 'rpmBudgetError.itemNegativeAmount',
  [RpmBudgetErrorCode.ITEM_DELETE_PARTIAL_MISSING]: 'rpmBudgetError.itemDeletePartialMissing',
  [RpmBudgetErrorCode.EXECUTION_NOT_FOUND]: 'rpmBudgetError.executionNotFound',
  [RpmBudgetErrorCode.EXECUTION_DELETE_PARTIAL_MISSING]: 'rpmBudgetError.executionDeletePartialMissing',
  [RpmBudgetErrorCode.EXECUTION_AMOUNT_INVALID]: 'rpmBudgetError.executionAmountInvalid',
  [RpmBudgetErrorCode.EXECUTION_OCCUR_DATE_REQUIRED]: 'rpmBudgetError.executionOccurDateRequired',
  [RpmBudgetErrorCode.EXECUTION_BUDGET_ITEM_NOT_FOUND]: 'rpmBudgetError.executionBudgetItemNotFound',
  [RpmBudgetErrorCode.EXECUTION_ITEM_PROJECT_MISMATCH]: 'rpmBudgetError.executionItemProjectMismatch',
  [RpmBudgetErrorCode.EXECUTION_ITEM_BALANCE_EXCEEDED]: 'rpmBudgetError.executionItemBalanceExceeded',
  [RpmBudgetErrorCode.EXECUTION_INVOICE_NOT_IN_PROJECT]: 'rpmBudgetError.executionInvoiceNotInProject',
  [RpmBudgetErrorCode.BUDGET_DELETE_PARTIAL_MISSING]: 'rpmBudgetError.budgetDeletePartialMissing',
  [RpmBudgetErrorCode.BUDGET_STATUS_INVALID]: 'rpmBudgetError.budgetStatusInvalid',
  [RpmBudgetErrorCode.APPLY_BUDGET_LOCKED]: 'rpmBudgetError.applyBudgetLocked',
  [RpmBudgetErrorCode.APPLY_BUDGET_ITEMS_EMPTY]: 'rpmBudgetError.applyBudgetItemsEmpty',
  [RpmBudgetErrorCode.APPLY_BUDGET_DUPLICATE_SUBJECT]: 'rpmBudgetError.applyBudgetDuplicateSubject',
  [RpmBudgetErrorCode.APPLY_BUDGET_TEMPLATE_INCOMPLETE]: 'rpmBudgetError.applyBudgetTemplateIncomplete',
  [RpmBudgetErrorCode.APPLY_BUDGET_TEMPLATE_MISSING]: 'rpmBudgetError.applyBudgetTemplateMissing',
  [RpmBudgetErrorCode.BUDGET_NOT_DRAFT]: 'rpmBudgetError.budgetNotDraft',
  [RpmBudgetErrorCode.BUDGET_TRANSITION_INVALID]: 'rpmBudgetError.budgetTransitionInvalid',
  [RpmBudgetErrorCode.BUDGET_SUBMIT_ITEMS_EMPTY]: 'rpmBudgetError.budgetSubmitItemsEmpty',
  [RpmBudgetErrorCode.BUDGET_REVISE_NOT_LOCKED]: 'rpmBudgetError.budgetReviseNotLocked',
  [RpmBudgetErrorCode.BUDGET_DRAFT_ALREADY_EXISTS]: 'rpmBudgetError.budgetDraftAlreadyExists',
  [RpmBudgetErrorCode.BUDGET_NOT_DRAFT_FOR_DELETE]: 'rpmBudgetError.budgetNotDraftForDelete',
  [RpmBudgetErrorCode.HR_PROVIDER_UNAVAILABLE]: 'rpmBudgetError.hrProviderUnavailable',
  [RpmBudgetErrorCode.HR_LEADER_NOT_RESOLVED]: 'rpmBudgetError.hrLeaderNotResolved'
};

export function isRpmBudgetErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_BUDGET_ERROR_CODE_MIN && n <= RPM_BUDGET_ERROR_CODE_MAX;
}

/** 优先返回当前语言下的 i18n 文案；未知码或未配置时返回 undefined。 */
export function resolveRpmBudgetErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmBudgetErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  if (te(key)) {
    return String(t(key));
  }
  return fallbackMsg;
}
