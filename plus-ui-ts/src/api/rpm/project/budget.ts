import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface ProjectBudgetVO {
  budgetId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  versionNo?: number;
  budgetName?: string;
  totalAmount?: number;
  budgetStatus?: string;
  lockTime?: string;
  remark?: string;
}

export interface ProjectBudgetForm {
  budgetId?: string | number;
  projectId?: string | number;
  versionNo?: number;
  budgetName?: string;
  budgetStatus?: string;
  remark?: string;
}

export const listProjectBudget = (query?: Record<string, any>): AxiosPromise<ProjectBudgetVO[]> => {
  return request({
    url: '/rpm/project/budget/list',
    method: 'get',
    params: query
  });
};

export interface BudgetOverviewVO {
  projectId?: number;
  budgetId?: number;
  budgetName?: string;
  versionNo?: number;
  budgetStatus?: string;
  budgetTotalAmount?: number;
  itemAmountSum?: number;
  executedAmount?: number;
  executionRatePercent?: number;
}

export const getBudgetOverview = (projectId: string | number): AxiosPromise<BudgetOverviewVO> => {
  return request({
    url: '/rpm/project/budget/overview/' + projectId,
    method: 'get'
  });
};

export const getProjectBudget = (budgetId: string | number): AxiosPromise<ProjectBudgetVO> => {
  return request({
    url: '/rpm/project/budget/' + budgetId,
    method: 'get'
  });
};

export const addProjectBudget = (data: ProjectBudgetForm) => {
  return request({
    url: '/rpm/project/budget',
    method: 'post',
    data: data
  });
};

export const updateProjectBudget = (data: ProjectBudgetForm) => {
  return request({
    url: '/rpm/project/budget',
    method: 'put',
    data: data
  });
};

export const delProjectBudget = (budgetIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/budget/' + budgetIds,
    method: 'delete'
  });
};

export const submitProjectBudget = (budgetId: string | number) => {
  return request({
    url: '/rpm/project/budget/' + budgetId + '/submit',
    method: 'post'
  });
};

export const lockProjectBudget = (budgetId: string | number) => {
  return request({
    url: '/rpm/project/budget/' + budgetId + '/lock',
    method: 'post'
  });
};

export const reviseProjectBudget = (budgetId: string | number): AxiosPromise<number> => {
  return request({
    url: '/rpm/project/budget/' + budgetId + '/revise',
    method: 'post'
  });
};

export interface BudgetHrLeaderStatusVO {
  projectId?: string | number;
  providerType?: string;
  configured?: boolean;
  available?: boolean;
  projectLeaderUserId?: string | number;
  projectLeaderNickName?: string;
  hrLeaderUserId?: string | number;
  hrLeaderNickName?: string;
  leaderMatched?: boolean;
  hintMessage?: string;
}

export interface BudgetHrLeaderSyncResultVO {
  projectId?: string | number;
  synced?: boolean;
  previousLeaderUserId?: string | number;
  newLeaderUserId?: string | number;
  draftBudgetVersionsUpdated?: number;
  hintMessage?: string;
}

export const getBudgetHrLeaderStatus = (projectId: string | number): AxiosPromise<BudgetHrLeaderStatusVO> => {
  return request({
    url: '/rpm/project/budget/hrLeader/status',
    method: 'get',
    params: { projectId }
  });
};

export const syncBudgetHrLeader = (projectId: string | number): AxiosPromise<BudgetHrLeaderSyncResultVO> => {
  return request({
    url: '/rpm/project/budget/hrLeader/sync',
    method: 'post',
    params: { projectId }
  });
};
