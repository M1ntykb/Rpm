import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface ProjectChangeRequestVO {
  changeId?: string | number;
  projectId?: string | number;
  projectName?: string;
  projectNo?: string;
  changeTitle?: string;
  changeContent?: string;
  beforeSnapshot?: string;
  afterSnapshot?: string;
  changeStatus?: string;
  applyTime?: string;
  finishTime?: string;
  remark?: string;
  isOverdueExtension?: string;
  overdueReason?: string;
  flowInstanceId?: string | number;
  snapshotDiffs?: ProjectChangeDiffItemVO[];
  /** 快照差异解析降级，勿把空 diffs 当作无变更 */
  snapshotDiffsDegraded?: boolean;
}

export interface ProjectMemberRow {
  name?: string;
  gender?: string;
  age?: number;
  education?: string;
  major?: string;
  title?: string;
  position?: string;
  projectRole?: string;
}

export interface ProjectChangeDiffItemVO {
  fieldKey?: string;
  beforeValue?: string;
  afterValue?: string;
}

export interface ProjectChangeRequestForm {
  projectId?: string | number;
  changeContent?: string;
  targetLeaderUserId?: string | number;
  targetUndertakingDeptId?: string | number;
  targetPlanEndDate?: string;
  targetTotalBudgetAmount?: number;
  targetProgressPlan?: string;
  targetMemberList?: ProjectMemberRow[];
  isOverdueExtension?: boolean;
  overdueReason?: string;
}

export interface ProjectChangeApproveForm {
  changeId: string | number;
  approved: boolean;
  approveRemark?: string;
}

export const listProjectChangeRequest = (query?: Record<string, any>): AxiosPromise<ProjectChangeRequestVO[]> => {
  return request({
    url: '/rpm/project/changeRequest/list',
    method: 'get',
    params: query
  });
};

export const getProjectChangeRequest = (changeId: string | number): AxiosPromise<ProjectChangeRequestVO> => {
  return request({
    url: '/rpm/project/changeRequest/' + changeId,
    method: 'get'
  });
};

export const submitProjectChangeRequest = (data: ProjectChangeRequestForm) => {
  return request({
    url: '/rpm/project/changeRequest',
    method: 'post',
    data
  });
};

export const approveProjectChangeRequest = (data: ProjectChangeApproveForm) => {
  return request({
    url: '/rpm/project/changeRequest/approve',
    method: 'put',
    data
  });
};
