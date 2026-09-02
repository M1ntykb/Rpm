import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import {
  ApprovalBatchForm,
  ApprovalForm,
  ApprovalManageQuery,
  ApprovalManageVO,
  BatchApproveResultVO,
  ProjectApprovalHistoryVO
} from '@/api/rpm/approval/manage/types';

export const listApprovalManage = (query?: ApprovalManageQuery): AxiosPromise<ApprovalManageVO[]> => {
  return request({
    url: '/rpm/approval/manage/list',
    method: 'get',
    params: query
  });
};

export const getApprovalManageDetail = (projectId: string | number): AxiosPromise<ApprovalManageVO> => {
  return request({
    url: '/rpm/approval/manage/' + projectId,
    method: 'get'
  });
};

export const listApprovalHistory = (projectId: string | number): AxiosPromise<ProjectApprovalHistoryVO[]> => {
  return request({
    url: '/rpm/approval/manage/history/' + projectId,
    method: 'get'
  });
};

export const submitApproval = (data: ApprovalForm) => {
  return request({
    url: '/rpm/approval/manage/approve',
    method: 'put',
    data: data
  });
};

export const batchSubmitApproval = (data: ApprovalBatchForm): AxiosPromise<BatchApproveResultVO> => {
  return request({
    url: '/rpm/approval/manage/batchApprove',
    method: 'put',
    data: data
  });
};
