import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import { ProjectMemberRow } from '@/api/rpm/project/types';
import type { ApplyBudgetLine } from '@/api/rpm/project/applyBudget/types';

/** 申报表 docx 识别结果 */
export interface ApplyFormParseVO {
  ossId?: string | number;
  originalFileName?: string;
  templateName?: string;
  projectName?: string;
  reportingUnit?: string;
  applyFillDate?: string;
  leaderName?: string;
  totalBudgetWan?: number;
  appliedBudgetWan?: number;
  planStartDate?: string;
  planEndDate?: string;
  backgroundNecessity?: string;
  researchFoundation?: string;
  progressPlan?: string;
  expectedTarget?: string;
  researchSummary?: string;
  innovationPoints?: string;
  technicalRoute?: string;
  expectedBenefits?: string;
  memberList?: ProjectMemberRow[];
  budgetLines?: ApplyBudgetLine[];
  recognizedFields?: Record<string, boolean>;
  /** 需人工复核的字段 key（识别值异常/顺序矛盾，后端 RA-04/5.5 输出） */
  reviewFields?: string[];
  parseNotes?: string[];
}

export interface ApplyFormParseApplyPayload {
  projectId: string | number;
  taskId?: string | number;
  ossId?: string | number;
  viaOcr?: boolean;
  selectedFields: string[];
  ocrValues?: Record<string, string>;
}

export interface ApplyFormAccuracyStatsVO {
  projectId?: string | number;
  appliedFieldCount?: number;
  revisedFieldCount?: number;
  unrevisedFieldCount?: number;
  /** 0～1 */
  accuracyRate?: number | null;
  reviewFieldCount?: number;
  viaOcr?: boolean | null;
}

/** 从 OSS 申报附件（docx / pdf）识别申报表字段 */
export const parseApplyFormFromAttachment = (projectId: string | number, ossId: string | number): AxiosPromise<ApplyFormParseVO> => {
  return request({
    url: '/rpm/project/applyForm/parse/' + projectId,
    method: 'post',
    data: { ossId }
  });
};

/** 记录申报表识别回填（解析来源标记） */
export const recordApplyFormParseApply = (data: ApplyFormParseApplyPayload) => {
  return request({
    url: '/rpm/project/applyForm/recordApply',
    method: 'post',
    data
  });
};

/** 申报表识别准确率（未修订 / 已回填） */
export const getApplyFormAccuracyStats = (
  projectId: string | number,
  opts?: { silentError?: boolean }
): AxiosPromise<ApplyFormAccuracyStatsVO> => {
  return request({
    url: '/rpm/project/applyForm/accuracyStats',
    method: 'get',
    params: { projectId },
    silentError: opts?.silentError
  });
};
