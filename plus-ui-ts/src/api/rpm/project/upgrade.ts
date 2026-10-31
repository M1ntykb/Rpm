import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import { ProjectVO } from '@/api/rpm/project/types';

export interface ProjectUpgradeVO {
  upgradeId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  planId?: string | number;
  fromCategory?: string;
  toCategory?: string;
  upgradeReason?: string;
  beforeSnapshot?: string;
  afterSnapshot?: string;
  upgradeStatus?: string;
  flowInstanceId?: string | number;
  applyUserId?: string | number;
  applyUserName?: string;
  applyTime?: string;
  finishTime?: string;
  oldProjectNo?: string;
  remark?: string;
  createTime?: string;
}

export interface ProjectUpgradeForm {
  upgradeId?: string | number;
  projectId?: string | number;
  toCategory?: string;
  planId?: string | number;
  upgradeReason?: string;
  expectedTarget?: string;
  progressPlan?: string;
  planEndDate?: string;
  totalBudgetAmount?: number;
}

export interface ProjectUpgradeQuery extends PageQuery {
  projectId?: string | number;
  upgradeStatusEq?: string;
  toCategory?: string;
}

export const listProjectUpgrade = (
  query?: ProjectUpgradeQuery,
  opts?: { silentError?: boolean }
): AxiosPromise<ProjectUpgradeVO[]> => {
  return request({
    url: '/rpm/project/upgrade/list',
    method: 'get',
    params: query,
    silentError: opts?.silentError
  });
};

export const listUpgradeEligible = (targetCategory: string): AxiosPromise<ProjectVO[]> => {
  return request({
    url: '/rpm/project/upgrade/eligible',
    method: 'get',
    params: { targetCategory }
  });
};

export const getProjectUpgrade = (upgradeId: string | number): AxiosPromise<ProjectUpgradeVO> => {
  return request({
    url: '/rpm/project/upgrade/' + upgradeId,
    method: 'get'
  });
};

export const addProjectUpgrade = (data: ProjectUpgradeForm) => {
  return request({
    url: '/rpm/project/upgrade',
    method: 'post',
    data
  });
};

export const updateProjectUpgrade = (data: ProjectUpgradeForm) => {
  return request({
    url: '/rpm/project/upgrade',
    method: 'put',
    data
  });
};

export const submitProjectUpgrade = (upgradeId: string | number) => {
  return request({
    url: '/rpm/project/upgrade/submit/' + upgradeId,
    method: 'put'
  });
};

export const delProjectUpgrade = (upgradeId: string | number) => {
  return request({
    url: '/rpm/project/upgrade/' + upgradeId,
    method: 'delete'
  });
};
