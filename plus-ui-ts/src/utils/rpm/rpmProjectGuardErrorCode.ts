import i18n from '@/lang';

/** 与后端 {@code RpmProjectGuardErrorMessages} 对齐（5207xx）。 */
export const RPM_PROJECT_GUARD_ERROR_CODE_MIN = 520701;
export const RPM_PROJECT_GUARD_ERROR_CODE_MAX = 520711;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520701: 'rpmProjectGuardError.notInProgress',
  520702: 'rpmProjectGuardError.inResearchReadForbidden',
  520703: 'rpmProjectGuardError.inResearchWriteForbidden',
  520704: 'rpmProjectGuardError.statusRequestDraft',
  520705: 'rpmProjectGuardError.statusRequestTerminal',
  520706: 'rpmProjectGuardError.statusApplyStale',
  520707: 'rpmProjectGuardError.statusTransitionInvalid',
  520708: 'rpmProjectGuardError.applyBudgetReadCompleted',
  520709: 'rpmProjectGuardError.applyBudgetReadStage',
  520710: 'rpmProjectGuardError.applyBudgetWriteFormal',
  520711: 'rpmProjectGuardError.projectFileWriteForbidden'
};

export function isRpmProjectGuardErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_PROJECT_GUARD_ERROR_CODE_MIN && n <= RPM_PROJECT_GUARD_ERROR_CODE_MAX;
}

export function resolveRpmProjectGuardErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmProjectGuardErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
