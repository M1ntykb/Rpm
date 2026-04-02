import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface ProjectBudgetItemVO {
  itemId?: string | number;
  budgetId?: string | number;
  subjectCode?: string;
  subjectName?: string;
  amount?: number;
  ratioPercent?: number;
  sortOrder?: number;
  remark?: string;
}

export interface ProjectBudgetItemForm {
  itemId?: string | number;
  budgetId?: string | number;
  subjectCode?: string;
  subjectName?: string;
  amount?: number;
  ratioPercent?: number;
  sortOrder?: number;
  remark?: string;
}

export const listProjectBudgetItem = (query?: Record<string, any>): AxiosPromise<ProjectBudgetItemVO[]> => {
  return request({
    url: '/rpm/project/budget/item/list',
    method: 'get',
    params: query
  });
};

export const getProjectBudgetItem = (itemId: string | number): AxiosPromise<ProjectBudgetItemVO> => {
  return request({
    url: '/rpm/project/budget/item/' + itemId,
    method: 'get'
  });
};

export const addProjectBudgetItem = (data: ProjectBudgetItemForm) => {
  return request({
    url: '/rpm/project/budget/item',
    method: 'post',
    data: data
  });
};

export const updateProjectBudgetItem = (data: ProjectBudgetItemForm) => {
  return request({
    url: '/rpm/project/budget/item',
    method: 'put',
    data: data
  });
};

export const delProjectBudgetItem = (itemIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/budget/item/' + itemIds,
    method: 'delete'
  });
};

/** 按《科研项目费用预算表》整表保存（amount 为「元」） */
export const saveProjectBudgetApplyTable = (data: { budgetId: string | number; items: ProjectBudgetItemForm[] }) => {
  return request({
    url: '/rpm/project/budget/item/applyTable',
    method: 'put',
    data
  });
};
