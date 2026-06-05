import i18n from '@/lang';

/** 与后端 {@code RpmPeriodRecordErrorMessages} 对齐（5205xx）。 */
export const RPM_PERIOD_RECORD_ERROR_CODE_MIN = 520501;
export const RPM_PERIOD_RECORD_ERROR_CODE_MAX = 520511;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520501: 'rpmPeriodRecordError.notFound',
  520502: 'rpmPeriodRecordError.deletePartialMissing',
  520503: 'rpmPeriodRecordError.monthlyYearMonthRequired',
  520504: 'rpmPeriodRecordError.monthlyYearMonthFormatInvalid',
  520505: 'rpmPeriodRecordError.phaseNameRequired',
  520506: 'rpmPeriodRecordError.recordModeInvalid',
  520507: 'rpmPeriodRecordError.monthlyDuplicate',
  520508: 'rpmPeriodRecordError.personNameRequired',
  520509: 'rpmPeriodRecordError.workHoursInvalid',
  520510: 'rpmPeriodRecordError.equipmentNameRequired',
  520511: 'rpmPeriodRecordError.usageHoursInvalid',
  520512: 'rpmPeriodRecordError.generateNoMonthly',
  520513: 'rpmPeriodRecordError.generateYearMonthInvalid'
};

export function isRpmPeriodRecordErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_PERIOD_RECORD_ERROR_CODE_MIN && n <= RPM_PERIOD_RECORD_ERROR_CODE_MAX;
}

export function resolveRpmPeriodRecordErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmPeriodRecordErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
