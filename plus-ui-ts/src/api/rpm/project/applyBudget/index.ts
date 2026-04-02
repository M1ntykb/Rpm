import request from '@/utils/request';
import { BUDGET_YUAN_PER_WAN, type ApplyBudgetLine } from '@/api/rpm/project/applyBudget/types';

export const getApplyBudget = (projectId: string | number) => {
  return request({
    url: '/rpm/project/applyBudget/' + projectId,
    method: 'get'
  });
};

export const saveApplyBudget = (projectId: string | number, items: ApplyBudgetLine[]) => {
  return request({
    url: '/rpm/project/applyBudget/save',
    method: 'put',
    data: {
      projectId,
      items: items.map((r) => ({
        subjectCode: r.subjectCode,
        subjectName: r.subjectName,
        amount: Math.round(Number(r.amountWan ?? 0) * BUDGET_YUAN_PER_WAN * 100) / 100,
        sortOrder: r.sortOrder,
        remark: r.remark
      }))
    }
  });
};

export type { ApplyBudgetLine };
export type { ApplyBudgetVO } from '@/api/rpm/project/applyBudget/types';
