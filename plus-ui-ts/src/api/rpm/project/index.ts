import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import { ProjectForm, ProjectManageOverviewVO, ProjectProcessTraceVO, ProjectQuery, ProjectStatusLogVO, ProjectVO } from '@/api/rpm/project/types';

export interface DashboardSummaryVO {
  totalProjectCount: number;
  pendingApprovalCount: number;
  inProgressCount: number;
  monthNewCount: number;
  budgetExecutionTotalAmount: number;
  achievementCount: number;
  milestoneCount: number;
  overdueMilestoneCount: number;
}

export interface DashboardTodoVO {
  title: string;
  time: string;
  type: 'primary' | 'success' | 'warning' | 'danger' | 'info';
}

export interface DashboardTrendVO {
  month: string;
  projectCount: number;
  budgetExecutionAmount: number;
}

export const listProject = (query?: ProjectQuery): AxiosPromise<ProjectVO[]> => {
  return request({
    url: '/rpm/project/list',
    method: 'get',
    params: query
  });
};

export const getProject = (projectId: string | number): AxiosPromise<ProjectVO> => {
  return request({
    url: '/rpm/project/' + projectId,
    method: 'get'
  });
};

export const getProjectManageOverview = (projectId: string | number): AxiosPromise<ProjectManageOverviewVO> => {
  return request({
    url: '/rpm/project/manage/overview/' + projectId,
    method: 'get'
  });
};

export const getProjectManageOverviewBatch = (projectIds: Array<string | number>): AxiosPromise<Record<string, ProjectManageOverviewVO>> => {
  return request({
    url: '/rpm/project/manage/overview/batch',
    method: 'get',
    params: { projectIds: projectIds.join(',') }
  });
};

/** 成功时 data 为新项目 projectId */
export const addProject = (data: ProjectForm) => {
  return request({
    url: '/rpm/project',
    method: 'post',
    data: data
  });
};

export const updateProject = (data: ProjectForm) => {
  return request({
    url: '/rpm/project',
    method: 'put',
    data: data
  });
};

export const delProject = (projectId: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/' + projectId,
    method: 'delete'
  });
};

export const submitPreApply = (projectId: string | number) => {
  return request({
    url: '/rpm/project/submit/pre/' + projectId,
    method: 'put'
  });
};

export const submitFormalApply = (projectId: string | number) => {
  return request({
    url: '/rpm/project/submit/formal/' + projectId,
    method: 'put'
  });
};

/** 在研项目完结（结题申请）：需满足后端里程碑、成果、预算执行及「结题/验收报告」类里程碑已完成等条件 */
export const submitProjectComplete = (projectId: string | number) => {
  return request({
    url: '/rpm/project/submit/complete/' + projectId,
    method: 'put'
  });
};

export const getDashboardSummary = (): AxiosPromise<DashboardSummaryVO> => {
  return request({
    url: '/rpm/project/dashboard/summary',
    method: 'get'
  });
};

export const getDashboardTodos = (): AxiosPromise<DashboardTodoVO[]> => {
  return request({
    url: '/rpm/project/dashboard/todos',
    method: 'get'
  });
};

export const getDashboardTrends = (months = 12): AxiosPromise<DashboardTrendVO[]> => {
  return request({
    url: '/rpm/project/dashboard/trends',
    method: 'get',
    params: { months }
  });
};

export const listProjectStatusLogs = (projectId: string | number): AxiosPromise<ProjectStatusLogVO[]> => {
  return request({
    url: '/rpm/project/' + projectId + '/statusLog/list',
    method: 'get'
  });
};

/** 流程与留痕（status_log + 预/正式申报审批记录，按时间倒序） */
export const listProjectProcessTrace = (projectId: string | number): AxiosPromise<ProjectProcessTraceVO[]> => {
  return request({
    url: '/rpm/project/' + projectId + '/processTrace/list',
    method: 'get'
  });
};

/** 流程留痕：不传 projectId 时为权限内跨项目聚合（后端默认 maxRows=300） */
export const listProjectProcessTraceQuery = (params?: Record<string, unknown>): AxiosPromise<ProjectProcessTraceVO[]> => {
  return request({
    url: '/rpm/project/processTrace/list',
    method: 'get',
    params
  });
};
