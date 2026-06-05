import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface TerminateVO {
  terminateId?: string | number;
  projectId?: string | number;
  projectName?: string;
  projectNo?: string;
  applyReason?: string;
  terminateStatus?: string;
  approveRemark?: string;
  submitTime?: string;
  finishTime?: string;
  flowInstanceId?: string | number;
}

export interface TerminateForm {
  projectId?: string | number;
  applyReason?: string;
}

export interface TerminateApproveForm {
  terminateId: string | number;
  approved: boolean;
  approveRemark?: string;
}

export const listTerminate = (query?: Record<string, any>): AxiosPromise<TerminateVO[]> => {
  return request({
    url: '/rpm/project/terminate/list',
    method: 'get',
    params: query
  });
};

export const submitTerminateRequest = (data: TerminateForm) => {
  return request({
    url: '/rpm/project/terminate',
    method: 'post',
    data
  });
};

export const approveTerminate = (data: TerminateApproveForm) => {
  return request({
    url: '/rpm/project/terminate/approve',
    method: 'put',
    data
  });
};

export const restoreFromTerminate = (projectId: string | number, restoreRemark?: string) => {
  return request({
    url: `/rpm/project/terminate/restore/${projectId}`,
    method: 'put',
    data: restoreRemark ? { restoreRemark } : {}
  });
};
