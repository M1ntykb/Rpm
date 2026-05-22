import i18n from '@/lang';

/** 与后端 {@code RpmAchievementErrorMessages} 对齐（5204xx）。 */
export const RPM_ACHIEVEMENT_ERROR_CODE_MIN = 520401;
export const RPM_ACHIEVEMENT_ERROR_CODE_MAX = 520406;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520401: 'rpmAchievementError.projectIdRequired',
  520402: 'rpmAchievementError.notFound',
  520403: 'rpmAchievementError.deletePartialMissing',
  520404: 'rpmAchievementError.typeRequired',
  520405: 'rpmAchievementError.typeInvalid',
  520406: 'rpmAchievementError.publishDateFuture'
};

export function isRpmAchievementErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_ACHIEVEMENT_ERROR_CODE_MIN && n <= RPM_ACHIEVEMENT_ERROR_CODE_MAX;
}

export function resolveRpmAchievementErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmAchievementErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
