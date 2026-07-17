import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface ProjectContractVO {
  contractId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  applicantName?: string;
  applyDate?: string;
  contractNo?: string;
  applyDeptName?: string;
  contractName?: string;
  legalEntity?: string;
  partyA?: string;
  partyB?: string;
  amountExclTax?: number;
  taxRate?: number;
  amountInclTax?: number;
  currency?: string;
  exchangeRate?: number;
  amountCny?: number;
  contractType?: string;
  contractStatus?: string;
  startDate?: string;
  endDate?: string;
  signDate?: string;
  partyAContact?: string;
  partyAPhone?: string;
  copies?: number;
  mainClauses?: string;
  riskAssessment?: string;
  reviewOpinionFollowup?: string;
  stampedUploaded?: string;
  mainOssId?: string | number;
  attachmentOssIds?: string;
  remark?: string;
}

export type ProjectContractForm = ProjectContractVO;

export const listContract = (query?: Record<string, any>): AxiosPromise<ProjectContractVO[]> => {
  return request({
    url: '/rpm/project/contract/list',
    method: 'get',
    params: query
  });
};

export const getContract = (contractId: string | number): AxiosPromise<ProjectContractVO> => {
  return request({
    url: '/rpm/project/contract/' + contractId,
    method: 'get'
  });
};

export const addContract = (data: ProjectContractForm) => {
  return request({
    url: '/rpm/project/contract',
    method: 'post',
    data
  });
};

export const updateContract = (data: ProjectContractForm) => {
  return request({
    url: '/rpm/project/contract',
    method: 'put',
    data
  });
};

export const delContract = (contractIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/contract/' + contractIds,
    method: 'delete'
  });
};

export const exportContract = (query?: Record<string, any>) => {
  return request({
    url: '/rpm/project/contract/export',
    method: 'post',
    params: query,
    responseType: 'blob'
  });
};

/** 合同附件识别填单（启发式，后续可按真实模版精调） */
export const parseContractAttachment = (data: {
  projectId: string | number;
  ossIds: Array<string | number>;
}): AxiosPromise<ProjectContractVO> => {
  return request({
    url: '/rpm/project/contract/parse',
    method: 'post',
    data
  });
};
