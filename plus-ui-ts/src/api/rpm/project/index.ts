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

/** 项目生命周期时间轴节点（5.3） */
export interface ProjectLifecycleNodeVO {
  stageKey?: string;
  stageName?: string;
  /** REACHED 已达成 / CURRENT 当前卡点 / PENDING 未到达 */
  nodeStatus?: 'REACHED' | 'CURRENT' | 'PENDING';
  occurTime?: string;
  operatorId?: string | number;
  note?: string;
}

export const getProjectLifecycle = (
  projectId: string | number,
  opts?: { silentError?: boolean }
): AxiosPromise<ProjectLifecycleNodeVO[]> => {
  return request({
    url: '/rpm/project/' + projectId + '/lifecycle',
    method: 'get',
    silentError: opts?.silentError
  });
};

export const getProjectManageOverview = (
  projectId: string | number,
  opts?: { silentError?: boolean }
): AxiosPromise<ProjectManageOverviewVO> => {
  return request({
    url: '/rpm/project/manage/overview/' + projectId,
    method: 'get',
    silentError: opts?.silentError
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

/**
 * 正常 SYSTEM 项目确认归档（COMPLETED → ARCHIVED）。
 * 权限：`rpm:projectArchive:confirm`；勿与历史补录 `PUT /rpm/projectArchive/confirm/{id}` 混用。
 */
export const confirmSystemArchive = (projectId: string | number) => {
  return request({
    url: '/rpm/project/archive/' + projectId,
    method: 'put'
  });
};

/** 在研项目主动终止（无结题门禁，可选备注） */
export const submitProjectTerminate = (projectId: string | number, remark?: string) => {
  return request({
    url: '/rpm/project/submit/terminate/' + projectId,
    method: 'put',
    data: remark ? { remark } : undefined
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

/** 项目过程记录（单项目，支持 traceType 等筛选参数） */
export const listProjectProcessTrace = (projectId: string | number, params?: Record<string, unknown>): AxiosPromise<ProjectProcessTraceVO[]> => {
  return request({
    url: '/rpm/project/' + projectId + '/processTrace/list',
    method: 'get',
    params
  });
};

/** 项目过程记录：不传 projectId 时为权限内跨项目聚合（后端默认 maxRows=300） */
export const listProjectProcessTraceQuery = (params?: Record<string, unknown>): AxiosPromise<ProjectProcessTraceVO[]> => {
  return request({
    url: '/rpm/project/processTrace/list',
    method: 'get',
    params
  });
};
