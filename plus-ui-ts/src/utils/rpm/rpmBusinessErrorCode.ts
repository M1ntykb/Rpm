import { resolveRpmAchievementErrorMessage } from '@/utils/rpm/rpmAchievementErrorCode';
import { resolveRpmApplyConfigErrorMessage } from '@/utils/rpm/rpmApplyConfigErrorCode';
import { resolveRpmApplyFormErrorMessage } from '@/utils/rpm/rpmApplyFormErrorCode';
import { resolveRpmApprovalErrorMessage } from '@/utils/rpm/rpmApprovalErrorCode';
import { resolveRpmBudgetErrorMessage } from '@/utils/rpm/rpmBudgetErrorCode';
import { resolveRpmMilestoneErrorMessage } from '@/utils/rpm/rpmMilestoneErrorCode';
import { resolveRpmPeriodRecordErrorMessage } from '@/utils/rpm/rpmPeriodRecordErrorCode';
import { resolveRpmProjectFileErrorMessage } from '@/utils/rpm/rpmProjectFileErrorCode';
import { resolveRpmProjectGuardErrorMessage } from '@/utils/rpm/rpmProjectGuardErrorCode';
import { resolveRpmHistoricalArchiveErrorMessage } from '@/utils/rpm/rpmHistoricalArchiveErrorCode';
import { resolveRpmProjectLifecycleErrorMessage } from '@/utils/rpm/rpmProjectLifecycleErrorCode';

/** 按域顺序解析 RPM 业务错误码 i18n 文案。 */
export function resolveRpmBusinessErrorMessage(code: unknown, fallbackMsg?: string): string | undefined {
  return (
    resolveRpmApprovalErrorMessage(code, undefined) ||
    resolveRpmBudgetErrorMessage(code, undefined) ||
    resolveRpmApplyFormErrorMessage(code, undefined) ||
    resolveRpmMilestoneErrorMessage(code, undefined) ||
    resolveRpmAchievementErrorMessage(code, undefined) ||
    resolveRpmPeriodRecordErrorMessage(code, undefined) ||
    resolveRpmProjectFileErrorMessage(code, undefined) ||
    resolveRpmProjectGuardErrorMessage(code, undefined) ||
    resolveRpmHistoricalArchiveErrorMessage(code, fallbackMsg) ||
    resolveRpmProjectLifecycleErrorMessage(code, undefined) ||
    resolveRpmApplyConfigErrorMessage(code, undefined) ||
    fallbackMsg
  );
}
