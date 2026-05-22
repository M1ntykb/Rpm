import i18n from '@/lang';

/** 与后端 {@code RpmMilestoneErrorMessages} 对齐（5203xx）。 */
export const RPM_MILESTONE_ERROR_CODE_MIN = 520301;
export const RPM_MILESTONE_ERROR_CODE_MAX = 520306;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520301: 'rpmMilestoneError.notFound',
  520302: 'rpmMilestoneError.deletePartialMissing',
  520303: 'rpmMilestoneError.actualBeforePlan',
  520304: 'rpmMilestoneError.statusInvalid',
  520305: 'rpmMilestoneError.completedRequiresActualDate',
  520306: 'rpmMilestoneError.actualDateOnlyWhenCompleted'
};

export function isRpmMilestoneErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_MILESTONE_ERROR_CODE_MIN && n <= RPM_MILESTONE_ERROR_CODE_MAX;
}

export function resolveRpmMilestoneErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmMilestoneErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
