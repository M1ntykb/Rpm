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
  parseNotes?: string[];
}

/** 从 OSS 申报附件（docx / pdf）识别申报表字段 */
export const parseApplyFormFromAttachment = (
  projectId: string | number,
  ossId: string | number
): AxiosPromise<ApplyFormParseVO> => {
  return request({
    url: '/rpm/project/applyForm/parse/' + projectId,
    method: 'post',
    data: { ossId }
  });
};
