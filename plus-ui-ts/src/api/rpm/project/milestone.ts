import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface ProjectMilestoneVO {
  milestoneId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  milestoneName?: string;
  milestoneDesc?: string;
  milestoneType?: string;
  reportPeriod?: string;
  milestoneStatus?: string;
  /** 前置里程碑ID（同项目；前置未完成时禁止标记完成） */
  predecessorId?: string | number;
  /** 前置里程碑名称（服务端填充） */
  predecessorName?: string;
  /** 提醒提前量天数（逗号分隔，空=默认 7/3/1） */
  remindDaysBefore?: string;
  planDate?: string;
  actualDate?: string;
  completionNote?: string;
  documentUrl?: string;
  attachmentOssIds?: string;
  sortOrder?: number;
  remark?: string;
}

export interface ProjectMilestoneForm {
  milestoneId?: string | number;
  projectId?: string | number;
  milestoneName?: string;
  milestoneDesc?: string;
  milestoneType?: string;
  reportPeriod?: string;
  milestoneStatus?: string;
  predecessorId?: string | number;
  remindDaysBefore?: string;
  planDate?: string;
  actualDate?: string;
  completionNote?: string;
  documentUrl?: string;
  attachmentOssIds?: string;
  sortOrder?: number;
  remark?: string;
  changeReason?: string;
}

export const listProjectMilestone = (
  query?: Record<string, any>,
  opts?: { silentError?: boolean }
): AxiosPromise<ProjectMilestoneVO[]> => {
  return request({
    url: '/rpm/project/milestone/list',
    method: 'get',
    params: query,
    silentError: opts?.silentError
  });
};

export interface ProjectMilestoneSummaryVO {
  projectId?: number;
  totalCount?: number;
  notStartedCount?: number;
  inProgressCount?: number;
  completedCount?: number;
  deferredCount?: number;
  overdueCount?: number;
  finalClosureCompleted?: boolean;
  countByMilestoneType?: Record<string, number>;
}

export const getMilestoneSummary = (projectId: string | number): AxiosPromise<ProjectMilestoneSummaryVO> => {
  return request({
    url: '/rpm/project/milestone/summary/' + projectId,
    method: 'get'
  });
};

export const getProjectMilestone = (milestoneId: string | number): AxiosPromise<ProjectMilestoneVO> => {
  return request({
    url: '/rpm/project/milestone/' + milestoneId,
    method: 'get'
  });
};

export const addProjectMilestone = (data: ProjectMilestoneForm) => {
  return request({
    url: '/rpm/project/milestone',
    method: 'post',
    data: data
  });
};

export const updateProjectMilestone = (data: ProjectMilestoneForm) => {
  return request({
    url: '/rpm/project/milestone',
    method: 'put',
    data: data
  });
};

export const delProjectMilestone = (milestoneIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/milestone/' + milestoneIds,
    method: 'delete'
  });
};
