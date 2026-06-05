import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface AcceptanceVO {
  acceptanceId?: string | number;
  projectId?: string | number;
  projectName?: string;
  projectNo?: string;
  applyReason?: string;
  attachmentOssIds?: string;
  attachmentOssIdList?: number[];
  acceptanceStatus?: string;
  approveRemark?: string;
  submitTime?: string;
  finishTime?: string;
  flowInstanceId?: string | number;
}

export interface AcceptanceForm {
  projectId?: string | number;
  applyReason?: string;
  attachmentOssIds?: string;
}

export interface AcceptanceApproveForm {
  acceptanceId: string | number;
  approved: boolean;
  approveRemark?: string;
}

export const listAcceptance = (query?: Record<string, any>): AxiosPromise<AcceptanceVO[]> => {
  return request({
    url: '/rpm/project/acceptance/list',
    method: 'get',
    params: query
  });
};

export const getAcceptance = (acceptanceId: string | number): AxiosPromise<AcceptanceVO> => {
  return request({
    url: '/rpm/project/acceptance/' + acceptanceId,
    method: 'get'
  });
};

export const submitAcceptance = (data: AcceptanceForm) => {
  return request({
    url: '/rpm/project/acceptance',
    method: 'post',
    data
  });
};

export const approveAcceptance = (data: AcceptanceApproveForm) => {
  return request({
    url: '/rpm/project/acceptance/approve',
    method: 'put',
    data
  });
};
