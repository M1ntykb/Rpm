import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import type { BudgetOverviewVO, ProjectBudgetVO } from '@/api/rpm/project/budget';

/** 经费管理综合看板 */
export interface BudgetExecutionMonthlyVO {
  bizYearMonth?: string;
  executedAmount?: number;
  cumulativeExecutedAmount?: number;
  yearCumulativeExecutedAmount?: number;
}

/** 科目级执行进度（5.1 进度条数据源） */
export interface SubjectExecutionRowVO {
  subjectCode?: string;
  subjectName?: string;
  budgetAmount?: number;
  executedAmount?: number;
  ratePercent?: number;
}

export interface BudgetManageDashboardVO {
  overview?: BudgetOverviewVO;
  recentBudgets?: ProjectBudgetVO[];
  budgetVersionCount?: number;
  executionRecordCount?: number;
  currentVersionItemCount?: number;
  monthlyExecutionSummaries?: BudgetExecutionMonthlyVO[];
  subjectExecutions?: SubjectExecutionRowVO[];
}

export const getBudgetManageDashboard = (projectId: string | number, recentExecMonths?: number): AxiosPromise<BudgetManageDashboardVO> => {
  return request({
    url: '/rpm/project/budgetManage/dashboard/' + projectId,
    params: { recentExecMonths },
    method: 'get'
  });
};

/** 经费管理：跨项目总览（无 projectId） */
export const getBudgetManagePortfolioDashboard = (recentExecMonths?: number): AxiosPromise<BudgetManageDashboardVO> => {
  return request({
    url: '/rpm/project/budgetManage/dashboard',
    params: { recentExecMonths },
    method: 'get'
  });
};
