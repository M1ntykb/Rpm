import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface StatusRequestVO {
  requestId?: string | number;
  projectId?: string | number;
  projectName?: string;
  projectNo?: string;
  fromProjectStatus?: string;
  toProjectStatus?: string;
  applyReason?: string;
  attachmentOssIds?: string;
  attachmentOssIdList?: number[];
  requestStatus?: string;
  approveRemark?: string;
  submitTime?: string;
  finishTime?: string;
  flowInstanceId?: string | number;
}

export interface StatusRequestForm {
  projectId?: string | number;
  toProjectStatus?: string;
  applyReason?: string;
  attachmentOssIds?: string;
}

export interface StatusRequestApproveForm {
  requestId: string | number;
  approved: boolean;
  approveRemark?: string;
}

export const listStatusRequest = (query?: Record<string, any>): AxiosPromise<StatusRequestVO[]> => {
  return request({
    url: '/rpm/project/statusRequest/list',
    method: 'get',
    params: query
  });
};

export const getStatusRequest = (requestId: string | number): AxiosPromise<StatusRequestVO> => {
  return request({
    url: '/rpm/project/statusRequest/' + requestId,
    method: 'get'
  });
};

export const submitStatusRequest = (data: StatusRequestForm) => {
  return request({
    url: '/rpm/project/statusRequest',
    method: 'post',
    data
  });
};

export const approveStatusRequest = (data: StatusRequestApproveForm) => {
  return request({
    url: '/rpm/project/statusRequest/approve',
    method: 'put',
    data
  });
};
