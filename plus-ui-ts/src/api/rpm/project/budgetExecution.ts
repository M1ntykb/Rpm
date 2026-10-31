import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface BudgetExecutionVO {
  executionId?: string | number;
  budgetItemId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  amount?: number;
  occurDate?: string;
  voucherNo?: string;
  summary?: string;
  executionType?: string;
}

export interface BudgetExecutionForm {
  executionId?: string | number;
  projectId?: string | number;
  budgetItemId?: string | number;
  amount?: number;
  occurDate?: string;
  voucherNo?: string;
  summary?: string;
  executionType?: string;
  remark?: string;
  changeReason?: string;
}

export const listBudgetExecution = (
  query?: Record<string, any>,
  opts?: { silentError?: boolean }
): AxiosPromise<BudgetExecutionVO[]> => {
  return request({
    url: '/rpm/project/budgetExecution/list',
    method: 'get',
    params: query,
    silentError: opts?.silentError
  });
};

export const getBudgetExecution = (executionId: string | number): AxiosPromise<BudgetExecutionVO> => {
  return request({
    url: '/rpm/project/budgetExecution/' + executionId,
    method: 'get'
  });
};

export const addBudgetExecution = (data: BudgetExecutionForm) => {
  return request({
    url: '/rpm/project/budgetExecution',
    method: 'post',
    data: data
  });
};

export const updateBudgetExecution = (data: BudgetExecutionForm) => {
  return request({
    url: '/rpm/project/budgetExecution',
    method: 'put',
    data: data
  });
};

export const delBudgetExecution = (executionIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/budgetExecution/' + executionIds,
    method: 'delete'
  });
};
