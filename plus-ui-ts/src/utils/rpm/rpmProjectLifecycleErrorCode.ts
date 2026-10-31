import i18n from '@/lang';

/** 与后端 {@code RpmProjectLifecycleErrorMessages} 对齐（5208xx，含确认归档 520841–520844）。 */
export const RPM_PROJECT_LIFECYCLE_ERROR_CODE_MIN = 520801;
export const RPM_PROJECT_LIFECYCLE_ERROR_CODE_MAX = 520844;

const CODE_TO_I18N_KEY: Record<number, string> = {
  520801: 'rpmProjectLifecycleError.closureSubmitterForbidden',
  520802: 'rpmProjectLifecycleError.closureDocTypeMissing',
  520803: 'rpmProjectLifecycleError.closureFilesMissing',
  520804: 'rpmProjectLifecycleError.infoWriteCompleted',
  520805: 'rpmProjectLifecycleError.infoWriteFormal',
  520806: 'rpmProjectLifecycleError.projectCategoryInvalid',
  520807: 'rpmProjectLifecycleError.deleteForbidden',
  520808: 'rpmProjectLifecycleError.deleteDraftOnly',
  520809: 'rpmProjectLifecycleError.preApplyCompleted',
  520810: 'rpmProjectLifecycleError.preApplyDraftOnly',
  520811: 'rpmProjectLifecycleError.formalApplyCompleted',
  520812: 'rpmProjectLifecycleError.formalApplyPreRequired',
  520813: 'rpmProjectLifecycleError.completeInProgressOnly',
  520814: 'rpmProjectLifecycleError.completeMilestoneMissing',
  520815: 'rpmProjectLifecycleError.completeMilestoneIncomplete',
  520816: 'rpmProjectLifecycleError.completeClosureMilestoneRequired',
  520817: 'rpmProjectLifecycleError.completeAchievementEmpty',
  520818: 'rpmProjectLifecycleError.completeBudgetExceeded',
  520819: 'rpmProjectLifecycleError.approvalFlowStartFailed',
  520820: 'rpmProjectLifecycleError.terminateInProgressOnly',
  520821: 'rpmProjectLifecycleError.terminateAlreadyTerminal',
  520834: 'rpmProjectLifecycleError.newStandardApplyMustBeC',
  520835: 'rpmProjectLifecycleError.projectKindInvalid',
  520839: 'rpmProjectLifecycleError.openTopicExtRequired',
  520840: 'rpmProjectLifecycleError.coopRdExtRequired',
  520841: 'rpmProjectLifecycleError.systemArchiveStatusInvalid',
  520842: 'rpmProjectLifecycleError.systemArchiveHistoricalForbidden',
  520843: 'rpmProjectLifecycleError.systemArchiveRoleForbidden',
  520844: 'rpmProjectLifecycleError.systemArchiveClosureRequired'
};

export function isRpmProjectLifecycleErrorCode(code: unknown): code is number {
  const n = Number(code);
  return Number.isFinite(n) && n >= RPM_PROJECT_LIFECYCLE_ERROR_CODE_MIN && n <= RPM_PROJECT_LIFECYCLE_ERROR_CODE_MAX;
}

export function resolveRpmProjectLifecycleErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  const n = Number(code);
  if (!isRpmProjectLifecycleErrorCode(n)) {
    return fallbackMsg;
  }
  const key = CODE_TO_I18N_KEY[n];
  if (!key) {
    return fallbackMsg;
  }
  const { t, te } = i18n.global;
  return te(key) ? String(t(key)) : fallbackMsg;
}
