import i18n from '@/lang';

/** 与后端 {@code RpmApprovalErrorMessages} 对齐（520101~520158）。 */
export const RPM_APPROVAL_ERROR_CODE_MIN = 520101;
export const RPM_APPROVAL_ERROR_CODE_MAX = 520158;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520101: 'rpmApprovalError.onlySubmittedCanApprove',
  520102: 'rpmApprovalError.statusSnapshotMismatch',
  520103: 'rpmApprovalError.changeSnapshotMismatch',
  520104: 'rpmApprovalError.statusTargetForbidden',
  520105: 'rpmApprovalError.statusTransitionNotAllowed',
  520106: 'rpmApprovalError.statusPendingExists',
  520107: 'rpmApprovalError.changePendingExists',
  520108: 'rpmApprovalError.changeNoEffectiveDiff',
  520109: 'rpmApprovalError.projectNotFound',
  520110: 'rpmApprovalError.requestNotFound',
  520111: 'rpmApprovalError.notLoggedIn',
  520112: 'rpmApprovalError.projectNotInApprovalStage',
  520113: 'rpmApprovalError.roleCannotApprovePre',
  520114: 'rpmApprovalError.roleCannotApproveFormal',
  520115: 'rpmApprovalError.approveResultInvalid',
  520116: 'rpmApprovalError.approvalDetailForbidden',
  520117: 'rpmApprovalError.formalApprovalDetailForbidden',
  520118: 'rpmApprovalError.applyStatusParamInvalid',
  520119: 'rpmApprovalError.approveStatusParamInvalid',
  520120: 'rpmApprovalError.projectNotInApprovalList',
  520121: 'rpmApprovalError.projectNoGenerateFailed',
  520122: 'rpmApprovalError.statusSubmitterForbidden',
  520123: 'rpmApprovalError.changeSubmitterForbidden',
  520124: 'rpmApprovalError.statusFlowStartFailed',
  520125: 'rpmApprovalError.changeFlowStartFailed',
  520126: 'rpmApprovalError.manualApprovalForbiddenByFlow',
  520127: 'rpmApprovalError.changeSnapshotParseFailed',
  520128: 'rpmApprovalError.statusChangeApproveForbidden',
  520129: 'rpmApprovalError.changeApproveForbidden',
  520150: 'rpmApprovalError.upgradePendingExists',
  520151: 'rpmApprovalError.upgradePathInvalid',
  520152: 'rpmApprovalError.upgradeSourceNotEligible',
  520153: 'rpmApprovalError.upgradeKindForbidden',
  520154: 'rpmApprovalError.upgradeFlowStartFailed',
  520155: 'rpmApprovalError.upgradeSubmitterForbidden',
  520156: 'rpmApprovalError.upgradeDraftOnly',
  520157: 'rpmApprovalError.upgradePlanPurposeInvalid',
  520158: 'rpmApprovalError.upgradeCategoryMismatch'
};

export function isRpmApprovalErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_APPROVAL_ERROR_CODE_MIN && n <= RPM_APPROVAL_ERROR_CODE_MAX;
}

export function resolveRpmApprovalErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmApprovalErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
