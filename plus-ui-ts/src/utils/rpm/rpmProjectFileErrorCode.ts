import i18n from '@/lang';

/** 与后端 {@code RpmProjectFileErrorMessages} 对齐（5206xx）。 */
export const RPM_PROJECT_FILE_ERROR_CODE_MIN = 520601;
export const RPM_PROJECT_FILE_ERROR_CODE_MAX = 520603;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520601: 'rpmProjectFileError.notFound',
  520602: 'rpmProjectFileError.deletePartialMissing',
  520603: 'rpmProjectFileError.docTypeInvalid'
};

export function isRpmProjectFileErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_PROJECT_FILE_ERROR_CODE_MIN && n <= RPM_PROJECT_FILE_ERROR_CODE_MAX;
}

export function resolveRpmProjectFileErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmProjectFileErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
