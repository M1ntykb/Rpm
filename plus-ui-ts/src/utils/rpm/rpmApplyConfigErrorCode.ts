import i18n from '@/lang';

/** 与后端 {@code RpmApplyConfigErrorMessages} 对齐（5209xx）。 */
export const RPM_APPLY_CONFIG_ERROR_CODE_MIN = 520901;
export const RPM_APPLY_CONFIG_ERROR_CODE_MAX = 520924;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520901: 'rpmApplyConfigError.planNotFound',
  520902: 'rpmApplyConfigError.planDeleteReferenced',
  520903: 'rpmApplyConfigError.planPublishStatusInvalid',
  520904: 'rpmApplyConfigError.planPublishWindowRequired',
  520905: 'rpmApplyConfigError.planCloseStatusInvalid',
  520906: 'rpmApplyConfigError.planDisableStatusInvalid',
  520907: 'rpmApplyConfigError.planReopenStatusInvalid',
  520908: 'rpmApplyConfigError.planCategoryInvalid',
  520909: 'rpmApplyConfigError.planEndBeforeStart',
  520910: 'rpmApplyConfigError.planCodeDuplicate',
  520911: 'rpmApplyConfigError.ruleNotFound',
  520912: 'rpmApplyConfigError.ruleCheckTypeInvalid',
  520913: 'rpmApplyConfigError.ruleCategoryRequired',
  520914: 'rpmApplyConfigError.ruleStageRequired',
  520915: 'rpmApplyConfigError.ruleCodeDuplicate',
  520916: 'rpmApplyConfigError.ruleCategoryInvalid',
  520917: 'rpmApplyConfigError.ruleStageInvalid',
  520921: 'rpmApplyConfigError.validationPlanNotSelected',
  520922: 'rpmApplyConfigError.validationPlanMissing',
  520923: 'rpmApplyConfigError.validationFailed',
  520924: 'rpmApplyConfigError.planPurposeInvalid'
};

export function isRpmApplyConfigErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_APPLY_CONFIG_ERROR_CODE_MIN && n <= RPM_APPLY_CONFIG_ERROR_CODE_MAX;
}

export function resolveRpmApplyConfigErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmApplyConfigErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
