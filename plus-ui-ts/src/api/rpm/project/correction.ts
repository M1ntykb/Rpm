import request from '@/utils/request';
import type { AxiosPromise } from 'axios';

export type CorrectionTargetType = 'FIELD' | 'MATERIAL' | 'MEMBERS' | 'BUDGET';
export interface ProjectCorrectionItem {
  targetType: CorrectionTargetType;
  targetCode: string;
  instruction: string;
}
export interface ProjectCorrectionRound {
  correctionId: string | number;
  projectId: string | number;
  submitRound: number;
  applyStage: 'PRE_APPLY' | 'FORMAL_APPLY';
  source: 'APPROVAL_PAGE' | 'WORKFLOW';
  flowInstanceId?: string | number;
  nodeCode?: string;
  status: 'OPEN' | 'RESUBMITTED' | 'CLOSED';
  opinion?: string;
  items: ProjectCorrectionItem[];
  projectSnapshotJson: string;
  createTime?: string;
}

export const listProjectCorrections = (projectId: string | number): AxiosPromise<ProjectCorrectionRound[]> =>
  request({ url: `/rpm/project/correction/${projectId}`, method: 'get' });
