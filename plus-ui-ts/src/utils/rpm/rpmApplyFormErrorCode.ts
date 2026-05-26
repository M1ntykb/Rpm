import i18n from '@/lang';

/** 与后端 {@link RpmApplyFormParseException} 对齐（520307–520308）。 */
export const RPM_APPLY_FORM_ERROR_CODE_MIN = 520307;
export const RPM_APPLY_FORM_ERROR_CODE_MAX = 520308;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520307: 'rpmApplyFormError.unsupportedFormat',
  520308: 'rpmApplyFormError.parseFailed'
};

export function isRpmApplyFormErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_APPLY_FORM_ERROR_CODE_MIN && n <= RPM_APPLY_FORM_ERROR_CODE_MAX;
}

export function resolveRpmApplyFormErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmApplyFormErrorCode(n)) {
    return fallbackMsg;
  }
  if (fallbackMsg && String(fallbackMsg).trim().length > 0) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
