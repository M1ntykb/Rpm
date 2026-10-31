import request from '@/utils/request';
import type { AxiosPromise } from 'axios';

export interface ApplyCheckIssue {
  ruleCode: string;
  fieldCode: string;
  message: string;
}

export const previewApplyCheck = (projectId: string | number, stage: '1' | '2'): AxiosPromise<ApplyCheckIssue[]> =>
  request({ url: `/rpm/project/applyCheck/${projectId}`, method: 'get', params: { stage } });
