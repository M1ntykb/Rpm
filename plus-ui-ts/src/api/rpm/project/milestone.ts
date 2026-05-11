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
  planDate?: string;
  actualDate?: string;
  completionNote?: string;
  documentUrl?: string;
  attachmentOssIds?: string;
  sortOrder?: number;
  remark?: string;
}

export const listProjectMilestone = (query?: Record<string, any>): AxiosPromise<ProjectMilestoneVO[]> => {
  return request({
    url: '/rpm/project/milestone/list',
    method: 'get',
    params: query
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
