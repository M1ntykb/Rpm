import request from '@/utils/request';
import type { AxiosPromise } from 'axios';

export interface StartupMilestone {
  taskKey: 'OPENING' | 'MID_TERM' | 'FINAL_CLOSURE';
  milestoneName: string;
  milestoneDesc?: string;
  planDate: string;
  existing: boolean;
}

export interface StartupPlan {
  projectId: string | number;
  planStartDate: string;
  planEndDate: string;
  milestones: StartupMilestone[];
}

export const previewStartupPlan = (projectId: string | number): AxiosPromise<StartupPlan> =>
  request({ url: `/rpm/project/startup/preview/${projectId}`, method: 'get' });

export const confirmStartupPlan = (projectId: string | number, milestones: StartupMilestone[]): AxiosPromise<number> =>
  request({ url: '/rpm/project/startup/confirm', method: 'post', data: { projectId, milestones } });
