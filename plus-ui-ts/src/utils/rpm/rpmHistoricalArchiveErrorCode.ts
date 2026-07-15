import i18n from '@/lang';

/** 与后端 {@code RpmHistoricalArchiveErrorMessages} 对齐（5209xx）。 */
export const RPM_HISTORICAL_ARCHIVE_ERROR_CODE_MIN = 520901;
export const RPM_HISTORICAL_ARCHIVE_ERROR_CODE_MAX = 520905;

/** 确认归档校验失败：后端 msg 含动态明细，优先原文。 */
export const CODE_CONFIRM_VALIDATION = 520902;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520901: 'rpmHistoricalArchiveError.notHistoricalDraft',
  520902: 'rpmHistoricalArchiveError.confirmValidation',
  520903: 'rpmHistoricalArchiveError.supplementForbidden',
  520904: 'rpmHistoricalArchiveError.supplementNotOpen',
  520905: 'rpmHistoricalArchiveError.deleteForbidden'
};

export function isRpmHistoricalArchiveErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_HISTORICAL_ARCHIVE_ERROR_CODE_MIN && n <= RPM_HISTORICAL_ARCHIVE_ERROR_CODE_MAX;
}

export function resolveRpmHistoricalArchiveErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  // 非本域错误码必须返回 undefined，避免阻断后续域解析并误吞 fallback
  if (!isRpmHistoricalArchiveErrorCode(n)) {
    return undefined;
  }
  // 520902 文案含「请填写项目名称」等明细，优先后端 msg
  if (n === CODE_CONFIRM_VALIDATION && fallbackMsg) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
